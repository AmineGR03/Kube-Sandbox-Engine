# KubeSandbox Engine

## About the project

KubeSandbox Engine is a platform that gives every pull request its own live copy of an application.
When a developer proposes a change, the platform tests it, packages it, and puts it online in a
private environment called a **sandbox**. Anyone reviewing the change can open a link and try it,
instead of only reading the code.

A sandbox is a complete environment, not a mock-up. It has the application, its own PostgreSQL
database filled with sample data, and its own address, such as `http://pr-42.sandbox.localhost`.
Each new commit updates the same sandbox and keeps its data. When the pull request is merged or
closed, the sandbox and everything in it are deleted.

Everything runs on Kubernetes. Terraform creates the cluster and installs the platform, Jenkins runs
the pipeline, and Helm deploys each sandbox. Because a sandbox runs code that nobody has reviewed
yet, it is also locked down: it cannot reach other sandboxes, the Kubernetes API or the internet, and
it cannot use more than its share of the machine.

The repository includes a demo application, a small clinic booking site, to show the platform at
work.

**Contents:** [The problem](#the-problem) · [How it works](#how-it-works) ·
[Isolation](#what-protects-a-sandbox) · [Design decisions](#design-decisions) ·
[Methodology](#methodology) · [Status](#status) · [Quick start](#quick-start)

## The problem

![Without KubeSandbox, three changes are mixed on one staging server. With it, each change has its own sandbox.](docs/images/why.svg)

Teams often test their changes on one shared staging server before release. This causes three
problems:

- **Conflicts:** two people deploy at the same time, and one overwrites the other's work.
- **Waiting:** a change cannot be tested while someone else is using the server.
- **Late discovery:** when several changes are mixed and something breaks, it is hard to tell which
  one is responsible. Many bugs are found only after merging.

Giving every developer a permanent server would avoid this, but most of those servers would sit idle
while still using resources. KubeSandbox takes the middle path: each change gets a full environment,
but only for as long as it is needed.

## How it works

![Workflow: open a pull request, test, build, scan, deploy, verify, review, merge or close, clean up. A new commit goes back to the tests.](docs/images/workflow.svg)

1. **Open.** A developer opens a pull request. Jenkins checks the repository regularly and finds it.
2. **Test.** Jenkins runs the application's tests against a real PostgreSQL database. If a test fails,
   the pipeline stops here.
3. **Build.** BuildKit turns the code into a container image, labelled with the commit it comes from,
   and stores it in a registry inside the cluster.
4. **Scan.** Trivy looks for known vulnerabilities in the image. A critical one that already has a fix
   stops the pipeline.
5. **Deploy.** Helm creates the sandbox: application, database, address, limits and network rules. If
   the sandbox already exists, it is updated instead.
6. **Verify.** The pipeline opens the sandbox's address like a visitor would, and succeeds only when
   the page shows the new commit.
7. **Review.** People try the change in their browser. A new commit sends the change back to step 2.
8. **Merge or close.** The team accepts or drops the change.
9. **Clean up.** A scheduled job sees that the pull request is closed and deletes its sandbox.

A planned Kubernetes operator will take over the life of the sandboxes: repairing broken ones,
putting idle ones to sleep, and deleting those that pass a time limit.

## What protects a sandbox

![A visitor reaches the app through Traefik, and the app reaches only its own database. Other sandboxes, the Kubernetes API and the internet are blocked.](docs/images/isolation.svg)

There is one way in and one way out. Visitors reach the application through Traefik, the ingress
controller, which sends each address to the right sandbox. From there, the application can reach only
its own database. Apart from name lookups (DNS), every other connection is blocked, so a faulty or
malicious change cannot connect to another sandbox or to the internet.

Kubernetes also enforces a ceiling on the CPU, memory, storage and number of containers of each
sandbox, and refuses containers that run as root.

## Design decisions

### Architecture

**Why Kubernetes?** The project needs to create, isolate, limit and delete many small environments.
Kubernetes has a building block for each of these: namespaces, network policies, resource quotas and
declarative objects. With plain virtual machines or Docker Compose, all of that would have to be
written by hand.

**Why one namespace per sandbox?** Limits, network rules and security level all apply to a namespace.
Deleting it removes everything it contains, so nothing can be forgotten.

**Why Helm?** Every sandbox has the same structure and differs only by name and image. One chart
describes that structure once, and the same command creates a sandbox or updates it.

**Why Jenkins inside the cluster?** The cluster runs on a private machine that a hosted CI service
cannot reach. Jenkins runs next to the sandboxes, so nothing has to be exposed to the internet. Each
build gets a fresh pod that is deleted afterwards, so one build cannot affect the next.

**Why a registry inside the cluster?** Images never leave the machine, no external account is needed,
and the nodes download them in seconds.

**Why Traefik?** The community ingress-nginx project, long the usual choice, has been retired. Traefik
is maintained and works with standard Kubernetes Ingress objects.

### Security

**Why build images without Docker?** The common shortcuts are to give the build access to the Docker
socket, or to run Docker in a privileged pod. Both would let a pull request take over the whole node.
Rootless BuildKit needs neither.

**Why separate pods for building and deploying?** The build pod runs code from the pull request, so it
gets no Kubernetes credentials. The deploy pod has credentials, but never compiles or runs that code.

**Why limit the deploy account twice?** Kubernetes permissions (RBAC) give it rights only inside
sandboxes. But RBAC cannot say "only namespaces whose name starts with `sandbox-pr-`", so an admission
policy adds that rule and refuses everything else.

**Why block only critical vulnerabilities that have a fix?** Stopping a developer for a problem that
nobody can fix yet only teaches them to ignore the scanner. High-severity ones with a fix are listed
in the report, but do not block.

**Why ignore pull requests from forks?** They would let strangers run code in a pipeline that is able
to deploy.

**Why is the cleanup job separate from the pipeline?** The pipeline file comes from the pull request,
so a change could alter it. The cleanup job is installed by Terraform instead. It deletes a sandbox
only when GitHub clearly answers "closed"; if there is any doubt, it keeps it.

### Infrastructure

**Why Terraform?** The whole platform can be deleted and rebuilt with one command, and always ends up
the same. Nothing depends on a setting someone changed by hand and forgot.

**Why split Terraform into two layers?** One layer creates the cluster, the other installs what runs
on it. In a single layer, Terraform would have to connect to a cluster that may not exist yet, which
fails when the cluster is replaced. The split also means the platform can change without risk to the
cluster.

**Why a separate kubeconfig?** The credentials are written to the project folder, so your personal
`kubectl` configuration is never changed.

### Application

**Why does the database prevent double bookings, and not the code?** If the code checks that a slot is
free and then books it, two requests can both pass the check. A unique constraint in the database lets
exactly one through, even with several copies of the application running.

**Why test on PostgreSQL and not an in-memory database?** The rule above lives in the database. Testing
on a different one would prove little about how the application really behaves.

**Why does the application wait for its database?** Both start at the same moment in a new sandbox. The
application retries its first connection instead of crashing.

**Why keep the sample data apart?** It loads only with the `demo` profile, so it cannot reach a
production database by accident.

## Methodology

**Built in stages.** Each stage produces something that works on its own before the next one starts:
first the application and the cluster, then one sandbox deployed by hand, then the pipeline that
automates it. Doing it by hand first shows exactly what has to be automated.

**Blocked by default.** Network access and permissions start at zero. Each one is then opened only
because a specific part needs it.

**Tested by trying to break it.** Checking that a sandbox works is not enough, so the protections were
attacked as well:

| Attempt | Result |
|---|---|
| Reach another sandbox, the Kubernetes API or the internet from a sandbox | Blocked |
| Start more containers than the limit allows | Refused |
| Start a privileged container | Refused |
| Use the deploy account outside the sandboxes | Refused |
| Book the same slot 20 times at once | Exactly one succeeds |
| Delete the database container | It restarts with its data |
| Update a sandbox while it is being used | No failed request |

**Measured, then improved.** Times were measured on the development machine, and the slowest steps
were given a cache:

| Step | First run | With cache |
|---|---|---|
| Build the image | 239 s | 32 s |
| Scan the image | 255 s | 2 s |
| Full pipeline, to update a sandbox | | about 2 min |

The scanner's cache is out of reach of the code being tested, so a pull request cannot use it to hide
a vulnerability.

**Rebuilt from scratch.** The whole platform has been recreated from nothing several times, to confirm
that it does not depend on a manual step. It takes about 4 minutes on the development machine.

## Technology

| Tool | Role in the project |
|---|---|
| Kubernetes (kind) | Runs the sandboxes and the platform, on a local three-node cluster |
| Terraform | Creates the cluster and installs the platform |
| Helm | Packages and deploys one sandbox |
| Jenkins | Runs the pipeline and the cleanup job |
| BuildKit | Builds container images without Docker |
| Trivy | Scans images for vulnerabilities |
| Traefik | Sends each address to the right sandbox |
| Java 21, Spring Boot, PostgreSQL | Demo application |

## Status

- [x] Demo app: a clinic booking site
- [x] Cluster, ingress, image registry and Jenkins, all created by Terraform
- [x] Isolated sandbox packaged as a Helm chart
- [x] Pipeline that tests, builds, scans and deploys
- [ ] First run on a real pull request (tested so far with a simulated one)
- [ ] Kubernetes operator in Java: repairs sandboxes, puts idle ones to sleep, enforces a time limit
- [ ] Monitoring and dashboard

### Known limits

- The cluster runs on one machine, with plain HTTP that only this machine can reach.
- Anyone who can push a branch to the repository can change the pipeline, including its deploy step.
- Sandboxes can still make DNS lookups, which could be misused to leak small amounts of data.
- The registry has no login (only pipeline pods and cluster nodes can reach it), and old images are
  not deleted.
- Terraform state is stored locally. A team would need a shared, locked backend.

## Quick start

You need [Docker](https://docs.docker.com/get-docker/), [Terraform](https://developer.hashicorp.com/terraform/install)
and [kubectl](https://kubernetes.io/docs/tasks/tools/). The scripts are written for PowerShell, and
port 80 must be free.

Create the cluster and install everything:

```powershell
.\scripts\up.ps1
```

Delete it all:

```powershell
.\scripts\down.ps1
```

Then follow one of the guides:

- [**Use the pipeline**](docs/pipeline.md): sign in to Jenkins and connect it to GitHub.
- [**Deploy a sandbox by hand**](docs/manual-sandbox.md): see what the pipeline does, step by step.
- [**Run the demo app alone**](docs/demo-app.md): no Kubernetes needed.

### Project layout

```
demo-app/         The application that sandboxes run
charts/sandbox/   Helm chart for one sandbox
Jenkinsfile, ci/  The pipeline
infra/cluster/    Terraform: the Kubernetes cluster
infra/platform/   Terraform: Traefik, image registry, Jenkins
docs/             Guides and diagrams
```
