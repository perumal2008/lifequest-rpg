param(
    [switch]$GenerateJwtSecret
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot

Write-Host "=== LIFEQUEST RPG Deployment Preflight ===" -ForegroundColor Cyan

# 1. Verify no secrets or local build artifacts are tracked by Git
Push-Location $Root
try {
    $trackedSecrets = git ls-files | Select-String -Pattern "(^|/)\.env$|\.jks$|\.keystore$|node_modules/|backend/target/|frontend/dist/"
    if ($trackedSecrets) {
        Write-Host "ERROR: Sensitive or build files tracked in Git:" -ForegroundColor Red
        $trackedSecrets | ForEach-Object { Write-Host "  $_" }
        exit 1
    }
    Write-Host "[OK] Git repository has zero tracked .env, keystore, node_modules, or target files." -ForegroundColor Green

    $remotes = git remote -v
    if (-not $remotes) {
        Write-Host "[INFO] No Git remote configured yet. Create a GitHub repo and run:" -ForegroundColor Yellow
        Write-Host "       git remote add origin https://github.com/<your-username>/lifequest-rpg.git"
        Write-Host "       git push -u origin main"
    } else {
        Write-Host "[OK] Git remotes:" -ForegroundColor Green
        $remotes
    }
} finally {
    Pop-Location
}

if ($GenerateJwtSecret) {
    $bytes = New-Object byte[] 48
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $secret = [Convert]::ToBase64String($bytes)
    Write-Host "`nGenerated 384-bit JWT_SECRET (copy into Render Dashboard, never commit):" -ForegroundColor Magenta
    Write-Host $secret
}

# 2. Verify Frontend tests & production build
Push-Location (Join-Path $Root "frontend")
try {
    Write-Host "`nRunning Frontend Vitest suite..." -ForegroundColor Cyan
    npm test
    if ($LASTEXITCODE -ne 0) { throw "Frontend tests failed." }
    Write-Host "Building Frontend production bundle..." -ForegroundColor Cyan
    npm run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend production build failed." }
    Write-Host "[OK] Frontend tests & production build succeeded." -ForegroundColor Green
} finally {
    Pop-Location
}

# 3. Verify Backend tests
$env:JAVA_HOME = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { "C:\Users\perum\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.20.101-hotspot" }
Push-Location (Join-Path $Root "backend")
try {
    Write-Host "`nRunning Backend JUnit integration suite..." -ForegroundColor Cyan
    .\mvnw.cmd test
    if ($LASTEXITCODE -ne 0) { throw "Backend tests failed." }
    Write-Host "[OK] Backend tests passed." -ForegroundColor Green
} finally {
    Pop-Location
}

Write-Host "`n=== Preflight Passed! Ready for MongoDB Atlas + Render + Vercel ===" -ForegroundColor Green
