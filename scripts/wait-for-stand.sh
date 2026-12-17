#!/usr/bin/env bash
set -euo pipefail

wait_timeout=${WAIT_TIMEOUT:-180}
if [[ ! $wait_timeout =~ ^[0-9]+$ ]]; then
    echo 'WAIT_TIMEOUT должен быть целым числом секунд' >&2
    exit 1
fi

deadline=$((10#$wait_timeout))
SECONDS=0

wait_for() {
    local service=$1
    shift
    local remaining probe_timeout

    while (( (remaining = deadline - SECONDS) > 0 )); do
        probe_timeout=$((remaining < 5 ? remaining : 5))
        if timeout "$probe_timeout" "$@" >/dev/null 2>&1; then
            echo "$service готов"
            return
        fi

        remaining=$((deadline - SECONDS))
        if (( remaining > 0 )); then
            sleep "$((remaining < 2 ? remaining : 2))"
        fi
    done

    echo "$service не поднялся за $wait_timeout с" >&2
    exit 1
}

wait_for MySQL bash -c 'exec 3<>/dev/tcp/127.0.0.1/3306'
wait_for rfr-auth curl -fsS -m 5 http://localhost:9001/.well-known/openid-configuration
wait_for rfr-api curl -sS -m 5 -X POST -H 'Content-Type: application/json' \
    -d '{"query":"{__typename}"}' http://localhost:8081/graphql
wait_for rfr-gql-client curl -fsS -m 5 http://localhost:3001
