@echo off
title FEM - Arranque de Microservicios Java
echo ============================================================
echo   FEM - Fondo de Empleados (Microservicios Spring Boot)
echo ============================================================
echo.

echo [1/5] Compilando e instalando modulos Maven...
call mvn install -DskipTests
if errorlevel 1 (
    echo ERROR: Fallo la compilacion con Maven. Verifica Java 17+, Maven y tu conexion.
    exit /b 1
)

echo [2/5] Iniciando fem-empleados-service (puerto 8081)...
start "FEM Empleados :8081" cmd /k "java -jar fem-empleados-service\target\fem-empleados-service-1.0.0.jar"

echo [3/5] Iniciando fem-prestamos-service (puerto 8082)...
start "FEM Prestamos :8082" cmd /k "java -jar fem-prestamos-service\target\fem-prestamos-service-1.0.0.jar"

echo [4/5] Iniciando fem-firmas-service (puerto 8083)...
start "FEM Firmas OTP :8083" cmd /k "java -jar fem-firmas-service\target\fem-firmas-service-1.0.0.jar"

echo [5/5] Iniciando fem-portal-web (puerto 8090)...
start "FEM Portal Web :8090" cmd /k "java -jar fem-portal-web\target\fem-portal-web-1.0.0.jar"

echo.
echo Microservicios iniciados. Abre en tu navegador: http://localhost:8090/index.html?v=20261210-polished-1
