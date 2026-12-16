$ErrorActionPreference = "Stop"

$secret = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
if ([string]::IsNullOrWhiteSpace($secret)) {
    $secret = [Environment]::GetEnvironmentVariable("JWT_SECRET", "Process")
}
if ([string]::IsNullOrWhiteSpace($secret)) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
    } finally {
        $rng.Dispose()
    }

    $secret = [Convert]::ToBase64String($bytes)
    [Environment]::SetEnvironmentVariable("JWT_SECRET", $secret, "User")
}

$apiKey = [Environment]::GetEnvironmentVariable("ALERTAS_API_KEY", "User")
if ([string]::IsNullOrWhiteSpace($apiKey)) {
    $apiKey = [Environment]::GetEnvironmentVariable("ALERTAS_API_KEY", "Process")
}
if ([string]::IsNullOrWhiteSpace($apiKey)) {
    $apiKey = "alertas-interna-local"
}

$env:SERVER_PORT = "8084"
$env:DB_URL = "jdbc:mariadb://localhost:3307/alertas_db"  # Puerto anterior: 3306
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = ""
$env:JWT_SECRET = $secret
$env:EUREKA_URL = "http://localhost:8761/eureka/"
$env:ALERTAS_API_KEY = $apiKey

Write-Host "Ejecutando alertas-y-desviaciones en el puerto 8084"
try {
    Set-Location $PSScriptRoot
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
    Remove-Item Env:\JWT_SECRET -ErrorAction SilentlyContinue
    Remove-Item Env:\ALERTAS_API_KEY -ErrorAction SilentlyContinue
}
