$ErrorActionPreference = "SilentlyContinue"
$Root = Split-Path -Parent $PSScriptRoot
$PidsFile = Join-Path $Root ".local\pids.json"

if (Test-Path $PidsFile) {
    $data = Get-Content $PidsFile | ConvertFrom-Json
    if ($data.backendPid) {
        Stop-Process -Id $data.backendPid -Force
        Write-Host "Stopped backend PID $($data.backendPid)" -ForegroundColor Cyan
    }
    if ($data.frontendPid) {
        taskkill /PID $data.frontendPid /T /F | Out-Null
        Write-Host "Stopped frontend process tree PID $($data.frontendPid)" -ForegroundColor Cyan
    }
    Remove-Item $PidsFile -Force
} else {
    Write-Host "No .local\pids.json found." -ForegroundColor Yellow
}
