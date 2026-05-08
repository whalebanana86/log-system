#!/bin/sh

set -eu

ES_URL="${ES_URL:-http://elasticsearch:9200}"

echo "[ilm-setup] waiting for Elasticsearch at ${ES_URL}"
until curl -fsS "${ES_URL}" >/dev/null 2>&1; do
  sleep 2
done

echo "[ilm-setup] creating ILM policies"
curl -fsS -X PUT "${ES_URL}/_ilm/policy/service-logs-policy" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-logs-policy.json >/dev/null

curl -fsS -X PUT "${ES_URL}/_ilm/policy/service-log-aggregates-policy" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-log-aggregates-policy.json >/dev/null

curl -fsS -X PUT "${ES_URL}/_ilm/policy/service-error-aggregates-policy" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-error-aggregates-policy.json >/dev/null

echo "[ilm-setup] creating index templates"
curl -fsS -X PUT "${ES_URL}/_index_template/service-logs-template" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-logs-template.json >/dev/null

curl -fsS -X PUT "${ES_URL}/_index_template/service-log-aggregates-template" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-log-aggregates-template.json >/dev/null

curl -fsS -X PUT "${ES_URL}/_index_template/service-error-aggregates-template" \
  -H "Content-Type: application/json" \
  --data-binary @/ilm/service-error-aggregates-template.json >/dev/null

echo "[ilm-setup] completed"
