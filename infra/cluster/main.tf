locals {
  # Tells the nodes how to pull from the registry that runs inside the cluster.
  registry_hosts = abspath("${path.module}/registry-hosts")
}

resource "kind_cluster" "this" {
  name           = var.cluster_name
  node_image     = var.node_image
  wait_for_ready = true

  # A dedicated file, so this project never edits your personal ~/.kube/config.
  kubeconfig_path = abspath("${path.module}/../../.kube/config")

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"

      # localhost:80 -> node port -> Traefik. Bound to 127.0.0.1: not visible on the network.
      extra_port_mappings {
        container_port = var.ingress_node_port
        host_port      = var.http_port
        listen_address = "127.0.0.1"
        protocol       = "TCP"
      }

      extra_mounts {
        host_path      = local.registry_hosts
        container_path = "/etc/containerd/certs.d"
        read_only      = true
      }
    }

    dynamic "node" {
      for_each = range(var.worker_count)
      content {
        role = "worker"

        extra_mounts {
          host_path      = local.registry_hosts
          container_path = "/etc/containerd/certs.d"
          read_only      = true
        }
      }
    }
  }
}
