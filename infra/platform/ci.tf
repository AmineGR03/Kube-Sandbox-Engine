locals {
  ci_chart = "${path.module}/charts/ci"
}

# Image registry, and the only account allowed to create sandboxes.
resource "helm_release" "ci" {
  name             = "ci"
  chart            = local.ci_chart
  namespace        = "registry"
  create_namespace = true
  # The scan cache volume is only created when a first build uses it, so waiting never ends.
  wait = false

  # Terraform does not look inside a local chart, so a changed file has to change a value.
  set = [{
    name  = "chartHash"
    value = sha1(join("", [for f in sort(fileset(local.ci_chart, "**")) : filesha1("${local.ci_chart}/${f}")]))
  }]
}

resource "helm_release" "jenkins" {
  name             = "jenkins"
  repository       = "https://charts.jenkins.io"
  chart            = "jenkins"
  version          = var.jenkins_chart_version
  namespace        = "jenkins"
  create_namespace = true
  timeout          = 900

  # Jenkins creates its build pods in the namespace that this release makes.
  depends_on = [helm_release.ci, helm_release.traefik]

  values = [
    file("${path.module}/jenkins-config/values.yaml"),
    yamlencode({
      controller = {
        ingress    = { hostName = var.jenkins_host }
        jenkinsUrl = "http://${var.jenkins_host}${local.port_suffix}"
        JCasC = {
          configScripts = {
            pipelines = templatefile("${path.module}/jenkins-config/pipelines.yaml.tftpl", {
              owner          = split("/", var.github_repository)[0]
              repository     = split("/", var.github_repository)[1]
              has_token      = var.github_token_enabled
              scan_interval  = var.github_token_enabled ? "2m" : "15m"
              cleanup_script = filebase64("${path.module}/jenkins-config/cleanup.groovy")
            })
          }
        }
      }
    }),
  ]
}
