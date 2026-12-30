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

wait_for_http() {
    local service=$1
    shift
    wait_for "$service" bash -c '
        status=$(curl -sS -m 5 -o /dev/null -w "%{http_code}" "$@") && [[ $status == 200 ]]
    ' _ "$@"
}

wait_for MySQL bash -c 'exec 3<>/dev/tcp/127.0.0.1/3306'
wait_for_http rfr-auth http://localhost:9001/.well-known/openid-configuration
wait_for_http rfr-api -H 'Content-Type: application/json' \
    -d '{"query":"{__typename}"}' http://localhost:8081/graphql
wait_for_http rfr-gql-client http://localhost:3001
