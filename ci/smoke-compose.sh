#!/usr/bin/env bash
set -euo pipefail

release_tag=${1:-${RENTING_IMAGE_TAG:-}}
if (( $# > 1 )) || [[ ! "$release_tag" =~ ^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$ ]]; then
  echo 'Usage: bash ci/smoke-compose.sh <release-tag> (or set RENTING_IMAGE_TAG)' >&2
  exit 2
fi

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
workdir=$(mktemp -d "${TMPDIR:-/tmp}/renting-smoke.XXXXXXXX")
suffix=${workdir##*.}
project="renting-smoke-${suffix,,}"
compose=(docker compose --project-name "$project" --env-file "$workdir/.env"
  -f "$workdir/compose.yaml" -f "$workdir/compose.smoke.yaml")
started=false

cleanup() {
  local status=$?
  if [[ "$started" == true ]]; then
    if (( status != 0 )); then
      "${compose[@]}" ps -a >&2 || true
      "${compose[@]}" logs --tail=80 >&2 || true
    fi
    if ! "${compose[@]}" down --volumes --remove-orphans >&2 && (( status == 0 )); then
      status=1
    fi
  fi
  rm -f -- "$workdir/.env" "$workdir/compose.yaml" "$workdir/compose.smoke.yaml"
  rmdir -- "$workdir"
  exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

registry=${YC_REGISTRY_PREFIX:-}
registry=${registry%/}
if [[ -n "$registry" ]]; then
  pull_policy=always
else
  registry=renting-service
  pull_policy=never
fi

export RENTING_IMAGE_TAG="$release_tag"
export SMOKE_MIGRATOR_IMAGE="$registry/renting-db-migrator:$release_tag"
export SMOKE_LISTING_IMAGE="$registry/renting-listing-service:$release_tag"
export SMOKE_PULL_POLICY="$pull_policy"
unset POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD JWT_SECRET INTERNAL_SERVICE_TOKEN GRAFANA_ADMIN_PASSWORD

cp -- "$repo_root/compose.yaml" "$workdir/compose.yaml"
cat > "$workdir/.env" <<'EOF'
POSTGRES_DB=renting_service
POSTGRES_USER=postgres
POSTGRES_PASSWORD=ci-only-postgres-password
JWT_SECRET=ci-only-jwt-secret-at-least-thirty-two-characters
INTERNAL_SERVICE_TOKEN=ci-only-internal-service-token
GRAFANA_ADMIN_PASSWORD=ci-only-grafana-password
EOF
cat > "$workdir/compose.smoke.yaml" <<'EOF'
services:
  postgres:
    ports: !reset []
  migrator:
    image: ${SMOKE_MIGRATOR_IMAGE}
    pull_policy: ${SMOKE_PULL_POLICY}
  listing-service:
    image: ${SMOKE_LISTING_IMAGE}
    pull_policy: ${SMOKE_PULL_POLICY}
    ports:
      - "127.0.0.1::8082"
EOF

started=true
"${compose[@]}" up -d listing-service
address=$("${compose[@]}" port listing-service 8082)
curl --fail --silent --show-error --retry 30 --retry-delay 2 --retry-all-errors \
  --max-time 5 "http://$address/api/v1/listings" |
  jq -e '.content | type == "array"' > /dev/null
echo 'Listings smoke test passed.'
