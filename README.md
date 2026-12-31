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
| Sandbox packaged as a Helm chart | In progress |
| Jenkins pipeline triggered by pull requests | Planned |
| Kubernetes operator in Java: creation, self-repair, sleep, expiry | Planned |
| Monitoring and dashboard | Planned |

## Layout

```
demo-app/         Clinic booking app used to demonstrate sandboxes (Java 21, Spring Boot, PostgreSQL)
infra/cluster/    Terraform: 3-node Kubernetes cluster (kind)
infra/platform/   Terraform: what runs on the cluster (Traefik ingress controller)
scripts/          Create or delete everything
```

## Getting started

You need Docker, Terraform, kubectl, Java 21 and Maven. Port 80 must be free.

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

## Design decisions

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
- Terraform state is local. A team would need a shared, locked backend.
