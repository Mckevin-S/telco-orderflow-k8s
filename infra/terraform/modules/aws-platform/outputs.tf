output "vpc_id" {
  value = aws_vpc.this.id
}

output "private_subnet_ids" {
  value = aws_subnet.private[*].id
}

output "kpi_exports_bucket" {
  value = aws_s3_bucket.kpi_exports.bucket
}

output "dbt_task_definition_arn" {
  value = aws_ecs_task_definition.dbt.arn
}
