param(
    [Parameter(Mandatory)] [string]$BackupFile,
    [switch]$Force
)

$ErrorActionPreference = "Stop"

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$resolvedBackupFile = (Resolve-Path -LiteralPath $BackupFile).Path

if (-not $env:JWT_SECRET) {
    $env:JWT_SECRET = "__restore_not_used__"
}
if (-not $env:GRAFANA_ADMIN_PASSWORD) {
    $env:GRAFANA_ADMIN_PASSWORD = "__restore_not_used__"
}

if (-not $Force) {
    $confirmation = Read-Host "Restoring overwrites database data. Type RESTORE to continue"
    if ($confirmation -ne "RESTORE") {
        throw "Restore cancelled"
    }
}

Push-Location $projectRoot
try {
    Get-Content -LiteralPath $resolvedBackupFile `
        | & docker compose exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
    if ($LASTEXITCODE -ne 0) {
        throw "MySQL restore failed with exit code $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

Write-Host "Restore completed. Restart the app service before accepting traffic."
