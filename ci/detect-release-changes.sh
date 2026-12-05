#!/usr/bin/env bash
set -euo pipefail

if (( $# < 1 || $# > 2 )); then
  echo 'Usage: bash ci/detect-release-changes.sh <before> [after]' >&2
  exit 2
fi

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
before=$1
after=$(git -C "$repo_root" rev-parse --verify --end-of-options "${2:-HEAD}^{commit}")

release_paths=(
  ':(glob)renting-*/src/main/**'
  ':(glob)renting-*/pom.xml'
  pom.xml
  Dockerfile
  .dockerignore
  compose.build.yaml
  mvnw
  .mvn/
  k8s/apps/
  k8s/migrations/
  ':(exclude,glob)**/*.md'
)

release_needed=false
if [[ "$before" =~ ^0+$ ]] ||
   ! base=$(git -C "$repo_root" rev-parse --verify --quiet --end-of-options "$before^{commit}"); then
  echo 'Previous commit is unavailable; a full release is needed.' >&2
  release_needed=true
else
  changed=$(git -C "$repo_root" diff --name-only --no-renames "$base" "$after" -- "${release_paths[@]}")
  if [[ -n "$changed" ]]; then
    printf 'Release files changed:\n%s\n' "$changed" >&2
    release_needed=true
  fi
fi

printf 'release_needed=%s\n' "$release_needed"
if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  printf 'release_needed=%s\n' "$release_needed" >> "$GITHUB_OUTPUT"
fi
