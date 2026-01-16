#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "Seeding events..."
# valid (current time minus 2 minutes)
NOW_MINUS_2M=$(python3 - <<'PY'
import datetime
print((datetime.datetime.now(datetime.timezone.utc)-datetime.timedelta(minutes=2)).replace(microsecond=0).isoformat())
PY
)
curl -s -o /dev/null -w "%{http_code}\n" \
  -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/usage-events \
  -d '{
        "eventId": "evt-demo-1",
        "customerId": "cust-demo",
        "metric": "api_calls",
        "quantity": 3,
        "eventTime": "'"${NOW_MINUS_2M}"'",
        "source": "demo",
        "schemaVersion": 1
      }'

echo "Seeding duplicate event..."
curl -s -o /dev/null -w "%{http_code}\n" \
  -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/usage-events \
  -d '{
        "eventId": "evt-demo-1",
        "customerId": "cust-demo",
        "metric": "api_calls",
        "quantity": 1,
        "eventTime": "2026-01-16T10:00:10Z",
        "source": "demo",
        "schemaVersion": 1
      }'

echo "Seeding late event..."
curl -s -o /dev/null -w "%{http_code}\n" \
  -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/usage-events \
  -d '{
        "eventId": "evt-demo-late",
        "customerId": "cust-demo",
        "metric": "api_calls",
        "quantity": 2,
        "eventTime": "2024-01-01T00:00:00Z",
        "source": "demo",
        "schemaVersion": 1
      }'

echo "Seeding invalid event (expect 400)..."
curl -s -o /dev/null -w "%{http_code}\n" \
  -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/usage-events \
  -d '{
        "eventId": "",
        "customerId": "cust-demo",
        "metric": "api_calls",
        "quantity": -1,
        "eventTime": "2026-01-16T10:00:00Z",
        "source": "demo",
        "schemaVersion": 1
      }'

sleep 2

echo "Fetching aggregates..."
curl -s \
  -H "X-Internal-Token: ${INTERNAL_API_TOKEN:-internal-secret}" \
  -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  "http://localhost:8081/aggregates/cust-demo?from=2026-01-16&to=2026-01-16"

echo ""
echo "Waiting for aggregation to settle..."
sleep 3

echo "Invoice preview..."
curl -s -u "${SECURITY_BASIC_USER:-admin}:${SECURITY_BASIC_PASSWORD:-admin}" \
  "http://localhost:8082/invoice-preview?customerId=cust-demo&startDate=2026-01-16&endDate=2026-01-16"

echo ""
echo "Open Grafana: http://localhost:3000 (admin/admin) -> Billing Overview"
echo "Open Swagger: http://localhost:8080/swagger-ui/index.html , http://localhost:8081/swagger-ui/index.html , http://localhost:8082/swagger-ui/index.html"
