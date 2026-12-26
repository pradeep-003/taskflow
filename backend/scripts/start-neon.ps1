param(
    [string]$EnvFile = (Join-Path $PSScriptRoot '..\..\.env.local'),
    [ValidatePattern('^[A-Za-z_][A-Za-z0-9_]{0,62}$')]
    [string]$Database = 'taskflow',
    [switch]$Background
)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $EnvFile)) {
    throw 'Neon environment file not found. Run neon deploy from the project root first.'
}

# Only read the connection variable; do not print it or place credentials in the JDBC URL.
$neonUrl = $null
foreach ($line in [System.IO.File]::ReadAllLines((Resolve-Path -LiteralPath $EnvFile))) {
    if ($line -match '^DATABASE_URL_UNPOOLED\s*=\s*(.*)$') {
        $neonUrl = $Matches[1].Trim().Trim('"').Trim("'")
    }
}
if (-not $neonUrl) { throw 'DATABASE_URL_UNPOOLED is missing from the Neon environment file.' }
$uri = [System.Uri]$neonUrl
$credentials = $uri.UserInfo -split ':', 2
if ($credentials.Count -ne 2 -or $uri.Scheme -notin @('postgres', 'postgresql')) {
    throw 'The Neon Postgres URL is not in the expected format.'
}
$env:DB_USERNAME = [System.Uri]::UnescapeDataString($credentials[0])
$env:DB_PASSWORD = [System.Uri]::UnescapeDataString($credentials[1])
$portPart = if ($uri.IsDefaultPort) { '' } else { ":$($uri.Port)" }
$env:DB_URL = "jdbc:postgresql://$($uri.Host)$portPart/$Database$($uri.Query)"
$env:SPRING_PROFILES_ACTIVE = 'prod'
if (-not $env:CORS_ALLOWED_ORIGINS) { $env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173' }
if (-not $env:JWT_SECRET) {
    $key = [byte[]]::new(32)
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($key) } finally { $random.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($key)
    Write-Host 'Using a temporary local JWT key; tokens expire on restart.'
}

$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
$jar = Join-Path $PSScriptRoot '..\target\taskflow-backend-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Backend JAR not found. Run .\mvnw.cmd package in backend first.' }
if ($Background) {
    $backendDir = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
    Start-Process -FilePath $java -ArgumentList '-jar', "`"$jar`"" -WorkingDirectory $backendDir -WindowStyle Hidden -RedirectStandardOutput (Join-Path $backendDir 'target\neon-local.log') -RedirectStandardError (Join-Path $backendDir 'target\neon-local-error.log') -PassThru
    return
}
& $java -jar $jar
exit $LASTEXITCODE
