# Running the shop on Kubernetes (kind)

The whole application is one Helm chart: [`helm/electronics-shop`](../helm/electronics-shop).
This folder holds what the cluster needs **before** the chart.

| File | Role |
|---|---|
| `kind-config.yaml` | Local cluster as code: 1 node, ports 8000/8443 on the host |
| `namespace.yaml` | The `electronics-shop` namespace |
| `create-secrets.sh` | Creates the Secret `shop-secrets` from the git-ignored `.env` |
| `traefik-values.yaml` | Settings of the Ingress controller (Traefik's Helm chart) |
| `argocd-values.yaml` | Settings of Argo CD (its Helm chart), UI at `argocd.localhost:8000` |
| `argocd-app-shop.yaml` | The Argo CD Application: "keep `helm/electronics-shop` from `main` deployed" |
| `monitoring-values.yaml` | Settings of kube-prometheus-stack (Prometheus, Grafana, exporters), trimmed for kind |
| `argocd-app-monitoring.yaml` | The Argo CD Application for the monitoring stack (pinned chart + our values from Git) |
| `loki-values.yaml`, `alloy-values.yaml` | Settings of Loki (stores the logs, 3 days) and Alloy (collects them), trimmed for kind |
| `argocd-app-logging.yaml` | The Argo CD Application for both |
| `aws/` | The same cluster content on AWS (EKS): `up.sh`, `down.sh`, `check-billing.sh`. See [`terraform/`](../terraform/README.md) |

The shop is deployed by **Argo CD (GitOps)**: it watches `main` and applies the chart itself.
You do not run `helm upgrade` for the shop any more: you merge a pull request.

## From zero (Git Bash, project root)

Requirements: Docker, kind, kubectl, Helm. About 6-7 GB of RAM for the cluster (shop + Argo CD + monitoring).

```bash
kind create cluster --config k8s/kind-config.yaml
kubectl apply -f k8s/namespace.yaml
bash k8s/create-secrets.sh

helm repo add traefik https://traefik.github.io/charts
helm upgrade --install traefik traefik/traefik --version 43.3.1 \
  --namespace traefik --create-namespace -f k8s/traefik-values.yaml

helm repo add argo https://argoproj.github.io/argo-helm
helm upgrade --install argocd argo/argo-cd --version 10.20.12 \
  --namespace argocd --create-namespace -f k8s/argocd-values.yaml

# Monitoring (Prometheus + Grafana) goes BEFORE the shop: it installs the PodMonitor CRD, and Argo CD
# refuses to sync the shop chart while that object type is unknown. A random Grafana password, then the Argo CD Application
kubectl create namespace monitoring
kubectl create secret generic grafana-admin -n monitoring \
  --from-literal=admin-user=admin --from-literal=admin-password="$(openssl rand -base64 18)"
bash k8s/create-alerting-secret.sh           # DISCORD_WEBHOOK_URL from .env; Alertmanager can't start without it
kubectl apply -f k8s/argocd-app-monitoring.yaml
kubectl get crd podmonitors.monitoring.coreos.com   # repeat until it exists (about a minute)
kubectl apply -f k8s/argocd-app-logging.yaml       # Loki + Alloy: the logs

kubectl apply -f k8s/argocd-app-shop.yaml   # Argo CD deploys the chart from main
kubectl get pods -n electronics-shop -w      # 1-3 minutes for the Spring services
```

Then open **http://localhost:8000** (the shop) and **http://argocd.localhost:8000** (Argo CD,
user `admin`, password below).

```bash
kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath='{.data.password}' | base64 -d; echo
```

## Monitoring

| What | Where |
|---|---|
| Grafana | **http://grafana.localhost:8000**, user `admin`, password: `kubectl -n monitoring get secret grafana-admin -o jsonpath='{.data.admin-password}' \| base64 -d; echo` |
| Prometheus | `kubectl port-forward -n monitoring svc/monitoring-prometheus 9090` then http://localhost:9090 (*Status → Targets* shows what is scraped) |

How the shop is scraped:
- Every Spring service serves `/actuator/prometheus` (Micrometer) on a separate **management port, 9000**.
  No Service or Ingress points at it, so only the pod network (Prometheus, the kubelet's probes) can reach it.
- The chart's **PodMonitor** (`helm/electronics-shop/templates/podmonitor.yaml`) tells the Prometheus
  Operator "scrape port `management` of every shop pod". New pods are found automatically.
- The **Electronics Shop** dashboard is a file in the chart (`helm/electronics-shop/dashboards/shop.json`). To change it:
  edit it in Grafana, export the JSON, replace the file, open a PR. Edits made only in the UI are lost.
- **Logs:** Alloy reads every shop pod's log files, keeps each Java stack trace as one entry, masks login tokens and
  sends the lines to Loki. The dashboard shows errors and warnings; for everything, use *Explore → Loki*:
  `{app="gateway"}`, `{app=~".+", level="ERROR"}`, `{app="commande"} |= "timeout"`.
- **Alerts:** the rules are in `helm/electronics-shop/alerts/shop.rules.yaml`; Alertmanager sends the shop's
  warnings and criticals to Discord, and everything else stays in Grafana (*Alerting*). Test the rules without a cluster:
  ```bash
  MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W)/helm/electronics-shop/alerts:/alerts:ro" --entrypoint /bin/promtool \
    quay.io/prometheus/prometheus:v3.17.0-distroless test rules /alerts/tests/shop.test.yaml
  ```
- On the gateway, Spring Security also covers the management port: `/actuator/prometheus` is open
  there only, and stays admin-only on the public port 8888.

## Day to day

```bash
docker start electronics-shop-control-plane      # after a PC / Docker restart
kubectl get application shop -n argocd           # Synced/OutOfSync, Healthy/Degraded
kind delete cluster --name electronics-shop      # remove everything
```

- **Deploy a new image:** change its `tag` in `helm/electronics-shop/values.yaml`, open a PR, merge.
  Argo CD sees the new commit within 60 s and rolls it out, one service at a time (`syncWave` in `values.yaml`).
  Users don't notice: the old pod keeps answering for 10 s after the new one is ready, and the gateway retries
  requests that could not connect.
- **Roll back:** revert the commit (PR again). Git history *is* the deployment history.
- **Manual `kubectl` changes are undone** within seconds (self-heal). To experiment by hand,
  first switch auto-sync off in the Argo CD UI.
- **Preview a change before merging:** `helm template shop helm/electronics-shop | kubectl diff --server-side -f -`
