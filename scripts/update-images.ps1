# Remplace les photos des biens ET des annonces existants par l'illustration correspondant à leur type.
# Usage : .\scripts\update-images.ps1   [-Base http://localhost:8080]
param([string]$Base = "http://localhost:8080")
$ErrorActionPreference = "Stop"
$login = Invoke-RestMethod -Method Post -Uri "$Base/api/auth/login" -ContentType "application/json" -Body '{"email":"agent@immo.ma","password":"agent123"}'
$h = @{ Authorization = "Bearer $($login.token)" }
foreach ($p in @(Invoke-RestMethod -Uri "$Base/api/properties" -Headers $h)) {
  $body = @{ title=$p.title; type=$p.type; city=$p.city; district=$p.district; address=$p.address; surface=$p.surface; rooms=$p.rooms;
             bathrooms=$p.bathrooms; description=$p.description; status=$p.status; ownerId=$p.ownerId; imageUrl="/img/$($p.type.ToLower()).svg" } | ConvertTo-Json -Compress
  Invoke-RestMethod -Method Put -Uri "$Base/api/properties/$($p.id)" -Headers $h -ContentType "application/json; charset=utf-8" -Body ([Text.Encoding]::UTF8.GetBytes($body)) | Out-Null
  Write-Host "OK $($p.title) -> /img/$($p.type.ToLower()).svg"
}
foreach ($l in @(Invoke-RestMethod -Uri "$Base/api/listings?all=true" -Headers $h)) {
  $body = @{ transactionType=$l.transactionType; price=$l.price; title=$l.title; description=$l.description; imageUrl="/img/$($l.propertyType.ToLower()).svg" } | ConvertTo-Json -Compress
  Invoke-RestMethod -Method Put -Uri "$Base/api/listings/$($l.id)" -Headers $h -ContentType "application/json; charset=utf-8" -Body ([Text.Encoding]::UTF8.GetBytes($body)) | Out-Null
  Write-Host "OK annonce $($l.title)"
}
Write-Host "Terminé. Rechargez le site (Ctrl+F5)."
