#!/usr/bin/env bash
# Removes everything from AWS, in the right order.
#   Usage (Git Bash):  bash k8s/aws/down.sh
#
# Why not just "terraform destroy"? Terraform only knows what IT created. The load balancer and the
# database disks were created by Kubernetes: destroy the cluster first and nobody is left to remove
# them. The load balancer then blocks the deletion of the network, and the disks stay, and are paid for.
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

if cluster_exists; then
  step "1/4 Connect to the cluster"
  connect

  step "2/4 Stop Argo CD from recreating things, then remove the load balancer"
  if kubectl get crd applications.argoproj.io >/dev/null 2>&1; then
    kubectl delete applications --all -n argocd --timeout=60s
  fi
  # Kubernetes only forgets such a Service once AWS has really deleted its load balancer.
  balancers="$(kubectl get svc -A -o jsonpath='{range .items[?(@.spec.type=="LoadBalancer")]}{.metadata.namespace} {.metadata.name}{"\n"}{end}')"
  while read -r ns name; do
    [ -z "$ns" ] || kubectl delete svc "$name" -n "$ns" --timeout=300s </dev/null
  done <<<"$balancers"

  step "3/4 Remove the databases and their disks (their data is lost)"
  # Prometheus and Alertmanager wait for their operator before they disappear (a "finalizer"). Deleting the
  # namespace can kill the operator first, and then they wait forever: release them ourselves.
  kinds=prometheuses.monitoring.coreos.com,alertmanagers.monitoring.coreos.com
  for object in $(kubectl get "$kinds" -n monitoring -o name 2>/dev/null || true); do
    kubectl delete "$object" -n monitoring --wait=false
    kubectl patch "$object" -n monitoring --type=merge -p '{"metadata":{"finalizers":null}}' || true
  done
  kubectl delete namespace electronics-shop monitoring --ignore-not-found --timeout=300s
  for _ in $(seq 60); do
    disks="$(kubectl get pv -o name)" || die "the cluster stopped answering. Nothing was destroyed: run this script again"
    [ -z "$disks" ] && break
    sleep 5
  done
  [ -z "$disks" ] || die "some disks are still there (kubectl get pv). Nothing was destroyed: run this script again"
else
  echo "No cluster called $CLUSTER: going straight to Terraform."
fi

step "4/4 Terraform destroys the cluster, the servers and the network (it asks you to confirm)"
terraform -chdir="$TF_DIR" destroy

bash k8s/aws/check-billing.sh
