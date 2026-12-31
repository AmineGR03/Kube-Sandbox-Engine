# KubeSandbox Engine

KubeSandbox Engine gives every pull request its own running copy of an application on Kubernetes,
with a private database and its own URL, and removes it when it is no longer needed.

## The problem

Teams often test their changes on one shared staging server. Developers overwrite each other's
work, wait for their turn, and find bugs only after merging. A permanent server for each developer
would solve this, but most of them would sit idle.

## How it works

1. A developer opens a pull request.
2. The change is tested and built into a container image.
3. The engine creates a **sandbox**: the application, a database with sample data, and an address
   such as `http://pr-42.sandbox.localhost`.
4. Reviewers try the change in their browser. New commits update the same sandbox.
5. The sandbox sleeps when nobody uses it, and is deleted when the pull request closes or its time
   limit expires.

Sandboxes are isolated: each has its own namespace, resource limits and network rules, so one
cannot read another's data or use up the cluster.

## Status

The project is under construction. The steps above describe the finished engine.

| Part | State |
|---|---|
| Demo application | Available |
| Kubernetes cluster and ingress, built with Terraform | Available |
| Sandbox packaged as a Helm chart, deployed by hand | Available |
| Jenkins pipeline triggered by pull requests, with cleanup when they close | Available |
| Kubernetes operator in Java: self-repair, sleep, time limit | Planned |
| Monitoring and dashboard | Planned |

## Layout

```
demo-app/         Clinic booking app used to demonstrate sandboxes (Java 21, Spring Boot, PostgreSQL)
infra/cluster/    Terraform: 3-node Kubernetes cluster (kind)
infra/platform/   Terraform: what runs on the cluster (Traefik, image registry, Jenkins)
charts/sandbox/   Helm chart: one complete sandbox
Jenkinsfile       Pipeline that runs for each pull request
ci/               Build pods and scripts used by the pipeline
scripts/          Create or delete everything
```

## Getting started

You need Docker, Terraform, kubectl, Helm, kind, Java 21 and Maven. Port 80 must be free.

Create the cluster and install the platform:

```powershell
.\scripts\up.ps1
```

Run the application tests, which start a real PostgreSQL in Docker:

```powershell
mvn -f demo-app/pom.xml verify
```

Run the demo application alone, on <http://localhost:8090>:

```powershell
docker compose -f demo-app/docker-compose.yml up --build
```

Delete the cluster and everything in it:

```powershell
.\scripts\down.ps1
```

## The pipeline

```mermaid
flowchart LR
    PR[Pull request] --> Test --> Image[Build image] --> Scan --> Deploy[Deploy sandbox] --> URL[Comment with URL]
    Image -. push .-> Registry[(Registry)]
    Registry -. pull .-> Deploy
    Closed[Pull request closed] --> Cleanup[Delete sandbox]
```

| Stage | What happens |
|---|---|
| Test | Runs the application tests against a PostgreSQL container in the same pod |
| Build image | BuildKit builds the image and pushes it to the registry inside the cluster |
| Scan image | Trivy reports serious vulnerabilities, and blocks critical ones that have a fix |
| Deploy sandbox | Helm creates or updates the sandbox, then checks that its URL serves the new commit |

Jenkins is at <http://jenkins.localhost>, user `admin`. This prints the generated password:

```powershell
kubectl -n jenkins get secret jenkins -o go-template='{{index .data `jenkins-admin-password` | base64decode}}'
```

Jenkins runs on your machine, where GitHub cannot call it, so it checks for new pull requests
every 15 minutes. **Scan Repository Now** in the "Pull requests" job checks at once. A separate job
deletes the sandboxes of closed pull requests every 10 minutes.

### Connect a GitHub token (optional)

With a token, Jenkins checks every 2 minutes, shows the build result on the pull request, and
comments with the sandbox address. Create a fine-grained token for this repository only, with
read access to Contents, and read and write access to Pull requests and Commit statuses. Store it
in the cluster, not in a file:

```powershell
$token = Read-Host "GitHub token"
kubectl -n jenkins create secret generic github-token --from-literal=username=x-access-token --from-literal=password=$token
kubectl -n jenkins label secret github-token jenkins.io/credentials-type=usernamePassword
```

Then turn it on:

```powershell
terraform -chdir=infra/platform apply -var github_token_enabled=true
```

## Deploy a sandbox by hand

Point `kubectl` and `helm` at the project's cluster:

```powershell
$env:KUBECONFIG = "$PWD\.kube\config"
```

Build the application image, tagged with the current commit, and load it into the cluster:

```powershell
$tag = git rev-parse --short HEAD
docker build --build-arg GIT_COMMIT=$tag -t clinic-booking:$tag demo-app
kind load docker-image clinic-booking:$tag --name kube-sandbox
```

Create a namespace that refuses privileged pods, then install the sandbox in it:

```powershell
kubectl create namespace sandbox-pr-1
kubectl label namespace sandbox-pr-1 pod-security.kubernetes.io/enforce=restricted
helm upgrade --install pr-1 charts/sandbox -n sandbox-pr-1 --set app.image.tag=$tag --wait
```

Open <http://pr-1.sandbox.localhost>. To update the sandbox, build a new image and run the last
command again.

Put it to sleep, keeping its data. Use `--replicas=1` to wake it:

```powershell
kubectl -n sandbox-pr-1 scale deploy/web sts/db --replicas=0
```

Delete it with all its data:

```powershell
kubectl delete namespace sandbox-pr-1
```

### What a sandbox contains

| Part | Purpose |
|---|---|
| Deployment, Service, Ingress | The application and its URL |
| StatefulSet and volume | A private PostgreSQL database |
| Secret | A random database password, kept across updates |
| NetworkPolicy | Allows only ingress controller to app, app to database, and DNS |
| ResourceQuota | Caps CPU, memory, storage and pods for the whole sandbox |

## Design decisions

**Images are built without Docker or privileged pods.** Mounting the Docker socket, or running
Docker in a privileged pod, would let a build take over the node. Rootless BuildKit does neither.

**Building and deploying use separate pods.** The pod that runs the pull request's code has no
Kubernetes credentials. The one that deploys never runs that code.

**The deployer is limited twice.** RBAC gives it rights only inside sandboxes. RBAC cannot match
namespaces by prefix, so an admission policy refuses any change outside `sandbox-pr-*`.

**Pull requests from forks are ignored.** They would run a stranger's code in a pipeline that can
deploy.

**A deployment succeeds only when a visitor sees the new commit.** For a few seconds after an
update, the old version can still answer.

**One namespace per sandbox.** Limits, network rules and security level all apply to a namespace,
and deleting it removes everything at once.

**Sandboxes have no internet access.** They run code that has not been reviewed yet, so everything
is blocked first and only the required paths are opened.

**The app waits for its database.** Both start together, so the app retries its first connection
instead of crashing.

**The database prevents double booking, not the application.** Checking that a slot is free and
then inserting leaves a gap where two requests both pass. A `UNIQUE` constraint has no gap, even
with several replicas. A test sends 20 simultaneous bookings and expects exactly one to succeed.

**Tests use PostgreSQL, not an in-memory database.** The rule above lives in the database, so
testing on a different one would prove little.

**Terraform is split into two layers.** Configuring the Helm provider from a cluster created in the
same state breaks when the cluster is replaced. Separate states also let the platform change
without putting the cluster at risk.

**Traefik instead of ingress-nginx.** The community ingress-nginx project has been retired.

**The project has its own kubeconfig.** It is written to `.kube/config` in this folder, so your
personal kubectl configuration is never changed.

**Demo data is a separate Flyway location.** It loads only with the `demo` profile, so it cannot
reach a production database by accident.

## Known limits

- The cluster runs on one machine, with plain HTTP bound to `127.0.0.1`.
- Anyone who can push a branch to the repository can change the pipeline, including its deploy step.
- The registry has no login (only pipeline pods and cluster nodes can reach it), and old images are
  not deleted.
- Terraform state is local. A team would need a shared, locked backend.
