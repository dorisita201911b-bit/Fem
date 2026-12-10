Write-Host "=== FEM - Fondo de Empleados (Microservicios Java) ===" -ForegroundColor Green

if (Test-Path ".env") {
    Get-Content ".env" | ForEach-Object {
        if ($_ -match "^\s*([^#][^=]+)=(.*)$") {
            [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
        }
    }
}

Write-Host "[1/5] Compilando e instalando modulos Maven..." -ForegroundColor Cyan
mvn clean install -DskipTests
if ($LASTEXITCODE -ne 0) {
    Write-Error "Fallo la compilacion Maven."
    exit 1
}

$servicios = @(
    @{ Nombre = "FEM Empleados :8081"; Jar = "fem-empleados-service\target\fem-empleados-service-1.0.0.jar" },
    @{ Nombre = "FEM Prestamos :8082"; Jar = "fem-prestamos-service\target\fem-prestamos-service-1.0.0.jar" },
    @{ Nombre = "FEM Firmas OTP :8083"; Jar = "fem-firmas-service\target\fem-firmas-service-1.0.0.jar" },
    @{ Nombre = "FEM Portal Web :8090"; Jar = "fem-portal-web\target\fem-portal-web-1.0.0.jar" }
)

foreach ($svc in $servicios) {
    Write-Host "Iniciando $($svc.Nombre)..." -ForegroundColor Yellow
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "java -jar '$($svc.Jar)'"
}

Write-Host "Listo. Abre http://localhost:8090/index.html?v=20261210-polished-1 en tu navegador." -ForegroundColor Green
