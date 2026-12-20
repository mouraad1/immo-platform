# Arrête les modules lancés par start-all.ps1
Set-Location (Join-Path $PSScriptRoot "..")
if (Test-Path logs\pids.txt) {
  Get-Content logs\pids.txt | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
  Remove-Item logs\pids.txt
  Write-Host "Services arrêtés."
} else { Write-Host "Aucun fichier logs\pids.txt trouvé." }
