# The network: one VPC, one public subnet per zone, and a route to the internet.
#
# The subnets are public ON PURPOSE. Private subnets are the production choice, but
# they need a NAT gateway (paid by the hour) to download images. Here the servers get
# a public address, and their firewall (security group) is what blocks incoming traffic.

data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  zones = slice(data.aws_availability_zones.available.names, 0, var.zone_count)

  # { "eu-north-1a" = "10.0.0.0/20", "eu-north-1b" = "10.0.16.0/20" }: 4,096 addresses
  # each. EKS gives every pod an address of the subnet, so small subnets run out.
  subnets = { for i, zone in local.zones : zone => cidrsubnet(var.vpc_cidr, 4, i) }
}

resource "aws_vpc" "main" {
  cidr_block           = var.vpc_cidr
  enable_dns_support   = true
  enable_dns_hostnames = true # EKS servers need it to join the cluster

  tags = { Name = var.project }
}

# The door between the VPC and the internet.
resource "aws_internet_gateway" "main" {
  vpc_id = aws_vpc.main.id

  tags = { Name = var.project }
}

resource "aws_subnet" "public" {
  for_each = local.subnets

  vpc_id                  = aws_vpc.main.id
  availability_zone       = each.key
  cidr_block              = each.value
  map_public_ip_on_launch = true

  tags = {
    Name = "${var.project}-public-${each.key}"
    # Tells Kubernetes where it may create internet-facing load balancers.
    "kubernetes.io/role/elb" = "1"
  }
}

# This route is what makes the subnets public. Traffic inside the VPC is always allowed
# by a built-in "local" route.
resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.main.id
  }

  tags = { Name = "${var.project}-public" }
}

resource "aws_route_table_association" "public" {
  for_each = aws_subnet.public

  subnet_id      = each.value.id
  route_table_id = aws_route_table.public.id
}
