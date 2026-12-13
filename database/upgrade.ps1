[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidateNotNullOrEmpty()]
    [string]$Database,

    [string]$DatabaseHost = '127.0.0.1',

    [ValidateRange(1, 65535)]
    [int]$Port = 3306,

    [string]$User = 'root',

    [string]$MysqlPath = 'mysql',

    [string]$LoginPath
)

$ErrorActionPreference = 'Stop'
$mysql = Get-Command -Name $MysqlPath -CommandType Application
$migrationFiles = @(
    '001-fee-type-pricing-method.sql'
    '002-unique-user-phone.sql'
    '003-voided-payment-reference.sql'
)
$migrationDirectory = Join-Path $PSScriptRoot 'migrations'
$statements = foreach ($file in $migrationFiles) {
    Get-Content -LiteralPath (Join-Path $migrationDirectory $file) -Raw -Encoding UTF8
}

$connection = @(
    '--batch'
    '--skip-force'
    '--default-character-set=utf8mb4'
    "--host=$DatabaseHost"
    "--port=$Port"
    "--user=$User"
    "--database=$Database"
)
if ($LoginPath) {
    $connection = @("--login-path=$LoginPath") + $connection
} else {
    $connection += '--password'
}

& $mysql.Source @connection --execute ($statements -join "`n") | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Upgrade failed for database '$Database'. Review the MySQL error before trying again."
}

Write-Host "BlueMoon database '$Database' upgraded successfully."
