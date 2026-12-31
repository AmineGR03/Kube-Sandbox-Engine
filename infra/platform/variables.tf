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

variable "jenkins_chart_version" {
  description = "Version of the Jenkins Helm chart."
  type        = string
  default     = "5.19.0"
}

variable "jenkins_host" {
  description = "Hostname of the Jenkins interface."
  type        = string
  default     = "jenkins.localhost"
}

variable "github_repository" {
  description = "Repository whose pull requests get a sandbox, as owner/name."
  type        = string
  default     = "AmineGR03/Kube-Sandbox-Engine"

  validation {
    condition     = can(regex("^[^/]+/[^/]+$", var.github_repository))
    error_message = "github_repository must look like owner/name."
  }
}

variable "github_token_enabled" {
  description = "Set to true once the github-token secret exists. Jenkins then scans every 2 minutes and comments on pull requests."
  type        = bool
  default     = false
}
