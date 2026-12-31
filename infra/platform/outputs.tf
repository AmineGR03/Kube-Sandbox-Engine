output "sandbox_url_pattern" {
  description = "Address each sandbox will get."
  value       = "http://<name>.${var.base_domain}${local.cluster.http_port == 80 ? "" : ":${local.cluster.http_port}"}"
}
