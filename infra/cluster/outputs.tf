output "kubeconfig_path" {
  description = "Credentials file for this cluster."
  value       = kind_cluster.this.kubeconfig_path
}

output "kube_context" {
  description = "Context name inside the kubeconfig."
  value       = "kind-${kind_cluster.this.name}"
}

output "ingress_node_port" {
  description = "Node port the ingress controller must listen on."
  value       = var.ingress_node_port
}

output "http_port" {
  description = "Port on this machine that reaches the ingress controller."
  value       = var.http_port
}
