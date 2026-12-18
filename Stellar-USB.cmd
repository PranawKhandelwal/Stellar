@echo off
if not exist "%LOCALAPPDATA%\StellarLink\StellarLink.exe" (
  echo Install Stellar Link once using windows\Install.ps1.
  pause
  exit /b 1
)
start "" "%LOCALAPPDATA%\StellarLink\StellarLink.exe"
start "" "http://127.0.0.1:18080/"
