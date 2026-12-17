#!/usr/bin/env bash
# Creates (or updates) the Kubernetes Secret "shop-secrets" from the .env file.
#
#   Usage (Git Bash, from the project root):  bash k8s/create-secrets.sh [path/to/.env]
#
# Why a script and not a YAML file: a Secret manifest would contain the passwords (only base64-encoded,
# which is NOT encryption), so it could never be committed. The values stay in the git-ignored .env.
# Only the keys the application needs are copied (least privilege): the Jenkins, SonarQube and
# GHCR tokens in .env never enter the cluster.
set -euo pipefail

ENV_FILE="${1:-.env}"
NAMESPACE="electronics-shop"
SECRET="shop-secrets"

REQUIRED=(JWT_SECRET)
# DB_PASSWORD falls back to the same local default as docker-compose.yml (${DB_PASSWORD:-shop-root-pw})
DB_PASSWORD_DEFAULT="shop-root-pw"
OPTIONAL=(DB_PASSWORD ADMIN_EMAIL ADMIN_PASSWORD ADMIN_NAME CLOUDINARY_CLOUD_NAME CLOUDINARY_API_KEY CLOUDINARY_API_SECRET MAIL_USERNAME MAIL_PASSWORD)

[ -f "$ENV_FILE" ] || { echo "No $ENV_FILE file (copy .env.example and fill it in)" >&2; exit 1; }

# Temporary file holding only the selected keys, readable by us only, deleted on exit whatever happens.
# (Passing values with --from-literal would show them in the process list.)
TMP="$(mktemp)"
chmod 600 "$TMP"
trap 'rm -f "$TMP"' EXIT

for key in "${REQUIRED[@]}" "${OPTIONAL[@]}"; do
  line="$(grep -E "^${key}=" "$ENV_FILE" | tail -n 1 | tr -d '\r' || true)"
  if [ -z "${line#*=}" ] && [ "$key" = "DB_PASSWORD" ]; then
    echo "  (DB_PASSWORD not set: using the local default, as docker compose does)"
    line="DB_PASSWORD=${DB_PASSWORD_DEFAULT}"
  fi
  if [ -z "${line#*=}" ]; then
    for r in "${REQUIRED[@]}"; do
      [ "$r" = "$key" ] && { echo "Missing required $key in $ENV_FILE" >&2; exit 1; }
    done
    echo "  (optional $key not set, skipped)"
    continue
  fi
  echo "$line" >> "$TMP"
done

# "create --dry-run -o yaml | apply" = create the Secret, or update it if it already exists (idempotent)
kubectl create secret generic "$SECRET" -n "$NAMESPACE" --from-env-file="$TMP" --dry-run=client -o yaml \
  | kubectl apply -f -

echo "Secret $SECRET in namespace $NAMESPACE now has these keys (values are never printed):"
kubectl get secret "$SECRET" -n "$NAMESPACE" -o go-template='{{range $k, $v := .data}}  {{$k}}{{"\n"}}{{end}}'
