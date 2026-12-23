# Who may do what. Each role has two parts: WHO can use it (assume role policy) and
# WHAT it allows (the attached AWS policies).

locals {
  # role name => who uses it, and the AWS-managed policies it gets
  roles = {
    cluster = {
      service  = "eks.amazonaws.com" # the Kubernetes control plane, run by AWS
      actions  = ["sts:AssumeRole"]
      policies = ["AmazonEKSClusterPolicy"]
    }
    nodes = {
      service = "ec2.amazonaws.com" # our servers
      actions = ["sts:AssumeRole"]
      policies = [
        "AmazonEKSWorkerNodePolicy",          # join the cluster
        "AmazonEKS_CNI_Policy",               # give addresses to the pods
        "AmazonEC2ContainerRegistryPullOnly", # download the images of the EKS add-ons
      ]
    }
    ebs-csi = {
      service  = "pods.eks.amazonaws.com" # only the pod that manages the disks
      actions  = ["sts:AssumeRole", "sts:TagSession"]
      policies = ["AmazonEBSCSIDriverPolicyV2"]
    }
  }

  # One entry per (role, policy) pair, because each attachment is its own resource.
  role_policies = merge([
    for role, config in local.roles : {
      for policy in config.policies : "${role}/${policy}" => { role = role, policy = policy }
    }
  ]...)
}

resource "aws_iam_role" "eks" {
  for_each = local.roles

  name = "${var.project}-${each.key}"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = each.value.actions
      Principal = { Service = each.value.service }
    }]
  })
}

resource "aws_iam_role_policy_attachment" "eks" {
  for_each = local.role_policies

  role       = aws_iam_role.eks[each.value.role].name
  policy_arn = "arn:aws:iam::aws:policy/${each.value.policy}"
}
