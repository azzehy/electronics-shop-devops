# shellcheck shell=bash
# Shared by up.sh, down.sh and check-billing.sh (not run on its own).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."        # project root, wherever the script is called from

export AWS_PROFILE="${AWS_PROFILE:-shop}" AWS_REGION="${AWS_REGION:-eu-north-1}" AWS_PAGER=""
CLUSTER="electronics-shop"
TF_DIR="terraform/cluster"

# A separate kubeconfig: these scripts can only ever talk to the AWS cluster. down.sh deletes
# namespaces, and doing that on the laptop's cluster by mistake would erase the local databases.
export KUBECONFIG="$HOME/.kube/aws-shop"

step() { printf '\n\033[1m== %s\033[0m\n' "$*"; }
die()  { echo "ERROR: $*" >&2; exit 1; }

for tool in aws terraform kubectl helm; do
  command -v "$tool" >/dev/null || die "$tool not found (open a new terminal after installing it)"
done
aws sts get-caller-identity >/dev/null 2>&1 || die "not signed in to AWS. Run: aws login --profile $AWS_PROFILE"

cluster_exists() {
  local list
  list="$(aws eks list-clusters --query 'clusters[]' --output text)" || die "AWS didn't answer"
  tr '\t' '\n' <<<"$list" | tr -d '\r' | grep -qx "$CLUSTER"
}

connect() {
  mkdir -p "$(dirname "$KUBECONFIG")"
  aws eks update-kubeconfig --name "$CLUSTER" --alias aws-shop >/dev/null
  kubectl get nodes --request-timeout=15s >/dev/null 2>&1 \
    || die "the cluster exists but doesn't answer. Did your internet address change? Update admin_cidrs in $TF_DIR/terraform.tfvars, then apply again"
}
