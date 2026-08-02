param(
    [string]$ServiceName
)

if (-not $ServiceName) {
    Write-Error "ERROR: Service name is required."
    Exit 1
}

$root = "c:\Users\Victory\Downloads\files (2)\LegacyLoop-backend"
$mvn = "C:\Users\Victory\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd"

# Load environment variables from .env
if (Test-Path "$root\.env") {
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
}

Write-Host "Launching $ServiceName..."

if ($ServiceName -eq "config-server") {
    # Force native profile for Config Server to read configs from config-repo folder
    & $mvn -pl $ServiceName spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=native"
} else {
    & $mvn -pl $ServiceName spring-boot:run
}
