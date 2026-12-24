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

## 3. The shop

One script installs Traefik (with a load balancer), Argo CD, monitoring, logs and the shop. It uses the same charts
and the same Argo CD Applications as the laptop, and reads the secrets from `.env`. In Git Bash:

```bash
bash k8s/aws/up.sh
```

Everything is reachable from your own address only: the site is plain HTTP, so it must not be open to the internet.

## 4. Remove everything

It is billed by the hour, used or not. In Git Bash:

```bash
bash k8s/aws/down.sh            # asks for a confirmation before terraform destroy
bash k8s/aws/check-billing.sh   # lists what is still billed: must be empty
```

Don't run `terraform destroy` alone while the shop is installed. The load balancer and the database disks were created
by Kubernetes, so Terraform doesn't know them: the first would block the destroy, the others would stay and be billed.
