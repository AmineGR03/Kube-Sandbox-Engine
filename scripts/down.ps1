# Deletes the platform and the cluster, including everything running in it.
$ErrorActionPreference = 'Stop'
$infra = Join-Path $PSScriptRoot '..\infra'

foreach ($layer in 'platform', 'cluster') {
    Write-Host "== $layer"
    terraform "-chdir=$infra\$layer" destroy -input=false -auto-approve
    if ($LASTEXITCODE -ne 0) { throw "terraform destroy failed for $layer" }
}
