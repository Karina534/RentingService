# Реализовать мониторинг RentingService в Grafana

Этот ExecPlan описывает реализацию и ручную приёмку мониторинга. 
Он следует требованиям `.agent/PLANS.md` и должен поддерживаться при дальнейших изменениях.

## Purpose / Big Picture

После запуска Compose на Linux-ВМ пользователь сможет открыть один Grafana dashboard и увидеть 
CPU, память, диск и сеть хоста, ресурсы контейнеров, доступность пяти приложений и четырёх 
инфраструктурных сервисов, а также логи контейнеров, отфильтрованные по сервису и контейнеру. 
Grafana доступна через SSH-туннель. Сборку и проверки выполняет пользователь.

## Progress

- [x] (2026-11-15) Добавлены Actuator и Prometheus registry, защищённые health/metrics endpoints для пяти приложений.
- [x] (2026-11-15) Добавлены Compose-сервисы Prometheus, Node Exporter, cAdvisor, Loki, Alloy, Docker Socket Proxy и Grafana.
- [x] (2026-11-15) Добавлены конфигурации сбора метрик и логов, Grafana datasources и dashboard.
- [x] (2026-11-15) Добавлены инструкции ручной настройки/проверки и обзор Sentry в `monitoring/README.md`.
- [x] (2026-11-15) По просьбе пользователя удалён Blackbox Exporter; индикаторы показывают доступность scrape endpoint метрик пяти приложений.
- [ ] Проверки конфигурации, сборку и запуск выполняет пользователь на Linux-ВМ; агент их не запускал по прямому указанию пользователя.

## Surprises & Discoveries

- Observation: `notification-service` был настроен как non-web-приложение, поэтому не мог отвечать на health endpoint.
  Evidence: в его `application.yml` был `spring.main.web-application-type: none`; настройка удалена, приложению назначен 
  внутренний порт 8086 и импортирована общая конфигурация безопасности.
- Observation: Alloy для фильтрации логов по Compose-сервису должен получить Docker metadata.
  Evidence: добавлен Docker Socket Proxy с отключёнными POST-запросами, без публикации порта 
  и на отдельной внутренней сети только с Alloy.
- Observation: импорт общей Spring Security конфигурации требует JWT secret уже при старте notification-service.
  Evidence: конструктор `JwtTokenProvider` строит ключ из `AppProperties.jwt.secret`; в notification-service 
  добавлена привязка `app.jwt.secret` к имеющейся переменной `JWT_SECRET`.
- Observation: Promtail снят с поддержки 2 марта 2026 года и удалён из новой ветки Loki.
  Evidence: используется Alloy. Документация: https://grafana.com/docs/loki/latest/send-data/promtail/.
- Observation: пользователь попросил убрать Blackbox Exporter.
  Evidence: удалён exporter и его конфигурация; дашборд использует встроенную метрику Prometheus `up` для scrape метрик пяти Spring-приложений. Проверки PostgreSQL, Kafka, MailHog и nginx из дашборда удалены.

## Decision Log

- Decision: использовать Alloy вместо Promtail.
  Rationale: Promtail достиг EOL и больше не развивается; Alloy — поддерживаемый сборщик логов Grafana для Loki.
  Date/Author: 2026-11-15 / Codex.
- Decision: добавить Actuator в общую Maven-зависимость и открыть только health и Prometheus endpoints.
  Rationale: пять приложений используют `renting-common`; единое разрешение в общей Spring Security конфигурации проще и не открывает весь Actuator.
  Date/Author: 2026-11-15 / Codex.
- Decision: перевод notification-service в web-режим с портом 8086.
  Rationale: иначе Prometheus не мог бы собирать его `/actuator/prometheus` metrics endpoint.
  Date/Author: 2026-11-15 / Codex.
- Decision (superseded): добавить Blackbox проверки пяти приложений и четырёх инфраструктурных компонентов.
  Rationale: изначально эти probes планировались для проверки доступности; позже пользователь попросил удалить Blackbox Exporter.
  Date/Author: 2026-11-15 / Codex.
- Decision: удалить Blackbox Exporter и показывать доступность приложений через Prometheus `up`.
  Rationale: пользователь попросил убрать Blackbox Exporter; `up` уже входит в Prometheus и показывает, удаётся ли получить метрики с каждого приложения. Инфраструктурные probes исключены.
  Date/Author: 2026-11-15 / Codex.
- Decision: описать Sentry без SDK/DSN.
  Rationale: он полезен для сбора исключений и stack trace, но не нужен для трёх запрошенных задач мониторинга и добавил бы внешнюю зависимость.
  Date/Author: 2026-11-15 / Codex.
- Decision: хранить метрики Prometheus 15 дней и логи Loki 7 дней; ограничить Docker JSON logs 3 файлами по 10 MiB.
  Rationale: ограниченный объём подходит учебной однохостовой ВМ и сохраняет достаточно данных для просмотра.
  Date/Author: 2026-11-15 / Codex.

## Outcomes & Retrospective

Добавлена конфигурация наблюдаемости в Compose и отдельной папке `monitoring/`. 
Пользователь должен добавить пароль Grafana в `.env`, затем выполнить инструкции из 
`monitoring/README.md`. Проверки не запускались; фактическая приёмка на Linux-ВМ остаётся за пользователем.

## Context and Orientation

Корневой `compose.yaml` запускает RentingService и теперь включает monitoring stack. 
Spring приложения наследуют Actuator и Prometheus registry через `renting-common/pom.xml`. 
Общая защита маршрутов находится в `renting-common/src/main/java/org/renting/common/config/CommonSecurityConfiguration.java`. 
Настройки endpoints заданы в `application.yml` пяти приложений; notification-service слушает порт 8086, 
так как в нём раньше был отключён web runtime.

`monitoring/prometheus/prometheus.yml` определяет сбор host/container/application метрик. 
`up{job="spring-apps"}` показывает, доступен ли Prometheus scrape endpoint приложения; 
это не заменяет health/readiness проверки. `monitoring/loki/loki.yml` хранит логи на filesystem 
с retention 168 часов. `monitoring/alloy/config.alloy` обнаруживает Compose-контейнеры, 
добавляет метки и направляет Docker logs в Loki. Grafana автоматически подключает источники и 
загружает JSON dashboard из `monitoring/grafana/`.

## Plan of Work

В общей Maven-библиотеке подключить Actuator и Prometheus registry; для пяти приложений разрешить 
health и Prometheus scrape endpoints, оставив остальные маршруты за существующей авторизацией. 
Для notification-service включить HTTP runtime и безопасную общую конфигурацию, 
поскольку прежде он не обслуживал HTTP-запросы.

В Compose добавить Node Exporter, cAdvisor, Prometheus, Loki, Alloy, Grafana и Docker Socket Proxy. 
Сервисы мониторинга и приложения не публиковать на хост; Grafana привязать к `127.0.0.1:3000`. 
Ограничить доступ к Docker API внутренней сетью `docker-api`, доступной только Alloy и Socket Proxy. 
Ограничить срок хранения метрик/логов и объём Docker logs.

Добавить конфигурации Prometheus, Loki и Alloy, затем provisioning Grafana с источниками Prometheus/Loki и 
русскоязычным дашбордом. Добавить README с объяснением компонентов, кратким обзором Sentry и последовательностью 
ручной проверки.

## Concrete Steps

Пользователь выполняет на Linux-ВМ из корня репозитория. Сначала добавить в существующий `
.env` `GRAFANA_ADMIN_USER=admin` и `GRAFANA_ADMIN_PASSWORD=<длинный-уникальный-пароль>`, 
не перезаписывая остальные секреты. Затем:

    docker compose config
    docker compose up --build -d
    docker compose ps

Открыть туннель со своего компьютера:

    ssh -L 3000:127.0.0.1:3000 <пользователь>@<адрес-ВМ>

Перейти на `http://localhost:3000`. Для проверки отказа выполнить на 
ВМ `docker compose stop listing-service`, убедиться в красном health статусе и 
выполнить `docker compose start listing-service`.

## Validation and Acceptance

При `docker compose config` не должно быть ошибок YAML или отсутствующих переменных. 
После запуска пять Spring-сервисов и четыре инфраструктурных сервиса должны работать, 
а migrator — завершиться кодом 0. Grafana автоматически показывает данные по CPU/RAM/диску/сети, 
метрики контейнеров, общий и отдельные статусы пяти Spring scrape targets, а также контейнерные логи 
с фильтрами по service/container и поиском по тексту.

Остановка `listing-service` должна в течение интервала опроса изменить его метрику `up` 
и общий статус сбора метрик на ошибку; запуск должен восстановить статус после возвращения 
приложения. Этот индикатор не проверяет состояние БД/Kafka внутри приложения. 
Grafana должна быть доступна через SSH-туннель, тогда как Prometheus, Loki, exporters и 
Docker Socket Proxy не должны иметь опубликованных внешних портов. Инструкции с 
ожидаемыми наблюдениями и командами диагностики находятся в `monitoring/README.md`.

## Idempotence and Recovery

Compose использует именованные volumes для PostgreSQL/Kafka и новых компонентов, 
поэтому повторный `docker compose up -d` сохраняет состояние. 
Не удалять volumes при обычном перезапуске. При ошибке мониторинга 
посмотреть `docker compose logs <имя-сервиса>`, исправить соответствующий 
файл в `monitoring/` и повторить `docker compose up -d`. Grafana начальный 
пароль хранится только в `.env`; не коммитить `.env`.

## Artifacts and Notes

Основные файлы: корневой `compose.yaml`, Maven-конфигурация `renting-common/pom.xml`, 
Actuator-настройки приложений и все конфигурации/дашборд в `monitoring/`. `.env.example` 
содержит только пример имени переменной пароля.

Агент не выполнял `docker compose config`, Maven build, тесты или запуск контейнеров 
по указанию пользователя. Docker Socket Proxy ограничивает HTTP методы до чтения, но Docker 
metadata всё равно чувствительны; proxy оставлен только на отдельной внутренней сети с Alloy.

## Interfaces and Dependencies

Spring endpoints внутри Compose: `/actuator/health` и `/actuator/prometheus`. 
Метрики доступны Prometheus на портах приложений 8082–8086; notification-service использует 
8086. Доступность в Grafana берётся из `up{job="spring-apps"}`. Инфраструктурные HTTP/TCP probes 
8087. в текущем упрощённом варианте отсутствуют. Grafana datasource UIDs — `prometheus` и `loki`; 
8088. dashboard UID — `renting-service-monitoring`.
