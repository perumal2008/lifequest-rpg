@echo off
setlocal enabledelayedexpansion

where mvn >nul 2>&1
if %ERRORLEVEL%==0 (
  mvn %*
  exit /b %ERRORLEVEL%
)

set "M2_DISTS=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16"
if exist "%M2_DISTS%" (
  for /d %%D in ("%M2_DISTS%\*") do (
    if exist "%%D\bin\mvn.cmd" (
      call "%%D\bin\mvn.cmd" %*
      exit /b %ERRORLEVEL%
    )
  )
)

set "DIST_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.16/apache-maven-3.9.16-bin.zip"
set "ZIP_FILE=%TEMP%\apache-maven-3.9.16-bin.zip"
set "EXTRACT_DIR=%M2_DISTS%\auto"

echo Downloading Apache Maven 3.9.16...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%ZIP_FILE%'; New-Item -ItemType Directory -Force -Path '%EXTRACT_DIR%' | Out-Null; Expand-Archive -Path '%ZIP_FILE%' -DestinationPath '%EXTRACT_DIR%' -Force"
if exist "%EXTRACT_DIR%\apache-maven-3.9.16\bin\mvn.cmd" (
  call "%EXTRACT_DIR%\apache-maven-3.9.16\bin\mvn.cmd" %*
  exit /b %ERRORLEVEL%
)

echo Failed to locate or download Maven. Please install Maven 3.9+.
exit /b 1
