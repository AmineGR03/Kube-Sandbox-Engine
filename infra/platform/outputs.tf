locals {
  port_suffix = local.cluster.http_port == 80 ? "" : ":${local.cluster.http_port}"
}

output "sandbox_url_pattern" {
  description = "Address each sandbox will get."
  value       = "http://<name>.${var.base_domain}${local.port_suffix}"
}

output "jenkins_url" {
  description = "Jenkins address. User: admin."
  value       = "http://${var.jenkins_host}${local.port_suffix}"
}

output "jenkins_password_command" {
  description = "Prints the generated Jenkins admin password."
  value       = "kubectl -n jenkins get secret jenkins -o go-template='{{index .data `jenkins-admin-password` | base64decode}}'"
}
