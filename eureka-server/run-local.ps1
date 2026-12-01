$ErrorActionPreference = "Stop"

try {
    Set-Location $PSScriptRoot
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
}
