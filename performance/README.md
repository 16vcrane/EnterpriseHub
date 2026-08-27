# Performance Checks

`enterprisehub-api-smoke.jmx` verifies one authenticated login and `/api/v1/auth/me`
through Nginx. It is a functional smoke plan, not a capacity test.

Run it only against a disposable or approved environment:

```powershell
jmeter -n -t performance/enterprisehub-api-smoke.jmx `
  -JHOST=localhost -JPORT=8088 `
  -l performance/results.jtl `
  -e -o performance/report
```

Docker-only run after `docker compose up`:

```powershell
docker run --rm --network enterprisehub_default `
  -v "${PWD}:/workspace" -w /workspace `
  maven:3.9.9-eclipse-temurin-17 `
  bash -lc "set -euo pipefail; \
    curl -fsSL https://archive.apache.org/dist/jmeter/binaries/apache-jmeter-5.6.3.tgz -o /tmp/apache-jmeter.tgz; \
    tar -xzf /tmp/apache-jmeter.tgz -C /tmp; \
    rm -rf /tmp/enterprisehub-report; \
    /tmp/apache-jmeter-5.6.3/bin/jmeter -n -t performance/enterprisehub-api-smoke.jmx \
      -JHOST=nginx -JPORT=80 \
      -l /tmp/enterprisehub-results.jtl \
      -e -o /tmp/enterprisehub-report"
```

No QPS, P95, P99, or cache-hit values are committed in this repository. They must be
captured from a real run together with the target environment, data volume, thread
profile, duration, and error count.
