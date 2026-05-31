param(
    [string]$MysqlExe = "C:\Program Files\MySQL\MySQL Server 9.7\bin\mysql.exe",
    [string]$User = "root",
    [string]$Password,
    [string]$AppUser = "alkewallet_app",
    [string]$AppPassword = "AlkeWallet123!"
)

if (-not (Test-Path -LiteralPath $MysqlExe)) {
    Write-Error "No se encontro mysql.exe en: $MysqlExe"
    exit 1
}

if (-not $Password) {
    $secure = Read-Host "Password de MySQL para $User" -AsSecureString
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    )
}

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Get-Content -LiteralPath (Join-Path $root "sql\workbench_alkewallet.sql") -Raw | & $MysqlExe "-u$User" "-p$Password"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Get-Content -LiteralPath (Join-Path $root "sql\create_api_user.sql") -Raw | & $MysqlExe "-u$User" "-p$Password"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Get-Content -LiteralPath (Join-Path $root "sql\admin_finalize_alkewallet.sql") -Raw | & $MysqlExe "-u$User" "-p$Password"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

@"
PORT=3000
DB_HOST=127.0.0.1
DB_PORT=3306
DB_USER=$AppUser
DB_PASSWORD=$AppPassword
DB_NAME=alkewallet_MVVM
"@ | Set-Content -LiteralPath (Join-Path $root ".env") -Encoding utf8

Write-Host "Base de datos alkewallet_MVVM creada/actualizada, poblada con 10 clientes y usuario API configurado."
