# Terraform: the shop on AWS

| Folder | Creates | Lifetime |
|---|---|---|
| `foundations/` | Budget alerts, S3 bucket for the Terraform state | Permanent |
| `cluster/` | Network (then the EKS cluster) | Created for a demo, then destroyed |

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

```powershell
$bucket = terraform -chdir=terraform/foundations output -raw state_bucket
terraform -chdir=terraform/cluster init "-backend-config=bucket=$bucket"
terraform -chdir=terraform/cluster apply
```

**Destroy it after use**, it is billed by the hour once the cluster exists:

```powershell
terraform -chdir=terraform/cluster destroy
```
