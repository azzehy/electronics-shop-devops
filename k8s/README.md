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

The shop is deployed by **Argo CD (GitOps)**: it watches `main` and applies the chart itself.
You do not run `helm upgrade` for the shop any more: you merge a pull request.

## From zero (Git Bash, project root)

Requirements: Docker, kind, kubectl, Helm. About 5 GB of RAM for the cluster.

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

kubectl apply -f k8s/argocd-app-shop.yaml   # Argo CD deploys the chart from main
kubectl get pods -n electronics-shop -w      # 1-3 minutes for the Spring services
```

Then open **http://localhost:8000** (the shop) and **http://argocd.localhost:8000** (Argo CD,
user `admin`, password below).

```bash
kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath='{.data.password}' | base64 -d; echo
```

## Day to day

```bash
docker start electronics-shop-control-plane      # after a PC / Docker restart
kubectl get application shop -n argocd           # Synced/OutOfSync, Healthy/Degraded
kind delete cluster --name electronics-shop      # remove everything
```

- **Deploy a new image:** change its `tag` in `helm/electronics-shop/values.yaml`, open a PR, merge.
  Argo CD sees the new commit within 60 s and rolls it out.
- **Roll back:** revert the commit (PR again). Git history *is* the deployment history.
- **Manual `kubectl` changes are undone** within seconds (self-heal). To experiment by hand,
  first switch auto-sync off in the Argo CD UI.
- **Preview a change before merging:** `helm template shop helm/electronics-shop | kubectl diff --server-side -f -`
