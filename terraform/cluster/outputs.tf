output "vpc_id" {
  description = "Id of the network."
  value       = aws_vpc.main.id
}

output "public_subnets" {
  description = "Address range of the subnet in each zone."
  value       = { for zone, subnet in aws_subnet.public : zone => subnet.cidr_block }
}
