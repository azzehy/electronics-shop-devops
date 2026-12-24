#!/usr/bin/env bash
# Lists what still costs money by the hour in this region. Changes nothing.
#   Usage (Git Bash):  bash k8s/aws/check-billing.sh
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

found=0
show() { # show <label> <aws command...>: one id per line, "None" or nothing means there is none
  local label="$1" raw ids; shift
  # A failed call must stop the script: an empty answer would read as "nothing left".
  raw="$("$@" --output text)" || die "AWS didn't answer for: $label. Nothing can be concluded"
  ids="$(tr '\t' '\n' <<<"$raw" | tr -d '\r' | grep -v '^None$' | grep . || true)"
  if [ -n "$ids" ]; then found=1; echo "  STILL THERE  $label:"; sed 's/^/                 /' <<<"$ids"
  else echo "  none         $label"; fi
}

step "Billed resources in $AWS_REGION"
show "EKS clusters"        aws eks list-clusters --query 'clusters[]'
show "servers (EC2)"       aws ec2 describe-instances --filters Name=instance-state-name,Values=pending,running,stopping,stopped --query 'Reservations[].Instances[].InstanceId'
show "disks (EBS)"         aws ec2 describe-volumes --query 'Volumes[].VolumeId'
show "load balancers"      aws elbv2 describe-load-balancers --query 'LoadBalancers[].LoadBalancerName'
show "classic balancers"   aws elb describe-load-balancers --query 'LoadBalancerDescriptions[].LoadBalancerName'
show "NAT gateways"        aws ec2 describe-nat-gateways --filter Name=state,Values=pending,available --query 'NatGateways[].NatGatewayId'
show "reserved addresses"  aws ec2 describe-addresses --query 'Addresses[].PublicIp'

if [ "$found" = 0 ]; then echo; echo "Nothing is billed by the hour."
else echo; echo "The list above is still being billed."; exit 1; fi
