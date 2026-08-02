# ============================================================
#  LegacyLoop — start all 7 backend services locally
#  Prerequisites: MySQL, Redis must already be running
# ============================================================

$mvn = "C:\Users\Victory\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd"
$root = $PSScriptRoot

Write-Host "Loading environment variables from .env..."
if (-not (Test-Path "$root\.env")) {
    Write-Error "ERROR: .env file not found."
    Exit
}

Get-Content "$root\.env" | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#')) {
        $k, $v = $line.Split('=', 2)
        if ($k -and $v) {
            $key = $k.Trim()
            $val = $v.Trim()
            [System.Environment]::SetEnvironmentVariable($key, $val, 'Process')
        }
    }
}

Write-Host "Starting Eureka Server..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl eureka-server spring-boot:run || pause )" -WindowStyle Normal

Write-Host "Waiting 20s for Eureka to start..."
Start-Sleep -Seconds 20

Write-Host "Starting Config Server..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl config-server spring-boot:run -Dspring-boot.run.profiles=native || pause )" -WindowStyle Normal

Write-Host "Waiting 20s for Config Server to start..."
Start-Sleep -Seconds 20

Write-Host "Starting Auth Service..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl auth-service spring-boot:run || pause )" -WindowStyle Normal

Write-Host "Starting Core Service..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl core-service spring-boot:run || pause )" -WindowStyle Normal

Write-Host "Starting Feed Service..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl feed-service spring-boot:run || pause )" -WindowStyle Normal

Write-Host "Starting Payment Service..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl payment-service spring-boot:run || pause )" -WindowStyle Normal

Write-Host "Waiting 40s for business services to register with Eureka..."
Start-Sleep -Seconds 40

Write-Host "Starting API Gateway..."
Start-Process cmd -ArgumentList "/k cd /d `"$root`" && ( `"$mvn`" -pl api-gateway spring-boot:run || pause )" -WindowStyle Normal

Write-Host "`nAll services launched in separate windows!"
Write-Host "Gateway:      http://localhost:8080/actuator/health"
Write-Host "Eureka:       http://localhost:8761"
Write-Host "Auth Swagger:  http://localhost:8081/swagger-ui.html"
Write-Host "Core Swagger:  http://localhost:8082/swagger-ui.html"
