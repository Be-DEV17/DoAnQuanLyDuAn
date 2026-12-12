param([int]$Port = 5500)
$frontendDir = (Join-Path (Split-Path -Parent $PSScriptRoot) "frontend") -replace '\\', '/'

$node = Get-Command node -ErrorAction SilentlyContinue
$py = Get-Command python -ErrorAction SilentlyContinue

if ($node) {
    Write-Host "Khoi chay Frontend ZenflowYOGA (Node.js) tai http://localhost:$Port" -ForegroundColor Green
    $js = "const http=require('http'),fs=require('fs'),path=require('path');const root='$frontendDir';const mime={'.html':'text/html; charset=utf-8','.css':'text/css; charset=utf-8','.js':'application/javascript; charset=utf-8','.json':'application/json','.png':'image/png','.jpg':'image/jpeg','.jpeg':'image/jpeg','.webp':'image/webp','.svg':'image/svg+xml','.ico':'image/x-icon'};http.createServer((req,res)=>{const clean=decodeURIComponent((req.url||'/').split('?')[0]);let p=path.join(root,clean==='/'?'index.html':clean);if(!fs.existsSync(p)||fs.statSync(p).isDirectory())p=path.join(root,'index.html');res.writeHead(200,{'Content-Type':mime[path.extname(p).toLowerCase()]||'application/octet-stream','Cache-Control':'no-store'});fs.createReadStream(p).pipe(res);}).listen($Port,'127.0.0.1',()=>console.log('Frontend dang chay tai: http://localhost:$Port'));"
    & $node.Source -e $js
} elseif ($py) {
    Set-Location $frontendDir
    Write-Host "Khoi chay Frontend ZenflowYOGA (Python) tai http://localhost:$Port" -ForegroundColor Green
    & python -m http.server $Port
} else {
    Write-Host "Khong tim thay Node.js hoac Python. Vui long mo frontend/index.html bang VS Code Live Server (port $Port)." -ForegroundColor Yellow
}
