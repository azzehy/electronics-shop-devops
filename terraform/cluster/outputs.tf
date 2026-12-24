output "vpc_id" {
  description = "Id of the network."
  value       = aws_vpc.main.id
}

output "public_subnets" {
  description = "Address range of the subnet in each zone."
  value       = { for zone, subnet in aws_subnet.public : zone => subnet.cidr_block }
}

output "connect_kubectl" {
  description = "Command that connects kubectl to the cluster."
  value       = "aws eks update-kubeconfig --name ${aws_eks_cluster.main.name} --region ${var.region} --alias aws-shop"
}

output "admin_cidrs" {
  description = "Addresses allowed to connect. Read by k8s/aws/up.sh for the load balancer."
  value       = var.admin_cidrs
  sensitive   = true # hidden in the logs: it is a home address on the internet
}
