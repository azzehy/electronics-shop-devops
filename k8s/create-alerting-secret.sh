#!/usr/bin/env bash
# Creates (or updates) the Secret "alertmanager-discord" from DISCORD_WEBHOOK_URL in the .env file.
#   Usage (Git Bash, from the project root):  bash k8s/create-alerting-secret.sh [path/to/.env]
#   DRY_RUN=1 prints the Secret instead of creating it.
#
# The webhook URL is a password: whoever has it can post in the channel. So it never goes in Git;
# Alertmanager reads it from a file mounted from this Secret. The value is never printed.
set -euo pipefail

ENV_FILE="${1:-.env}"
[ -f "$ENV_FILE" ] || { echo "No $ENV_FILE file" >&2; exit 1; }

URL="$(grep -E '^DISCORD_WEBHOOK_URL=' "$ENV_FILE" | tail -n 1 | cut -d= -f2- | tr -d '\r"'"'"' ' || true)"
[[ "$URL" =~ ^https://(discord|discordapp)\.com/api/webhooks/[0-9]+/.+ ]] \
  || { echo "DISCORD_WEBHOOK_URL is missing in $ENV_FILE, or is not a Discord webhook URL" >&2; exit 1; }

# Through a temporary file readable by us only, not --from-literal: arguments show in the process list.
TMP="$(mktemp)"; chmod 600 "$TMP"; trap 'rm -f "$TMP"' EXIT
printf 'webhook-url=%s\n' "$URL" > "$TMP"
kubectl create secret generic alertmanager-discord -n monitoring \
  --from-env-file="$TMP" --dry-run=client -o yaml | kubectl apply ${DRY_RUN:+--dry-run=client -o yaml} -f -
