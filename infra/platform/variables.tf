variable "traefik_chart_version" {
  description = "Version of the Traefik Helm chart."
  type        = string
  default     = "43.4.0"
}

variable "base_domain" {
  description = "Sandboxes are served under this domain. Browsers send *.localhost to this machine without any DNS setup."
  type        = string
  default     = "sandbox.localhost"
}
