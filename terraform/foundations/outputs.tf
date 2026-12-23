output "state_bucket" {
  description = "Bucket name to use in the backend of the other folders."
  value       = aws_s3_bucket.state.id
}
