variable "cluster_name" {
  description = "Name of the kind cluster."
  type        = string
  default     = "kube-sandbox"
}

variable "node_image" {
  description = "Kubernetes node image. Pinned by digest so every rebuild gives the same cluster."
  type        = string
  default     = "kindest/node:v1.37.0@sha256:a1ed56cfb0e7b93589bdf97c8cd566405a265939e3620fc4f5de89adff580ae5"
}

variable "worker_count" {
  description = "Number of worker nodes that run the sandboxes."
  type        = number
  default     = 2

  validation {
    condition     = var.worker_count >= 1 && var.worker_count <= 5
    error_message = "worker_count must be between 1 and 5."
  }
}

variable "http_port" {
  description = "Port on this machine that reaches the ingress controller."
  type        = number
  default     = 80
}

variable "ingress_node_port" {
  description = "Port opened on the nodes for the ingress controller."
  type        = number
  default     = 30080

  validation {
    condition     = var.ingress_node_port >= 30000 && var.ingress_node_port <= 32767
    error_message = "ingress_node_port must be in the Kubernetes NodePort range, 30000 to 32767."
  }
}
