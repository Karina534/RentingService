import http from 'k6/http'
import { check, sleep } from 'k6'
import exec from 'k6/execution'
import { Rate } from 'k6/metrics'

const baseUrl = __ENV.BASE_URL || 'http://127.0.0.1:8080'
const json = { 'Content-Type': 'application/json' }
const profile = __ENV.PROFILE || 'smoke'
const requestError = new Rate('request_error')

if (profile !== 'smoke' && profile !== 'load' && profile !== 'stress') {
    throw new Error('PROFILE must be smoke, load or stress')
}

const loadPhases = [
    { name: 'warmup', seconds: 60, multiplier: 1 },
    { name: 'steady', seconds: 300, multiplier: 1, measure: true },
    { name: 'cooldown', seconds: 30, multiplier: 0 },
]

const stressPhases = [
    { name: 'warmup', seconds: 15, multiplier: 1 },
    { name: 'rps20', seconds: 180, multiplier: 1, measure: true },
    { name: 'ramp40', seconds: 15, multiplier: 2 },
    { name: 'rps40', seconds: 180, multiplier: 2, measure: true },
    { name: 'ramp60', seconds: 15, multiplier: 3 },
    { name: 'rps60', seconds: 180, multiplier: 3, measure: true },
    { name: 'cooldown', seconds: 30, multiplier: 0 },
]

const phases = profile === 'stress' ? stressPhases : loadPhases

const loadEndpoints = {
    listings: { exec: 'searchListings', rps: 12, p95: 250, p99: 500 },
    bookings: { exec: 'listBookings', rps: 3, p95: 300, p99: 600 },
    login: { exec: 'login', rps: 2, p95: 500, p99: 1000 },
    message: { exec: 'sendMessage', rps: 3, p95: 350, p99: 700 },
}

const smokeOptions = {
    vus: 1,
    duration: '30s',
    thresholds: {
        checks: ['rate==1'],
        iterations: ['count>0'],
    },
}

function arrivalOptions() {
    const scenarios = {}
    const thresholds = { dropped_iterations: profile === 'load' ? ['count==0'] : [] }
    const peakMultiplier = Math.max(...phases.map((phase) => phase.multiplier))
    const measuredPhases = phases.filter((phase) => phase.measure)

    for (const [endpoint, target] of Object.entries(loadEndpoints)) {
        scenarios[endpoint] = {
            executor: 'ramping-arrival-rate',
            exec: target.exec,
            startRate: 0,
            timeUnit: '1s',
            preAllocatedVUs: target.rps * peakMultiplier,
            maxVUs: target.rps * peakMultiplier * 5,
            gracefulStop: '15s',
            stages: phases.map((phase) => ({
                duration: `${phase.seconds}s`,
                target: target.rps * phase.multiplier,
            })),
        }

        for (const phase of measuredPhases) {
            const tags = `{endpoint:${endpoint},phase:${phase.name}}`
            // Stress reports the same metrics without treating Load SLOs as pass/fail criteria.
            thresholds[`http_req_duration${tags}`] = profile === 'load'
                ? [`p(95)<${target.p95}`, `p(99)<${target.p99}`]
                : []
            thresholds[`request_error${tags}`] = profile === 'load' ? ['rate<0.01'] : []
            thresholds[`http_reqs${tags}`] = ['count>0']
        }
    }

    return {
        scenarios,
        thresholds,
        summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(95)', 'p(99)'],
    }
}

export const options = profile === 'smoke' ? smokeOptions : arrivalOptions()

function requestPhase() {
    if (profile === 'smoke') return 'smoke'

    let remainingSeconds = (Date.now() - exec.scenario.startTime) / 1000
    for (const phase of phases) {
        remainingSeconds -= phase.seconds
        if (remainingSeconds < 0) return phase.name
    }
    return 'cooldown'
}

function requestParams(endpoint, headers, phase = requestPhase()) {
    const params = { headers, tags: { endpoint, phase } }
    if (profile !== 'smoke') {
        params.redirects = 0
        params.timeout = '10s'
    }
    return params
}

function recordCheck(response, name, assertion, tags) {
    const passed = check(response, { [name]: assertion }, tags)
    if (profile !== 'smoke') requestError.add(!passed, tags)
}

function readJson(response) {
    try {
        return response.json()
    } catch {
        return null
    }
}

function authenticate(phase) {
    const params = requestParams('login', json, phase)
    const response = http.post(
        `${baseUrl}/api/v1/auth/login`,
        JSON.stringify({ email: __ENV.TEST_EMAIL, password: __ENV.TEST_PASSWORD }),
        params,
    )
    const token = readJson(response)?.accessToken
    recordCheck(response, 'Вход: HTTP 200 и accessToken',
        (r) => r.status === 200 && typeof token === 'string' && token.length > 0, params.tags)
    return response.status === 200 && typeof token === 'string' ? token : null
}

export function setup() {
    const token = authenticate('setup')
    if (!token) throw new Error('Вход тестового гостя не удался')
    return { token }
}

export function login() {
    authenticate()
}

export function searchListings() {
    const params = requestParams('listings', {})
    const response = http.get(`${baseUrl}/api/v1/listings?rentMode=DAILY&page=0&size=20`, params)
    recordCheck(response, 'Поиск: HTTP 200 и непустой список', (r) => {
        const content = readJson(r)?.content
        return r.status === 200 && Array.isArray(content) && content.length > 0
    }, params.tags)
}

export function listBookings({ token }) {
    const params = requestParams('bookings', { Authorization: `Bearer ${token}` })
    const response = http.get(`${baseUrl}/api/v1/bookings?page=0&size=20`, params)
    recordCheck(response, 'Брони: HTTP 200 и нужная запись', (r) => {
        const content = readJson(r)?.content
        return r.status === 200 && Array.isArray(content) &&
            content.some((booking) => String(booking?.id) === __ENV.BOOKING_ID)
    }, params.tags)
}

export function sendMessage({ token }) {
    const params = requestParams('message', { ...json, Authorization: `Bearer ${token}` })
    const content = `Тестовое сообщение ${profile[0].toUpperCase()}${profile.slice(1)}`
    const message = http.post(
        `${baseUrl}/api/v1/chats/${__ENV.CHAT_ID}/messages`,
        JSON.stringify({ content }),
        params,
    )
    recordCheck(message, 'Сообщение: HTTP 201, верный чат и текст', (r) => {
        const body = readJson(r)
        return r.status === 201 && Boolean(body?.id) &&
            String(body.chatId) === __ENV.CHAT_ID && body.content === content
    }, params.tags)
}

export default function runScenario(session) {
    searchListings()
    listBookings(session)
    login()
    sendMessage(session)
    sleep(1)
}
