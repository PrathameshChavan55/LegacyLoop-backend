@echo off
setlocal enabledelayedexpansion

REM ============================================================
REM  LegacyLoop — start all 7 backend services locally
REM  Prerequisites: MySQL, Redis must already be running
REM  Usage: Run from root backend directory
REM ============================================================

SET MVN=C:\Users\Victory\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd

echo Loading environment variables from .env...
if not exist ".env" (
    echo ERROR: .env file not found.
    pause
    exit /b 1
)

for /f "usebackq eol=# delims== tokens=1,*" %%i in (".env") do (
    set "%%i=%%j"
)

echo Starting Eureka Server...
start "Eureka Server" cmd /k ""%MVN%" -pl eureka-server spring-boot:run || pause"

echo Waiting 20s for Eureka to start...
timeout /t 20 /nobreak

echo Starting Config Server...
start "Config Server" cmd /k ""%MVN%" -pl config-server spring-boot:run -Dspring-boot.run.profiles=native || pause"

echo Waiting 20s for Config Server to start...
timeout /t 20 /nobreak

echo Starting Auth Service...
start "Auth Service" cmd /k ""%MVN%" -pl auth-service spring-boot:run || pause"

echo Starting Core Service...
start "Core Service" cmd /k ""%MVN%" -pl core-service spring-boot:run || pause"

echo Starting Feed Service...
start "Feed Service" cmd /k ""%MVN%" -pl feed-service spring-boot:run || pause"

echo Starting Payment Service...
start "Payment Service" cmd /k ""%MVN%" -pl payment-service spring-boot:run || pause"

echo Waiting 40s for business services to register with Eureka...
timeout /t 40 /nobreak

echo Starting API Gateway (last)...
start "API Gateway" cmd /k ""%MVN%" -pl api-gateway spring-boot:run || pause"

echo.
echo ============================================================
echo  All services launched in separate windows!
echo  Gateway:    http://localhost:8080/actuator/health
echo  Eureka:     http://localhost:8761
echo  Auth Swagger: http://localhost:8081/swagger-ui.html
echo  Core Swagger: http://localhost:8082/swagger-ui.html
echo ============================================================
pause
