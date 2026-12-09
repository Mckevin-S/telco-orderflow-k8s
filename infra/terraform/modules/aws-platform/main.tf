locals {
  name = "orderflow-${var.environment}"
  tags = {
    project     = "orderflow"
    environment = var.environment
    cost_center = var.cost_center
    managed_by  = "terraform"
  }
}

# ---------- Réseau : sous-réseaux privés uniquement pour les jobs, sortie par NAT ----------
resource "aws_vpc" "this" {
  cidr_block           = var.vpc_cidr
  enable_dns_hostnames = true
  tags                 = merge(local.tags, { Name = local.name })
}

resource "aws_subnet" "private" {
  count             = length(var.availability_zones)
  vpc_id            = aws_vpc.this.id
  availability_zone = var.availability_zones[count.index]
  cidr_block        = cidrsubnet(var.vpc_cidr, 4, count.index)
  tags              = merge(local.tags, { Name = "${local.name}-private-${count.index}", tier = "private" })
}

resource "aws_subnet" "public" {
  count             = length(var.availability_zones)
  vpc_id            = aws_vpc.this.id
  availability_zone = var.availability_zones[count.index]
  cidr_block        = cidrsubnet(var.vpc_cidr, 4, count.index + 8)
  tags              = merge(local.tags, { Name = "${local.name}-public-${count.index}", tier = "public" })
}

resource "aws_internet_gateway" "this" {
  vpc_id = aws_vpc.this.id
  tags   = local.tags
}

resource "aws_eip" "nat" {
  domain = "vpc"
  tags   = local.tags
}

resource "aws_nat_gateway" "this" {
  allocation_id = aws_eip.nat.id
  subnet_id     = aws_subnet.public[0].id
  tags          = local.tags
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.this.id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.this.id
  }
  tags = local.tags
}

resource "aws_route_table" "private" {
  vpc_id = aws_vpc.this.id
  route {
    cidr_block     = "0.0.0.0/0"
    nat_gateway_id = aws_nat_gateway.this.id
  }
  tags = local.tags
}

resource "aws_route_table_association" "public" {
  count          = length(aws_subnet.public)
  subnet_id      = aws_subnet.public[count.index].id
  route_table_id = aws_route_table.public.id
}

resource "aws_route_table_association" "private" {
  count          = length(aws_subnet.private)
  subnet_id      = aws_subnet.private[count.index].id
  route_table_id = aws_route_table.private.id
}

resource "aws_security_group" "jobs" {
  name        = "${local.name}-jobs"
  description = "Jobs batch (dbt) : aucune entrée, sortie HTTPS uniquement"
  vpc_id      = aws_vpc.this.id

  egress {
    description = "HTTPS sortant (Snowflake, registres)"
    from_port   = 443
    to_port     = 443
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = local.tags
}

# ---------- Stockage des exports KPI : chiffré, versionné, privé ----------
resource "aws_s3_bucket" "kpi_exports" {
  bucket = "${local.name}-kpi-exports"
  tags   = local.tags
}

resource "aws_s3_bucket_public_access_block" "kpi_exports" {
  bucket                  = aws_s3_bucket.kpi_exports.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "kpi_exports" {
  bucket = aws_s3_bucket.kpi_exports.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "kpi_exports" {
  bucket = aws_s3_bucket.kpi_exports.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "aws:kms"
    }
  }
}

resource "aws_s3_bucket_lifecycle_configuration" "kpi_exports" {
  bucket = aws_s3_bucket.kpi_exports.id
  rule {
    id     = "archivage-finops"
    status = "Enabled"
    filter {}
    transition {
      days          = 30
      storage_class = "STANDARD_IA"
    }
    expiration {
      days = 365
    }
  }
}

# ---------- Secret Snowflake (valeur saisie hors Terraform) ----------
resource "aws_secretsmanager_secret" "snowflake" {
  name                    = "${local.name}/snowflake"
  description             = "Identifiants du compte de service dbt ; valeur renseignée manuellement ou par Vault"
  recovery_window_in_days = 7
  tags                    = local.tags
}

# ---------- Job dbt sur ECS Fargate, rôle IAM au moindre privilège ----------
resource "aws_cloudwatch_log_group" "dbt" {
  name              = "/orderflow/${var.environment}/dbt"
  retention_in_days = 30
  tags              = local.tags
}

resource "aws_ecs_cluster" "this" {
  name = local.name
  setting {
    name  = "containerInsights"
    value = "enabled"
  }
  tags = local.tags
}

data "aws_iam_policy_document" "ecs_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "dbt_task" {
  name               = "${local.name}-dbt-task"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume.json
  tags               = local.tags
}

data "aws_iam_policy_document" "dbt_task" {
  statement {
    sid       = "EcrireLesExportsKpi"
    actions   = ["s3:PutObject", "s3:GetObject", "s3:ListBucket"]
    resources = [aws_s3_bucket.kpi_exports.arn, "${aws_s3_bucket.kpi_exports.arn}/*"]
  }
  statement {
    sid       = "LireLeSecretSnowflake"
    actions   = ["secretsmanager:GetSecretValue"]
    resources = [aws_secretsmanager_secret.snowflake.arn]
  }
}

resource "aws_iam_role_policy" "dbt_task" {
  name   = "dbt-least-privilege"
  role   = aws_iam_role.dbt_task.id
  policy = data.aws_iam_policy_document.dbt_task.json
}

resource "aws_iam_role" "execution" {
  name               = "${local.name}-ecs-execution"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume.json
  tags               = local.tags
}

resource "aws_iam_role_policy_attachment" "execution" {
  role       = aws_iam_role.execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_ecs_task_definition" "dbt" {
  family                   = "${local.name}-dbt"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 512
  memory                   = 1024
  task_role_arn            = aws_iam_role.dbt_task.arn
  execution_role_arn       = aws_iam_role.execution.arn
  container_definitions = jsonencode([{
    name      = "dbt"
    image     = var.dbt_image
    essential = true
    command   = ["dbt", "build", "--target", "snowflake"]
    secrets   = [{ name = "SNOWFLAKE_CREDENTIALS", valueFrom = aws_secretsmanager_secret.snowflake.arn }]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.dbt.name
        awslogs-region        = data.aws_region.current.name
        awslogs-stream-prefix = "dbt"
      }
    }
  }])
  tags = local.tags
}

data "aws_region" "current" {}
