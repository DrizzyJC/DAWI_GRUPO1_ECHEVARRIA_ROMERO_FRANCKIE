$ErrorActionPreference = "Stop"
$raiz = $PSScriptRoot

Write-Host "1/3 Compilando la interfaz (Angular)..." -ForegroundColor Cyan
Push-Location "$raiz\frontend"
npm install
npm run build
Pop-Location

Write-Host "2/3 Copiando la interfaz al backend..." -ForegroundColor Cyan
$destino = "$raiz\backend\src\main\resources\static"
if (Test-Path $destino) { Remove-Item "$destino\*" -Recurse -Force } else { New-Item -ItemType Directory -Path $destino | Out-Null }
Copy-Item "$raiz\frontend\dist\mercagestion-web\browser\*" $destino -Recurse

Write-Host "3/3 Compilando el backend (Maven)..." -ForegroundColor Cyan
Push-Location "$raiz\backend"
mvn clean package
Pop-Location

Write-Host ""
Write-Host "Listo. Para ejecutarlo defina DB_USER, DB_PASSWORD y JWT_SECRET y use:" -ForegroundColor Green
Write-Host "  java -jar backend\target\mercagestion-backend-1.0.0.jar"
Write-Host "Luego abra http://localhost:8080"
