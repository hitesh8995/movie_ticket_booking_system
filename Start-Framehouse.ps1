param([switch]$Local)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Read-FramehousePassword([string]$Message) {
    $secure = Read-Host $Message -AsSecureString
    $value = [System.Net.NetworkCredential]::new('', $secure).Password
    if ($value.Trim().Length -lt 12 -or [Text.Encoding]::UTF8.GetByteCount($value) -gt 72) {
        throw 'Use at least 12 characters and at most 72 UTF-8 bytes.'
    }
    return $value
}
try {
    $env:ADMIN_EMAIL = (Read-Host 'Dedicated admin email').Trim()
    if ($env:ADMIN_EMAIL -notmatch '^[^@\s]+@[^@\s]+$') { throw 'Enter a valid admin email.' }
    $env:ADMIN_PASSWORD = Read-FramehousePassword 'Admin password (12+ characters)'
    if ($Local) {
        $env:APP_MAIL_MODE = 'console'
        $env:SPRING_PROFILES_ACTIVE = 'default'
        mvn.cmd clean verify
        if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
        java -jar target/movie-booking-1.0.0.jar
    } else {
        $env:DB_PASSWORD = Read-FramehousePassword 'PostgreSQL password (reuse the same password on restart)'
        docker compose up --build
        if ($LASTEXITCODE -ne 0) { throw 'Check Docker Desktop and the build output.' }
    }
} finally {
    Remove-Item Env:ADMIN_PASSWORD,Env:ADMIN_EMAIL,Env:DB_PASSWORD,Env:APP_MAIL_MODE,Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
}
