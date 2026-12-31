# Use the pipeline

[Back to the README](../README.md)

## Sign in to Jenkins

Jenkins is at <http://jenkins.localhost>. The user is `admin`. To print the password, run this from
the project folder:

```powershell
$env:KUBECONFIG = "$PWD\.kube\config"
kubectl -n jenkins get secret jenkins -o go-template='{{index .data `jenkins-admin-password` | base64decode}}'
```

## What runs, and when

| Job | What it does | When |
|---|---|---|
| Pull requests | Looks for new pull requests and commits, then runs the `Jenkinsfile` | Every 15 minutes, or 2 with a token |
| Sandbox cleanup | Deletes the sandboxes of closed pull requests | Every 10 minutes |

Jenkins runs on your machine, where GitHub cannot call it, so it has to check regularly. To check
at once, open **Pull requests** and select **Scan Repository Now**.

To use another repository, set `github_repository` in `infra/platform/terraform.tfvars`.

## Connect a GitHub token (optional)

With a token, Jenkins checks more often, shows the build result on the pull request, and comments
with the sandbox address.

1. On GitHub, create a fine-grained token for this repository only, with these permissions:

   | Permission | Access |
   |---|---|
   | Contents | Read |
   | Pull requests | Read and write |
   | Commit statuses | Read and write |

2. Store it in the cluster, not in a file:

   ```powershell
   $token = Read-Host "GitHub token"
   kubectl -n jenkins create secret generic github-token --from-literal=username=x-access-token --from-literal=password=$token
   kubectl -n jenkins label secret github-token jenkins.io/credentials-type=usernamePassword
   ```

3. Turn it on:

   ```powershell
   Add-Content infra\platform\terraform.tfvars 'github_token_enabled = true'
   .\scripts\up.ps1
   ```

Deleting the cluster also deletes the token. Repeat step 2 after a rebuild.
