# Démarrage local (bases H2 en mémoire) : build puis lancement ordonné des 7 modules. Logs dans .\logs
# Usage : .\scripts\start-all.ps1                (build + lancement)
#         .\scripts\start-all.ps1 -SkipBuild     (lancement seul, jars déjà construits par IntelliJ)
# Arrêt : .\scripts\stop-all.ps1
param([switch]$SkipBuild)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
New-Item -ItemType Directory -Force logs | Out-Null

if (-not $SkipBuild) {
  if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host "Maven (mvn) est introuvable dans le PATH. Installez-le (winget install Apache.Maven), rouvrez le terminal," -ForegroundColor Red
    Write-Host "ou construisez les jars depuis IntelliJ (Maven > immo-platform > Lifecycle > package) puis relancez avec -SkipBuild." -ForegroundColor Red
    exit 1
  }
  & mvn -q clean package -DskipTests
  if ($LASTEXITCODE -ne 0) { Write-Host "Échec du build Maven" -ForegroundColor Red; exit 1 }
}
if (-not (Test-Path "eureka-server\target\eureka-server-1.0.0.jar")) { Write-Host "Jars absents : lancez d'abord le build (sans -SkipBuild)." -ForegroundColor Red; exit 1 }

$pids = @()
function Run($name) {
  $p = Start-Process java -ArgumentList "-jar","$name\target\$name-1.0.0.jar" -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput "logs\$name.log" -RedirectStandardError "logs\$name.err.log"
  $script:pids += $p.Id
  Write-Host "$name démarré (pid $($p.Id))"
}
function WaitUp($url, $label) {
  Write-Host "Attente de $label..." -NoNewline
  for ($i = 0; $i -lt 60; $i++) {
    try { Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2 | Out-Null; Write-Host " prêt"; return } catch { Start-Sleep -Seconds 2; Write-Host "." -NoNewline }
  }
  Write-Host " délai dépassé (voir logs\)" -ForegroundColor Yellow
}

Run "eureka-server"; WaitUp "http://localhost:8761" "Eureka"
foreach ($s in "auth-service","property-service","listing-service","visit-service","request-service") { Run $s }
WaitUp "http://localhost:8085/actuator/health" "les microservices"
Run "api-gateway"; WaitUp "http://localhost:8080" "la gateway"
$pids | Set-Content logs\pids.txt

Write-Host "`nApplication : http://localhost:8080   |   Eureka : http://localhost:8761" -ForegroundColor Green
Write-Host "Données de démo : attendre ~20 s (enregistrement Eureka) puis .\scripts\seed.ps1"
