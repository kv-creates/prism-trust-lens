@echo off
rem Portable Gradle 8.2 bootstrap for PRISM QuickLens.
setlocal

set "GRADLE_VERSION=8.2"
set "EXPECTED_SHA256=38f66cd6eef217b4c35855bb11ea4e9fbc53594ccccb5fb82dfd317ef8c2c5a3"

if "%GRADLE_USER_HOME%"=="" set "GRADLE_USER_HOME=%USERPROFILE%\.gradle"
set "BOOTSTRAP_DIR=%GRADLE_USER_HOME%\prism-bootstrap"
set "INSTALL_DIR=%BOOTSTRAP_DIR%\gradle-%GRADLE_VERSION%"
set "GRADLE_EXE=%INSTALL_DIR%\bin\gradle.bat"

if exist "%GRADLE_EXE%" goto run_gradle

where gradle >nul 2>nul
if not errorlevel 1 (
  for /f "tokens=1,2" %%A in ('gradle --version ^| findstr /B /C:"Gradle "') do (
    if "%%B"=="%GRADLE_VERSION%" (
      gradle %*
      exit /b %errorlevel%
    )
  )
)

if not exist "%BOOTSTRAP_DIR%" mkdir "%BOOTSTRAP_DIR%"
set "ZIP_PATH=%BOOTSTRAP_DIR%\gradle-%GRADLE_VERSION%-bin.zip"

powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $zip=$env:ZIP_PATH; $url='https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip'; Invoke-WebRequest -Uri $url -OutFile $zip; $actual=(Get-FileHash -Algorithm SHA256 $zip).Hash.ToLower(); if ($actual -ne '%EXPECTED_SHA256%') { Remove-Item $zip -Force; throw 'Gradle distribution checksum mismatch; refusing to execute it.' }; Expand-Archive -Path $zip -DestinationPath '%BOOTSTRAP_DIR%' -Force; Remove-Item $zip -Force"
if errorlevel 1 exit /b 1

:run_gradle
call "%GRADLE_EXE%" %*
exit /b %errorlevel%
