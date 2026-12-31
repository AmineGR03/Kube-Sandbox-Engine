# Ingress controller: one entry point that routes each hostname to its sandbox.
resource "helm_release" "traefik" {
  name             = "traefik"
  repository       = "https://traefik.github.io/charts"
  chart            = "traefik"
  version          = var.traefik_chart_version
  namespace        = "traefik"
  create_namespace = true
  atomic           = true
  timeout          = 300

  values = [yamlencode({
    service = {
      spec = { type = "NodePort" }
    }
    ports = {
      web       = { nodePort = local.cluster.ingress_node_port }
      websecure = { expose = { default = false } }
    }
    global = {
      checkNewVersion = false
    }
    resources = {
      requests = { cpu = "50m", memory = "64Mi" }
      limits   = { memory = "256Mi" }
    }
  })]
}
