# Deploy a sandbox by hand

[Back to the README](../README.md)

These are the steps the pipeline automates. Besides the tools in the quick start, you need
[Helm](https://helm.sh/docs/intro/install/) and [kind](https://kind.sigs.k8s.io/docs/user/quick-start/#installation).
Run everything from the project folder, in the same terminal.

## Create it

1. Point the tools at the project's cluster:

   ```powershell
   $env:KUBECONFIG = "$PWD\.kube\config"
   ```

2. Build the app image, tagged with the current commit, and load it into the cluster:

   ```powershell
   $tag = git rev-parse --short HEAD
   docker build --build-arg GIT_COMMIT=$tag -t clinic-booking:$tag demo-app
   kind load docker-image clinic-booking:$tag --name kube-sandbox
   ```

3. Create a namespace that refuses privileged containers:

   ```powershell
   kubectl create namespace sandbox-pr-1
   kubectl label namespace sandbox-pr-1 pod-security.kubernetes.io/enforce=restricted
   ```

4. Install the sandbox, then open <http://pr-1.sandbox.localhost>:

   ```powershell
   helm upgrade --install pr-1 charts/sandbox -n sandbox-pr-1 --set app.image.tag=$tag --wait
   ```

## Manage it

| Action | Command |
|---|---|
| Update | Repeat steps 2 and 4 after a new commit |
| Put to sleep, keeping its data | `kubectl -n sandbox-pr-1 scale deploy/web sts/db --replicas=0` |
| Wake up | `kubectl -n sandbox-pr-1 scale deploy/web sts/db --replicas=1` |
| Delete with all its data | `kubectl delete namespace sandbox-pr-1` |

## What it contains

| Part | Purpose |
|---|---|
| Deployment, Service, Ingress | The app and its URL |
| StatefulSet and volume | A private PostgreSQL database |
| Secret | A random database password, kept across updates |
| NetworkPolicy | Allows only ingress controller to app, app to database, and DNS |
| ResourceQuota | Caps CPU, memory, storage and pods for the whole sandbox |
