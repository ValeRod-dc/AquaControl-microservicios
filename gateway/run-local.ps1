$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot
$env:SERVER_PORT = "8080"
$env:EUREKA_URL = "http://localhost:8761/eureka/"

Write-Host "Ejecutando API Gateway en http://localhost:8080"
.\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
