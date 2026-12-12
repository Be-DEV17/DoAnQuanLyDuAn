param(
    [string]$DbHost = "localhost",
    [int]$DbPort = 5432,
    [string]$DbName = "zenflow_yoga_v2",
    [string]$DbUser = "postgres"
)

$psql = Get-Command psql -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $psql) {
    $pgCandidate = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
    if ($pgCandidate) { $psql = $pgCandidate.FullName }
}

if (-not $psql) {
    Write-Error "Khong tim thay psql.exe. Vui long cai PostgreSQL hoac them bin/ vao PATH."
    exit 1
}

$secPass = Read-Host "Nhap mat khau PostgreSQL cho user '$DbUser'" -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPass)
$plainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

$env:PGPASSWORD = $plainPass

try {
    Write-Host "Kiem tra ket noi PostgreSQL ($DbHost`:$DbPort)..." -ForegroundColor Cyan
    $null = & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -tAc "SELECT 1;"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Sai mat khau hoac khong ket noi duoc PostgreSQL."
        exit 1
    }

    $root = Split-Path -Parent $PSScriptRoot
    $exists = (& $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$DbName';") | Out-String
    if ($exists.Trim() -ne "1") {
        Write-Host "1. Tao database moi '$DbName'..." -ForegroundColor Yellow
        & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -c "CREATE DATABASE $DbName;"
        if ($LASTEXITCODE -ne 0) { exit 1 }
    } else {
        Write-Host "1. Database '$DbName' da ton tai." -ForegroundColor Green
    }

    Write-Host "2. Chay schema 001_create_tables.sql (23 bang chuan SRS v1.1)..." -ForegroundColor Yellow
    & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -v ON_ERROR_STOP=1 -f (Join-Path $root "database\schema\001_create_tables.sql")
    if ($LASTEXITCODE -ne 0) { exit 1 }

    Write-Host "3. Chay migration 002_add_indexes_and_views.sql..." -ForegroundColor Yellow
    & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -v ON_ERROR_STOP=1 -f (Join-Path $root "database\migrations\002_add_indexes_and_views.sql")
    if ($LASTEXITCODE -ne 0) { exit 1 }

    Write-Host "4. Nap 7 vai tro & quyen SRS 001_seed_data.sql..." -ForegroundColor Yellow
    & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -v ON_ERROR_STOP=1 -f (Join-Path $root "database\seeds\001_seed_data.sql")
    if ($LASTEXITCODE -ne 0) { exit 1 }

    $envPath = Join-Path $root "backend\.env"
    if (-not (Test-Path $envPath)) {
        Copy-Item (Join-Path $root "backend\.env.example") $envPath
    }
    $ans = Read-Host "Cap nhat DB_HOST/DB_PORT/DB_NAME/DB_PASSWORD trong backend\.env? (Y/N)"
    if ($ans -match '^[Yy]') {
        $lines = Get-Content $envPath
        $updated = $lines | ForEach-Object {
            if ($_ -match '^DB_HOST=') { "DB_HOST=$DbHost" }
            elseif ($_ -match '^DB_PORT=') { "DB_PORT=$DbPort" }
            elseif ($_ -match '^DB_PASSWORD=') { "DB_PASSWORD=$plainPass" }
            elseif ($_ -match '^DB_USER=') { "DB_USER=$DbUser" }
            elseif ($_ -match '^DB_NAME=') { "DB_NAME=$DbName" }
            else { $_ }
        }
        [System.IO.File]::WriteAllLines($envPath, $updated, [System.Text.UTF8Encoding]::new($false))
        Write-Host "Da cap nhat backend\.env!" -ForegroundColor Green
    }

    Write-Host "Hoan tat khoi tao database '$DbName' chuan SRS v1.1!" -ForegroundColor Green
} finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}
