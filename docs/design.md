# Design decisions

[Back to the README](../README.md)

## Security

**Images are built without Docker or privileged pods.** Mounting the Docker socket, or running
Docker in a privileged pod, would let a build take over the node. Rootless BuildKit does neither.

**Building and deploying use separate pods.** The pod that runs the pull request's code has no
Kubernetes credentials. The one that deploys never runs that code.

**The deployer is limited twice.** RBAC gives it rights only inside sandboxes. RBAC cannot match
namespaces by prefix, so an admission policy refuses any change outside `sandbox-pr-*`.

**Pull requests from forks are ignored.** They would run a stranger's code in a pipeline that can
deploy.

**Sandboxes have no internet access.** Everything is blocked first, and only the required paths are
opened.

## Sandboxes

**Each sandbox has its own namespace.** Limits, network rules and security level all apply to a
namespace, and deleting it removes everything at once.

**A deployment succeeds only when a visitor sees the new commit.** For a few seconds after an
update, the old version can still answer.

**The app waits for its database.** Both start together, so the app retries its first connection
instead of crashing.

## Infrastructure

**Terraform is split into two layers.** Configuring the Helm provider from a cluster created in the
same state breaks when the cluster is replaced. Separate states also let the platform change
without putting the cluster at risk.

**Traefik is the ingress controller.** The community ingress-nginx project has been retired.

**The project has its own kubeconfig.** It is written to `.kube/config` in the project folder, so
your personal kubectl configuration is never changed.

## Demo app

**The database prevents double booking, not the application.** Checking that a slot is free and
then inserting leaves a gap where two requests both pass. A `UNIQUE` constraint has no gap, even
with several replicas. A test sends 20 simultaneous bookings and expects exactly one to succeed.

**Tests use PostgreSQL, not an in-memory database.** The rule above lives in the database, so
testing on a different one would prove little.

**Demo data is a separate Flyway location.** It loads only with the `demo` profile, so it cannot
reach a production database by accident.

## Known limits

- The cluster runs on one machine, with plain HTTP bound to `127.0.0.1`.
- Anyone who can push a branch to the repository can change the pipeline, including its deploy step.
- The registry has no login (only pipeline pods and cluster nodes can reach it), and old images are
  not deleted.
- Terraform state is local. A team would need a shared, locked backend.
