#!/usr/bin/env bash
# Installs everything on the EKS cluster: Traefik, Argo CD, monitoring, logs, the shop.
# Same charts, same versions and same Argo CD Applications as on the laptop.
#   Before:  terraform -chdir=terraform/cluster apply
#   Usage (Git Bash):  bash k8s/aws/up.sh        (safe to run again if it stops half-way)
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
[ -f .env ] || die "no .env file: the shop's secrets come from it"

step "1/6 Connect to the cluster"
cluster_exists || die "no cluster yet. Create it first: terraform -chdir=$TF_DIR apply"
connect
kubectl wait --for=condition=Ready nodes --all --timeout=180s

step "2/6 Secrets (from .env, never printed)"
kubectl apply -f k8s/namespace.yaml
tmp="$(mktemp)"; chmod 600 "$tmp"; trap 'rm -f "$tmp"' EXIT
kubectl create namespace monitoring --dry-run=client -o yaml | kubectl apply -f - >/dev/null
if ! kubectl get secret shop-secrets -n electronics-shop >/dev/null 2>&1; then
  # The laptop accepts a default database password that is written in this public repo. Not here:
  # without DB_PASSWORD in .env, a random one is used (create-secrets.sh reads the LAST line).
  # Only on the first run: MySQL keeps the password it was created with.
  cat .env > "$tmp"
  grep -qE '^DB_PASSWORD=.+' .env || printf '\nDB_PASSWORD=%s\n' "$(openssl rand -hex 24)" >> "$tmp"
  bash k8s/create-secrets.sh "$tmp"
fi
if ! kubectl get secret grafana-admin -n monitoring >/dev/null 2>&1; then
  printf 'admin-user=admin\nadmin-password=%s\n' "$(openssl rand -hex 18)" > "$tmp"
  kubectl create secret generic grafana-admin -n monitoring --from-env-file="$tmp"
fi
bash k8s/create-alerting-secret.sh

step "3/6 Traefik and its load balancer (open to your address only)"
cidrs="$(terraform -chdir="$TF_DIR" output -json admin_cidrs | tr -d '\r\n')"
[[ "$cidrs" == \[\"* ]] || die "can't read admin_cidrs from Terraform"
helm repo add traefik https://traefik.github.io/charts --force-update >/dev/null
helm upgrade --install traefik traefik/traefik --version 43.3.1 \
  --namespace traefik --create-namespace -f k8s/aws/traefik-values.yaml \
  --set-json "service.spec.loadBalancerSourceRanges=$cidrs" >/dev/null

step "4/6 Argo CD"
helm repo add argo https://argoproj.github.io/argo-helm --force-update >/dev/null
helm upgrade --install argocd argo/argo-cd --version 10.20.12 \
  --namespace argocd --create-namespace -f k8s/argocd-values.yaml --wait --timeout 6m >/dev/null

step "5/6 Hand over to Argo CD: monitoring, logs, then the shop"
kubectl apply -f k8s/argocd-app-monitoring.yaml
for _ in $(seq 60); do kubectl get crd podmonitors.monitoring.coreos.com >/dev/null 2>&1 && break; sleep 5; done
kubectl get crd podmonitors.monitoring.coreos.com >/dev/null || die "monitoring didn't install the PodMonitor type; look at: kubectl get application -n argocd"
kubectl apply -f k8s/argocd-app-logging.yaml -f k8s/argocd-app-shop.yaml

step "6/6 Wait until everything is healthy (up to 20 minutes)"
for _ in $(seq 80); do
  state="$(kubectl get applications -n argocd -o jsonpath='{range .items[*]}{.metadata.name}={.status.sync.status}/{.status.health.status} {end}')"
  echo "  $(date +%T)  $state"
  [ "$(grep -o 'Synced/Healthy' <<<"$state" | wc -l)" -ge 3 ] && break
  sleep 15
done
[ "$(grep -o 'Synced/Healthy' <<<"$state" | wc -l)" -ge 3 ] || die "not everything is healthy yet; look at: kubectl get pods -A"

host="$(kubectl get svc traefik -n traefik -o jsonpath='{.status.loadBalancer.ingress[0].hostname}')"
cat <<TXT

Ready. The address of a new load balancer can take a few minutes to answer.
  Shop:     http://${host:-<pending: kubectl get svc traefik -n traefik>}

For kubectl, in this terminal:  export KUBECONFIG="$KUBECONFIG"
  Argo CD:  kubectl port-forward -n argocd svc/argocd-server 8080:80       then http://localhost:8080
  Grafana:  kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80   then http://localhost:3000

THIS IS BILLED BY THE HOUR. When you are done:  bash k8s/aws/down.sh
TXT
