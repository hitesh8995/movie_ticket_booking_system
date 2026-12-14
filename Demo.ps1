$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$catalog = Invoke-RestMethod "$base/api/movies"
Write-Host "Found $($catalog.Count) films"
$catalog | Format-Table id,title,language,durationMinutes
Write-Host 'Use Sign in > Create customer account to verify your email before booking.'
Start-Process $base
