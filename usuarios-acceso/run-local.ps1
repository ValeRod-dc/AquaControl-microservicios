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
$env:JWT_SECRET = $secret

$adminEmail = [Environment]::GetEnvironmentVariable("APP_BOOTSTRAP_ADMIN_EMAIL", "User")
if ([string]::IsNullOrWhiteSpace($adminEmail)) {
    $adminEmail = [Environment]::GetEnvironmentVariable("APP_BOOTSTRAP_ADMIN_EMAIL", "Process")
}
$encryptedPasswordPath = Join-Path $env:LOCALAPPDATA "AquaControl\usuarios-acceso\bootstrap-admin-password.txt"
$encryptedPassword = $null
if (Test-Path $encryptedPasswordPath) {
    $encryptedPassword = (Get-Content -Path $encryptedPasswordPath -Raw).Trim()
}

if ([string]::IsNullOrWhiteSpace($adminEmail)) {
    do {
        $adminEmail = (Read-Host "Correo para la cuenta inicial de jefatura").Trim()
        if ($adminEmail -notmatch '^[^@\s]+@[^@\s]+\.[^@\s]+$') {
            Write-Host "Ingresa un correo válido."
            $adminEmail = $null
        }
    } while ([string]::IsNullOrWhiteSpace($adminEmail))
    [Environment]::SetEnvironmentVariable("APP_BOOTSTRAP_ADMIN_EMAIL", $adminEmail, "User")
}
$env:APP_BOOTSTRAP_ADMIN_EMAIL = $adminEmail

$adminPassword = [Environment]::GetEnvironmentVariable("APP_BOOTSTRAP_ADMIN_PASSWORD", "Process")
if ([string]::IsNullOrWhiteSpace($adminPassword) -and
        -not [string]::IsNullOrWhiteSpace($encryptedPassword)) {
    try {
        $securePassword = ConvertTo-SecureString $encryptedPassword
        $credential = New-Object System.Management.Automation.PSCredential("bootstrap", $securePassword)
        $adminPassword = $credential.GetNetworkCredential().Password
    } catch {
        throw "No se pudo descifrar la contraseña inicial guardada por Windows. Elimínala y vuelve a ejecutar este script para configurarla de nuevo."
    }
}

if ([string]::IsNullOrWhiteSpace($adminPassword)) {
    $securePassword = Read-Host "Contraseña inicial de jefatura (mínimo 8 caracteres)" -AsSecureString
    if ($securePassword.Length -lt 8) {
        $securePassword.Dispose()
        throw "La contraseña inicial debe tener al menos 8 caracteres."
    }

    $encryptedPassword = ConvertFrom-SecureString $securePassword
    $passwordDirectory = Split-Path -Parent $encryptedPasswordPath
    New-Item -ItemType Directory -Path $passwordDirectory -Force | Out-Null
    Set-Content -Path $encryptedPasswordPath -Value $encryptedPassword -Encoding ASCII
    $credential = New-Object System.Management.Automation.PSCredential("bootstrap", $securePassword)
    $adminPassword = $credential.GetNetworkCredential().Password
    $securePassword.Dispose()
}
$env:APP_BOOTSTRAP_ADMIN_PASSWORD = $adminPassword

try {
    Set-Location $PSScriptRoot
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
    Remove-Item Env:\JWT_SECRET -ErrorAction SilentlyContinue
    Remove-Item Env:\APP_BOOTSTRAP_ADMIN_EMAIL -ErrorAction SilentlyContinue
    Remove-Item Env:\APP_BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    $adminPassword = $null
    $credential = $null
}
