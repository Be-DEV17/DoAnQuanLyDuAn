param([string]$Profile = "")

$backendDir = Join-Path (Split-Path -Parent $PSScriptRoot) "backend"
if (-not (Test-Path (Join-Path $backendDir ".env"))) {
    Copy-Item (Join-Path $backendDir ".env.example") (Join-Path $backendDir ".env")
    Write-Host "Da tao backend\.env tu .env.example (SERVER_PORT=8085)." -ForegroundColor Yellow
}

Set-Location $backendDir
if ($Profile -ne "") {
    Write-Host "Khoi chay ZenFlow Yoga Backend voi profile '$Profile' (Swagger: http://localhost:8085/swagger-ui/index.html)..." -ForegroundColor Green
    & mvn spring-boot:run "-Dspring-boot.run.profiles=$Profile"
} else {
    Write-Host "Khoi chay ZenFlow Yoga Backend voi PostgreSQL (Swagger: http://localhost:8085/swagger-ui/index.html)..." -ForegroundColor Green
    & mvn spring-boot:run
}
