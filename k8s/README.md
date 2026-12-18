# Running the shop on Kubernetes (kind)

The whole application is one Helm chart: [`helm/electronics-shop`](../helm/electronics-shop).
This folder holds what the cluster needs **before** the chart.

| File | Role |
|---|---|
| `kind-config.yaml` | Local cluster as code: 1 node, ports 8000/8443 on the host |
| `namespace.yaml` | The `electronics-shop` namespace |
| `create-secrets.sh` | Creates the Secret `shop-secrets` from the git-ignored `.env` |
| `traefik-values.yaml` | Settings of the Ingress controller (Traefik's Helm chart) |

## From zero (Git Bash, project root)

Requirements: Docker, kind, kubectl, Helm. About 5 GB of RAM for the cluster.

```bash
kind create cluster --config k8s/kind-config.yaml
kubectl apply -f k8s/namespace.yaml
bash k8s/create-secrets.sh

helm repo add traefik https://traefik.github.io/charts
helm upgrade --install traefik traefik/traefik --version 43.3.1 \
  --namespace traefik --create-namespace -f k8s/traefik-values.yaml

helm upgrade --install shop helm/electronics-shop -n electronics-shop
kubectl get pods -n electronics-shop -w      # 1-3 minutes for the Spring services
```

Then open **http://localhost:8000**.

## Day to day

```bash
docker start electronics-shop-control-plane                       # after a PC / Docker restart
helm upgrade shop helm/electronics-shop -n electronics-shop \
  --set-string services.auth.tag=<new-sha>                        # deploy a new image
helm history shop -n electronics-shop                             # releases
helm rollback shop <revision> -n electronics-shop                 # go back
kind delete cluster --name electronics-shop                       # remove everything
```
