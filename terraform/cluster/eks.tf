# The Kubernetes cluster. BILLED BY THE HOUR as soon as it exists: destroy it after use.

resource "aws_eks_cluster" "main" {
  name     = var.project
  version  = var.kubernetes_version
  role_arn = aws_iam_role.eks["cluster"].arn

  vpc_config {
    subnet_ids              = [for subnet in aws_subnet.public : subnet.id]
    endpoint_public_access  = true            # kubectl from the laptop...
    public_access_cidrs     = var.admin_cidrs # ...and from nowhere else
    endpoint_private_access = true            # the servers use the private network
  }

  access_config {
    authentication_mode                         = "API"
    bootstrap_cluster_creator_admin_permissions = true # whoever runs apply is admin
  }

  upgrade_policy {
    support_type = "STANDARD" # never slide into extended support ($0.60 instead of $0.10 an hour)
  }

  # The add-ons below replace the unmanaged copies EKS installs by default.
  bootstrap_self_managed_addons = false

  # Also makes destroy work: the permissions must outlive the cluster.
  depends_on = [aws_iam_role_policy_attachment.eks]
}

# The servers that run the pods. AWS creates them, joins them to the cluster and
# replaces them if they fail.
resource "aws_eks_node_group" "main" {
  cluster_name    = aws_eks_cluster.main.name
  node_group_name = "main"
  node_role_arn   = aws_iam_role.eks["nodes"].arn
  subnet_ids      = [for subnet in aws_subnet.public : subnet.id]

  ami_type       = "AL2023_x86_64_STANDARD"
  instance_types = [var.node_instance_type]
  disk_size      = var.node_disk_gb

  scaling_config {
    desired_size = var.node_count
    min_size     = var.node_count
    max_size     = var.node_count # a fixed number, so a fixed cost
  }

  # Without the network add-on the servers would never become Ready.
  depends_on = [
    aws_iam_role_policy_attachment.eks,
    aws_eks_addon.before_nodes,
  ]
}

# Add-ons = the parts of Kubernetes that AWS installs and keeps compatible.
# These run on every server, so they can be there before the first one.
resource "aws_eks_addon" "before_nodes" {
  for_each = toset([
    "vpc-cni",                # gives each pod an address of the VPC
    "kube-proxy",             # makes Services work
    "eks-pod-identity-agent", # gives a pod its own AWS permissions
  ])

  cluster_name = aws_eks_cluster.main.name
  addon_name   = each.key
}

# These are normal pods: they need a server to start on.
resource "aws_eks_addon" "coredns" {
  cluster_name = aws_eks_cluster.main.name
  addon_name   = "coredns" # names inside the cluster (mysql, kafka...)

  depends_on = [aws_eks_node_group.main]
}

# Creates a real AWS disk for each volume the databases ask for.
resource "aws_eks_addon" "ebs_csi" {
  cluster_name = aws_eks_cluster.main.name
  addon_name   = "aws-ebs-csi-driver"

  # EKS has no default storage class: without this, the databases stay Pending.
  configuration_values = jsonencode({
    defaultStorageClass = { enabled = true }
  })

  # Only this pod may manage disks, not every pod of the server.
  pod_identity_association {
    role_arn        = aws_iam_role.eks["ebs-csi"].arn
    service_account = "ebs-csi-controller-sa"
  }

  depends_on = [aws_eks_node_group.main]
}
