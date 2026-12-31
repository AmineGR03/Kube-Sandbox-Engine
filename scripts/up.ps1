# Creates the cluster, then installs the platform on it. Safe to run again.
$ErrorActionPreference = 'Stop'
$infra = Join-Path $PSScriptRoot '..\infra'

foreach ($layer in 'cluster', 'platform') {
    Write-Host "== $layer"
    terraform "-chdir=$infra\$layer" init -input=false
    if ($LASTEXITCODE -ne 0) { throw "terraform init failed for $layer" }
    terraform "-chdir=$infra\$layer" apply -input=false -auto-approve
    if ($LASTEXITCODE -ne 0) { throw "terraform apply failed for $layer" }
}

$kubeconfig = terraform "-chdir=$infra\cluster" output -raw kubeconfig_path
Write-Host "`nTo use kubectl on this cluster in this terminal:"
Write-Host "`$env:KUBECONFIG = '$kubeconfig'"
