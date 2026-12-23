# Terraform: the shop on AWS

| Folder | Creates | Lifetime |
|---|---|---|
| `foundations/` | Budget alerts, S3 bucket for the Terraform state | Permanent |
| `cluster/` | Network, EKS cluster, 2 servers (about $0.36 an hour in total) | Created for a demo, then destroyed |

Sign in first (temporary credentials, no access keys):

```powershell
aws login --profile shop
$env:AWS_PROFILE = "shop"
```

## 1. Foundations (once)

Copy `terraform.tfvars.example` to `terraform.tfvars`, set your email address, then:

```powershell
terraform -chdir=terraform/foundations init
terraform -chdir=terraform/foundations apply
```

## 2. Cluster

Copy `terraform.tfvars.example` to `terraform.tfvars` and set your own internet address: it is the only one
allowed to reach the Kubernetes API. If your address changes, update the file and apply again.

```powershell
$bucket = terraform -chdir=terraform/foundations output -raw state_bucket
terraform -chdir=terraform/cluster init "-backend-config=bucket=$bucket"
terraform -chdir=terraform/cluster apply
```

Then connect `kubectl` with the command that Terraform prints (`connect_kubectl`).

**Destroy it after use**: it is billed by the hour, used or not.

```powershell
terraform -chdir=terraform/cluster destroy
```
