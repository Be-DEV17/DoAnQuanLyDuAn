param([int]$Port = 5500)
$frontendDir = Join-Path (Split-Path -Parent $PSScriptRoot) "frontend"
Set-Location $frontendDir

$py = Get-Command python -ErrorAction SilentlyContinue
if ($py) {
    Write-Host "Khoi chay Frontend HTML/CSS/JS tai http://localhost:$Port" -ForegroundColor Green
    & python -m http.server $Port
} else {
    Write-Host "Khong tim thay Python. Ban co the mo truc tiep frontend/index.html bang VS Code Live Server (port 5500)." -ForegroundColor Yellow
}
