# KubeSandbox Engine

**Every pull request gets its own live copy of the app on Kubernetes, with a private database and
its own URL. When the pull request closes, the copy is deleted.**

## Why

Teams often test their changes on one shared staging server. Giving everyone a permanent server
would avoid the conflicts, but most would sit idle. KubeSandbox creates an environment for each
change, only for as long as it is needed.

![Without KubeSandbox, three changes are mixed on one staging server. With it, each change has its own sandbox.](docs/images/why.svg)

## How it works

![Workflow: open a pull request, test, build, scan, deploy, verify, review, merge or close, clean up. A new commit goes back to the tests.](docs/images/workflow.svg)

New commits update the same sandbox and keep its data. Updating one takes about 2 minutes on the
development machine.

## Built for untrusted code

A sandbox runs code that nobody has reviewed yet, so each one is locked down.

![A visitor reaches the app through Traefik, and the app reaches only its own database. Other sandboxes, the Kubernetes API and the internet are blocked.](docs/images/isolation.svg)

The account that creates sandboxes is restricted too: it cannot change anything else in the cluster.

## Technology

| Area | Tools |
|---|---|
| Orchestration | Kubernetes (kind), Helm, Traefik |
| Infrastructure as code | Terraform |
| Pipeline | Jenkins, BuildKit, Trivy |
| Demo app | Java 21, Spring Boot, PostgreSQL |

## Status

- [x] Demo app: a clinic booking site
- [x] Cluster, ingress, image registry and Jenkins, all created by Terraform
- [x] Isolated sandbox packaged as a Helm chart
- [x] Pipeline that tests, builds, scans and deploys
- [ ] First run on a real pull request (tested so far with a simulated one)
- [ ] Kubernetes operator in Java: repairs sandboxes, puts idle ones to sleep, enforces a time limit
- [ ] Monitoring and dashboard

## Quick start

You need [Docker](https://docs.docker.com/get-docker/), [Terraform](https://developer.hashicorp.com/terraform/install)
and [kubectl](https://kubernetes.io/docs/tasks/tools/). The scripts are written for PowerShell, and
port 80 must be free.

```powershell
.\scripts\up.ps1      # create the cluster and install everything
.\scripts\down.ps1    # delete it all
```

Then follow one of the guides:

- [**Use the pipeline**](docs/pipeline.md): sign in to Jenkins and connect it to GitHub.
- [**Deploy a sandbox by hand**](docs/manual-sandbox.md): see what the pipeline does, step by step.
- [**Run the demo app alone**](docs/demo-app.md): no Kubernetes needed.

The reasons behind the main choices, and the known limits, are in
[**Design decisions**](docs/design.md).

## Project layout

```
demo-app/         The application that sandboxes run
charts/sandbox/   Helm chart for one sandbox
Jenkinsfile, ci/  The pipeline
infra/cluster/    Terraform: the Kubernetes cluster
infra/platform/   Terraform: Traefik, image registry, Jenkins
docs/             Guides and design decisions
```
