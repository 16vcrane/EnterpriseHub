param(
    [string]$OutputDirectory = (Join-Path $PSScriptRoot "..\backups")
)

$ErrorActionPreference = "Stop"

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$timestamp = [DateTime]::UtcNow.ToString("yyyyMMddTHHmmssZ")
$outputRoot = [System.IO.Path]::GetFullPath($OutputDirectory)
$backupFile = Join-Path $outputRoot "enterprisehub-mysql-$timestamp.sql"

New-Item -ItemType Directory -Path $outputRoot -Force | Out-Null

if (-not $env:JWT_SECRET) {
    $env:JWT_SECRET = "__backup_not_used__"
}
if (-not $env:GRAFANA_ADMIN_PASSWORD) {
    $env:GRAFANA_ADMIN_PASSWORD = "__backup_not_used__"
}

Push-Location $projectRoot
try {
    & docker compose exec -T mysql sh -c 'exec mysqldump --single-transaction --routines --events --set-gtid-purged=OFF -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' `
        | Set-Content -LiteralPath $backupFile -Encoding UTF8
    if ($LASTEXITCODE -ne 0) {
        throw "MySQL backup failed with exit code $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

Get-Item -LiteralPath $backupFile | Select-Object FullName, Length, LastWriteTime
