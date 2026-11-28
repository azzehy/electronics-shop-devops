#!/usr/bin/env bash
# One-time SonarQube setup, done through its REST API (repeatable, no clicking):
#   1. replace the default admin/admin password with SONAR_ADMIN_PASSWORD from .env
#   2. create the "electronics-shop" quality gate (= "Sonar way" without the coverage condition)
#   3. register the webhook that tells Jenkins when an analysis is finished
#   4. generate an analysis token for Jenkins and save it as SONAR_TOKEN in .env
#
# Usage (from the project root, with the CI/CD stack running):  bash jenkins/sonar-setup.sh
set -euo pipefail

ENV_FILE=".env"
SONAR_URL="${SONAR_URL:-http://localhost:9000}"
GATE="electronics-shop"

value_of() { grep -E "^$1=" "$ENV_FILE" | head -1 | cut -d= -f2-; }
ADMIN_PASSWORD="$(value_of SONAR_ADMIN_PASSWORD)"
[ -n "$ADMIN_PASSWORD" ] || { echo "SONAR_ADMIN_PASSWORD is missing in $ENV_FILE"; exit 1; }

echo "Waiting for SonarQube at $SONAR_URL ..."
until curl -fs "$SONAR_URL/api/system/status" | grep -q '"status":"UP"'; do sleep 5; done

# 1. Admin password
# SonarQube's documented factory login, used once to replace it (not a secret)
DEFAULT_LOGIN="admin:admin" # gitleaks:allow
if curl -fs -u "$DEFAULT_LOGIN" "$SONAR_URL/api/authentication/validate" | grep -q '"valid":true'; then
  # Password policy: at least 12 characters with an uppercase letter, a lowercase letter, a digit and a symbol
  RESPONSE_FILE="$(mktemp)"
  STATUS="$(curl -s -o "$RESPONSE_FILE" -w '%{http_code}' -u "$DEFAULT_LOGIN" -X POST "$SONAR_URL/api/users/change_password" \
       --data-urlencode "login=admin" --data-urlencode "previousPassword=admin" \
       --data-urlencode "password=$ADMIN_PASSWORD")"
  if [ "$STATUS" != "204" ]; then
    echo "Could not change the admin password: $(cat "$RESPONSE_FILE")"; rm -f "$RESPONSE_FILE"; exit 1
  fi
  rm -f "$RESPONSE_FILE"
  echo "1. Default admin password replaced"
else
  echo "1. Admin password already changed"
fi
api() { curl -fs -u "admin:$ADMIN_PASSWORD" "$@"; }

# 2. Quality gate: copy of "Sonar way" without "coverage on new code >= 80%"
#    (the project starts with few tests; coverage is still measured and shown, just not blocking yet)
if ! api "$SONAR_URL/api/qualitygates/show?name=$GATE" > /dev/null 2>&1; then
  api -X POST "$SONAR_URL/api/qualitygates/copy" --data-urlencode "sourceName=Sonar way" --data-urlencode "name=$GATE" > /dev/null
fi
COVERAGE_ID="$(api "$SONAR_URL/api/qualitygates/show?name=$GATE" \
  | grep -oE '\{[^{}]*"metric":"new_coverage"[^{}]*\}' | grep -oE '"id":"?[^",]+' | head -1 | sed -E 's/"id":"?//' || true)"
if [ -n "$COVERAGE_ID" ]; then
  api -X POST "$SONAR_URL/api/qualitygates/delete_condition" --data-urlencode "id=$COVERAGE_ID" > /dev/null
fi
api -X POST "$SONAR_URL/api/qualitygates/set_as_default" --data-urlencode "name=$GATE" > /dev/null
echo "2. Quality gate '$GATE' is the default"

# 3. Webhook: SonarQube -> Jenkins (both containers are on the same Docker network)
#    By default SonarQube refuses webhooks to private addresses (protection against SSRF).
#    Jenkins IS on our private Docker network, so we allow internal webhook targets.
api -X POST "$SONAR_URL/api/settings/set" --data-urlencode "key=sonar.validateWebhooks" --data-urlencode "value=false" > /dev/null
if ! api "$SONAR_URL/api/webhooks/list" | grep -q '"name":"jenkins"'; then
  api -X POST "$SONAR_URL/api/webhooks/create" \
      --data-urlencode "name=jenkins" --data-urlencode "url=http://jenkins:8080/sonarqube-webhook/" > /dev/null
fi
echo "3. Webhook to Jenkins registered"

# 4. Token for Jenkins (re-created each time the script runs)
api -X POST "$SONAR_URL/api/user_tokens/revoke" --data-urlencode "name=jenkins" > /dev/null 2>&1 || true
TOKEN="$(api -X POST "$SONAR_URL/api/user_tokens/generate" \
          --data-urlencode "name=jenkins" --data-urlencode "type=GLOBAL_ANALYSIS_TOKEN" \
        | grep -oE '"token":"[^"]+"' | cut -d'"' -f4)"
[ -n "$TOKEN" ] || { echo "Could not generate a token"; exit 1; }
if grep -qE '^SONAR_TOKEN=' "$ENV_FILE"; then
  sed -i -E "s|^SONAR_TOKEN=.*|SONAR_TOKEN=$TOKEN|" "$ENV_FILE"
else
  echo "SONAR_TOKEN=$TOKEN" >> "$ENV_FILE"
fi
echo "4. Analysis token saved as SONAR_TOKEN in $ENV_FILE"

echo
echo "Done. Recreate Jenkins so it loads the token:"
echo "  docker compose -f docker-compose.jenkins.yml up -d jenkins"
