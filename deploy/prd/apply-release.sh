#!/bin/bash
# CI 가 GHCR 에 올린 이미지(sha-<커밋>)를 받아 기술 블로그를 교체한다. 실패하면 직전 이미지로 되돌린다.
# 설치 위치: /usr/local/sbin/techblog-apply-release (root 소유, 755)
set -euo pipefail
umask 077
unset API_IMAGE WEB_IMAGE DOCKER_HOST DOCKER_CONTEXT COMPOSE_PROFILES COMPOSE_PROJECT_NAME

readonly root=/var/lib/seulgae-techblog
readonly state=$root/state
readonly registry=ghcr.io/seulgae/seulgae-tech-blog

fail() { echo "$*" >&2; exit 1; }
[[ $EUID == 0 && $(hostname -s) == seulgae-lab ]] || fail 'Run as root on the production host.'
request_run=${1:-}
request_sha=${2:-}
[[ $# -eq 2 && $request_run =~ ^[1-9][0-9]*$ && $request_sha =~ ^[0-9a-f]{40}$ ]] || fail 'Expected a CI run ID and SHA.'
[[ -f $root/.env ]] || fail 'Missing root-managed .env.'
[[ ! -f $state/recovery-required ]] || fail 'Resolve the previous deployment failure first.'

exec 9>"$state/deploy.lock"
flock -w 120 9 || fail 'Another deployment is active.'
stage=$(mktemp -d "$state/.release.XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT
mkdir "$stage/docker"
export DOCKER_CONFIG="$stage/docker"

if [[ -f $state/current.env ]] && grep -Fxq "DEPLOYED_SHA=$request_sha" "$state/current.env"; then
    echo 'Release already deployed.'
    exit 0
fi

# 비공개 패키지: read:packages 권한 토큰으로 받는다.
docker login ghcr.io --username "$(<"$root/secrets/ghcr-user")" --password-stdin <"$root/secrets/ghcr-token" >/dev/null

candidate=$stage/candidate.env
printf 'API_IMAGE=%s\nWEB_IMAGE=%s\nDEPLOYED_SHA=%s\nCI_RUN_ID=%s\n' \
    "$registry-api:sha-$request_sha" "$registry-web:sha-$request_sha" "$request_sha" "$request_run" >"$candidate"

compose() {
    local env_file=$1
    shift
    docker compose --env-file "$root/.env" --env-file "$env_file" -f "$root/control/compose.yaml" "$@"
}

compose "$candidate" pull api web
for service in api web; do
    revision=$(docker image inspect --format '{{ index .Config.Labels "org.opencontainers.image.revision" }}' \
        "$registry-$service:sha-$request_sha")
    [[ $revision == "$request_sha" ]] || fail "Image revision of $service differs from the CI commit."
done

port=$(compose "$candidate" config --format json | jq -er '.services.web.ports[0] | select(.host_ip == "127.0.0.1") | .published')
[[ $port =~ ^[0-9]{1,5}$ ]] || fail 'Invalid loopback web port.'
healthy() {
    local env_file=$1
    for ((attempt = 0; attempt < 60; attempt++)); do
        if compose "$env_file" exec -T api wget -q -T 2 -O - http://127.0.0.1:8080/actuator/health |
            jq -e '.status == "UP"' >/dev/null &&
            curl -fsS --max-time 2 "http://127.0.0.1:$port/api/categories" | jq -e 'length > 0' >/dev/null &&
            curl -fsS --max-time 2 -o /dev/null "http://127.0.0.1:$port/"; then
            return 0
        fi
        sleep 2
    done
    return 1
}

# Flyway 는 api 가 뜨면서 migrator 계정으로 실행한다. 스키마는 앞으로만 바뀌므로 되돌릴 때 DB 는 그대로 둔다.
cp "$candidate" "$state/recovery-required"
if compose "$candidate" up -d --pull never api web && healthy "$candidate"; then
    mv -Tf "$candidate" "$state/current.env"
    rm -f "$state/recovery-required"
    echo "Deployed $request_sha from GitHub Actions run $request_run."
elif [[ -f $state/current.env ]] && compose "$state/current.env" up -d --pull never api web && healthy "$state/current.env"; then
    rm -f "$state/recovery-required"
    fail 'New release failed health checks. Restored the preceding images.'
else
    fail 'New release failed health checks. Check: docker compose -p techblog logs api'
fi
