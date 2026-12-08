#!/usr/bin/env bash
# Run the full suite: starts the local CONNECT forwarder (sandbox only),
# then runs `mvn test`. Maven and the truststore live under
# ~/workspace/.tools; override MAVEN_HOME / TRUSTSTORE to change them.
set -euo pipefail
cd "$(dirname "$0")"

MAVEN_HOME="${MAVEN_HOME:-$HOME/workspace/.tools/apache-maven-3.9.9}"
TRUSTSTORE="${TRUSTSTORE:-$HOME/workspace/.tools/certs/egress-truststore.jks}"
export MAVEN_OPTS="-Djava.net.preferIPv4Stack=true -Djavax.net.ssl.trustStore=${TRUSTSTORE} -Djavax.net.ssl.trustStorePassword=changeit ${MAVEN_OPTS:-}"

PROXY_PID=""
if ! (exec 3<>/dev/tcp/127.0.0.1/18080) 2>/dev/null; then
  echo "Starting local CONNECT forwarder on 127.0.0.1:18080 ..."
  python3 tools/local_proxy.py > /tmp/local-proxy.log 2>&1 &
  PROXY_PID=$!
  for _ in $(seq 1 20); do
    (exec 3<>/dev/tcp/127.0.0.1/18080) 2>/dev/null && break
    sleep 0.5
  done
fi
trap 'if [ -n "$PROXY_PID" ]; then kill "$PROXY_PID" 2>/dev/null || true; fi' EXIT

"$MAVEN_HOME/bin/mvn" -U test "$@"
