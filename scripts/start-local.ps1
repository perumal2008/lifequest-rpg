param(
    [string]$MongoUri = "mongodb://localhost:27017/lifequest_rpg",
    [string]$AiProvider = "",
    [string]$AiModel = "gemini-2.0-flash",
    [switch]$RebuildJar
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$LocalDir = Join-Path $Root ".local"
New-Item -ItemType Directory -Force -Path $LocalDir | Out-Null

# 1. Verify MongoDB service
$mongoSvc = Get-Service -Name "MongoDB" -ErrorAction SilentlyContinue
if ($mongoSvc -and $mongoSvc.Status -ne "Running") {
    Write-Host "Starting MongoDB service..." -ForegroundColor Cyan
    Start-Service -Name "MongoDB"
}

# 2. Configure JAVA_HOME
if (-not $env:JAVA_HOME) {
    $DefaultJdk = "C:\Users\perum\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
    if (Test-Path $DefaultJdk) {
        $env:JAVA_HOME = $DefaultJdk
    } else {
        throw "JAVA_HOME is not set. Please set JAVA_HOME to JDK 17."
    }
}

$BackendDir = Join-Path $Root "backend"
$FrontendDir = Join-Path $Root "frontend"
$JarPath = Join-Path $BackendDir "target\lifequest-backend-1.0.0.jar"

if ($RebuildJar -or -not (Test-Path $JarPath)) {
    Write-Host "Building Spring Boot JAR..." -ForegroundColor Cyan
    Push-Location $BackendDir
    try {
        .\mvnw.cmd -q -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw "Backend build failed." }
    } finally {
        Pop-Location
    }
}

if ($AiProvider) {
    $env:AI_PROVIDER = $AiProvider
    $env:AI_MODEL = $AiModel
}
$env:MONGODB_URI = $MongoUri

# 3. Start Backend
$javaExe = Join-Path $env:JAVA_HOME "bin\java.exe"
$backendLog = Join-Path $LocalDir "backend.log"
$backendErr = Join-Path $LocalDir "backend.err.log"
$backendProc = Start-Process -FilePath $javaExe `
    -ArgumentList "-jar", $JarPath, "--server.port=8080", "--spring.data.mongodb.uri=$MongoUri" `
    -RedirectStandardOutput $backendLog -RedirectStandardError $backendErr `
    -PassThru -WindowStyle Hidden

# 4. Start Frontend
$frontendLog = Join-Path $LocalDir "frontend.log"
$frontendErr = Join-Path $LocalDir "frontend.err.log"
$frontendProc = Start-Process -FilePath "cmd.exe" `
    -ArgumentList "/c", "cd /d `"$FrontendDir`" && npm run dev -- --port 5173" `
    -RedirectStandardOutput $frontendLog -RedirectStandardError $frontendErr `
    -PassThru -WindowStyle Hidden

@{
    backendPid  = $backendProc.Id
    frontendPid = $frontendProc.Id
    mongoUri    = $MongoUri
    startedAt   = (Get-Date).ToString("o")
} | ConvertTo-Json | Set-Content (Join-Path $LocalDir "pids.json") -Encoding UTF8

Write-Host "Waiting for backend health on http://localhost:8080/api/health..." -ForegroundColor Cyan
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 1
    try {
        $h = Invoke-RestMethod "http://localhost:8080/api/health"
        if ($h.success) {
            Write-Host "LIFEQUEST RPG is ready!" -ForegroundColor Green
            Write-Host "  Frontend : http://localhost:5173"
            Write-Host "  Backend  : http://localhost:8080/api (DB: $($h.data.database))"
            Write-Host "  MongoDB  : $MongoUri"
            Write-Host "  Stop with: .\scripts\stop-local.ps1"
            exit 0
        }
    } catch {}
}

Write-Host "Backend started (PID $($backendProc.Id)), check .local\backend.log if still initializing." -ForegroundColor Yellow
