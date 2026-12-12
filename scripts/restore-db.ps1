param(
    [Parameter(Mandatory = $true)][string]$BackupFile,
    [string]$DbHost = "localhost",
    [int]$DbPort = 5432,
    [string]$DbName = "zenflow_yoga_v2",
    [string]$DbUser = "postgres"
)

if (-not (Test-Path $BackupFile)) { Write-Error "Khong tim thay file backup: $BackupFile"; exit 1 }
$psql = Get-Command psql -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $psql) {
    $cand = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
    if ($cand) { $psql = $cand.FullName }
}
if (-not $psql) { Write-Error "Khong tim thay psql.exe"; exit 1 }

$secPass = Read-Host "Nhap mat khau PostgreSQL cho '$DbUser'" -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPass)
$env:PGPASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

try {
    & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -v ON_ERROR_STOP=1 -f $BackupFile
    if ($LASTEXITCODE -eq 0) {
        Write-Host "Phuc hoi CSDL '$DbName' thanh cong!" -ForegroundColor Green
    } else {
        Write-Error "Phuc hoi that bai."
    }
} finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}
