param([string]$Serial)
$ErrorActionPreference='Stop'
$adb=(Get-Command adb.exe).Source
$node=(Get-Command node.exe).Source
if(!$Serial){$Serial=(& $adb -d get-serialno).Trim()}
if($Serial -notmatch '^[A-Za-z0-9_-]+$' -or (& $adb -s $Serial get-state) -ne 'device'){throw 'Connect and authorize one USB tablet first.'}
$folder=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'StellarLink'
$startup=Join-Path ([Environment]::GetFolderPath('Startup')) 'Stellar Link.lnk'
$exe=Join-Path $folder 'StellarLink.exe'
if(Get-Process StellarLink -ErrorAction SilentlyContinue){throw 'Quit Stellar Link from the tray before reinstalling.'}
New-Item -ItemType Directory -Force -Path $folder | Out-Null
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:winexe /reference:System.Windows.Forms.dll /reference:System.Drawing.dll "/out:$exe" "$PSScriptRoot\StellarLink.cs"
if($LASTEXITCODE){throw 'Could not compile Stellar Link.'}
Copy-Item -LiteralPath "$PSScriptRoot\stellar-link.cjs" -Destination $folder -Force
$utf8=New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText("$folder\node-path.txt",$node,$utf8)
[IO.File]::WriteAllText("$folder\settings.json",(@{adb=$adb;serial=$Serial}|ConvertTo-Json),$utf8)
if((& $adb forward --list) -match "^$([regex]::Escape($Serial))\s+tcp:18080\s+tcp:18080\s*$"){
 & $adb -s $Serial forward --remove tcp:18080
}
$shortcut=(New-Object -ComObject WScript.Shell).CreateShortcut($startup)
$shortcut.TargetPath=$exe
$shortcut.WorkingDirectory=$folder
$shortcut.Description='Stellar tablet USB and Wi-Fi connection'
$shortcut.Save()
Start-Process -WindowStyle Hidden -FilePath $exe -WorkingDirectory $folder
Start-Sleep -Seconds 5
if(!(Get-Process StellarLink -ErrorAction SilentlyContinue)){throw 'Stellar Link could not start. Check local port 18080.'}
Write-Output "Stellar Link running for $Serial. Sign-in shortcut: $startup"

