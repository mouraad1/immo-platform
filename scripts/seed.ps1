# Données de démonstration (PowerShell). Usage : .\scripts\seed.ps1   [-Base http://localhost:8080]
param([string]$Base = "http://localhost:8080")
$ErrorActionPreference = "Stop"
# Réessaie tant que la gateway répond 503 (service pas encore enregistré dans Eureka)
function Call($path, $bytes, $headers) {
  for ($i = 1; $i -le 30; $i++) {
    try { return Invoke-RestMethod -Method Post -Uri "$Base$path" -Headers $headers -ContentType "application/json; charset=utf-8" -Body $bytes }
    catch {
      $code = 0; if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
      if ($code -eq 503 -or $code -eq 0) { Write-Host "  $path : service pas prêt, nouvel essai ($i/30)..."; Start-Sleep -Seconds 3 } else { throw }
    }
  }
  throw "Service injoignable pour $path : consultez http://localhost:8761 et le dossier logs\"
}
$login = Call "/api/auth/login" ([Text.Encoding]::UTF8.GetBytes('{"email":"agent@immo.ma","password":"agent123"}')) @{}
$h = @{ Authorization = "Bearer $($login.token)" }
function Post($path, $obj) {
  $json = $obj | ConvertTo-Json -Compress
  Call $path ([Text.Encoding]::UTF8.GetBytes($json)) $h | Out-Null
  Write-Host "OK $path"
}
function Count($path) { $r = Invoke-RestMethod -Uri "$Base$path" -Headers $h; if ($null -eq $r) { 0 } else { @($r).Count } }
$hasProps = (Count "/api/properties") -gt 0
$hasListings = (Count "/api/listings?all=true") -gt 0
if ($hasProps) { Write-Host "Biens déjà présents : propriétaires et biens ignorés." }
if ($hasListings) { Write-Host "Annonces déjà présentes : annonces ignorées." }
if (-not $hasProps) {
Post "/api/owners" @{fullName="Hassan El Idrissi";phone="0661112233";email="hassan@mail.ma";cin="JB123456";address="Founty, Agadir"}
Post "/api/owners" @{fullName="Khadija Benali";phone="0662223344";email="khadija@mail.ma";cin="AE654321";address="Maârif, Casablanca"}
Post "/api/owners" @{fullName="Omar Tazi";phone="0663334455";email="omar@mail.ma";cin="BK998877";address="Guéliz, Marrakech"}
function P($title,$type,$city,$district,$surface,$rooms,$baths,$owner,$seed,$desc) {
  Post "/api/properties" @{title=$title;type=$type;city=$city;district=$district;surface=$surface;rooms=$rooms;bathrooms=$baths;ownerId=$owner;imageUrl="/img/$($type.ToLower()).svg";description=$desc}
}
P "Appartement moderne près de la plage" APPARTEMENT Agadir Founty 95 3 2 1 immo1 "Résidence sécurisée avec parking, balcon et vue sur mer."
P "Villa avec piscine" VILLA Agadir Taghazout 320 5 4 1 immo2 "Grande villa avec jardin, piscine et garage double."
P "Studio meublé centre-ville" APPARTEMENT Casablanca Maârif 38 1 1 2 immo3 "Studio lumineux, entièrement meublé, proche tramway."
P "Appartement familial" APPARTEMENT Casablanca Gauthier 120 4 2 2 immo4 "Quatrième étage avec ascenseur, cuisine équipée."
P "Riad traditionnel rénové" RIAD Marrakech Médina 210 6 5 3 immo5 "Riad avec patio, fontaine et terrasse panoramique."
P "Terrain constructible" TERRAIN Tanger Malabata 500 0 0 3 immo6 "Terrain titré, viabilisé, idéal pour projet résidentiel."
}
function L($propId,$tx,$price,$desc) { Post "/api/listings" @{propertyId=$propId;transactionType=$tx;price=$price;description=$desc} }
if (-not $hasListings) {
L 1 LOCATION 6500 "Disponible immédiatement, 1 mois de caution."
L 2 VENTE 4200000 "Vente directe propriétaire, titre foncier."
L 3 LOCATION 4200 "Charges incluses, idéal étudiant ou jeune actif."
L 4 VENTE 1350000 "Bon état, proche écoles et commerces."
L 5 VENTE 6800000 "Rare : riad de caractère en plein cœur de la Médina."
L 6 VENTE 2500000 "Superficie 500 m², zone R+2."
}
Write-Host "Données de démonstration chargées."
