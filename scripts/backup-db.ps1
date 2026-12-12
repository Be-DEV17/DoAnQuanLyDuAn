param(
    [string]$DbHost = "localhost",
    [int]$DbPort = 5432,
    [string]$DbName = "zenflow_yoga_v2",
    [string]$DbUser = "postgres",
    [string]$OutputDir = "d:\DoAnQuanLyDuAn\database\backups"
)

$pgDump = Get-Command pg_dump -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $pgDump) {
    $cand = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\pg_dump.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
    if ($cand) { $pgDump = $cand.FullName }
}
if (-not $pgDump) { Write-Error "Khong tim thay pg_dump.exe"; exit 1 }

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
$outFile = Join-Path $OutputDir "${DbName}_${stamp}.sql"

$secPass = Read-Host "Nhap mat khau PostgreSQL cho '$DbUser'" -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPass)
$env:PGPASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

try {
    & $pgDump -h $DbHost -p $DbPort -U $DbUser -d $DbName -f $outFile
    if ($LASTEXITCODE -eq 0) {
        Write-Host "Sao luu CSDL thanh cong: $outFile" -ForegroundColor Green
    } else {
        Write-Error "Sao luu that bai."
    }
} finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}
