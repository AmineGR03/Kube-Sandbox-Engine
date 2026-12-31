terraform {
  required_version = ">= 1.9"

  required_providers {
    helm = {
      source  = "hashicorp/helm"
      version = "~> 3.3"
    }
  }
}

# The cluster lives in its own state. Creating a cluster and configuring a provider from it
# in one state breaks as soon as the cluster has to be replaced.
data "terraform_remote_state" "cluster" {
  backend = "local"

  config = {
    path = "${path.module}/../cluster/terraform.tfstate"
  }
}

locals {
  cluster = data.terraform_remote_state.cluster.outputs
}

provider "helm" {
  kubernetes = {
    config_path    = local.cluster.kubeconfig_path
    config_context = local.cluster.kube_context
  }
}
