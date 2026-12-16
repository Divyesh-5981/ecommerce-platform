#!/usr/bin/env bash
# The runtime image has no curl or wget, so this speaks HTTP over a plain bash socket.
set -euo pipefail

exec 3<>"/dev/tcp/127.0.0.1/$1"
printf 'GET /actuator/health/readiness HTTP/1.0\r\nHost: localhost\r\n\r\n' >&3
read -r status_line <&3
[[ $status_line == *" 200"* ]]
