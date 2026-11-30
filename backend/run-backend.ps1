#Requires -Version 5.1
[CmdletBinding()]
param(
    [ValidateSet('MySQL', 'H2')][string]$Profile = 'MySQL',
    [switch]$Initialize,
    [switch]$DebugJvm,
    [switch]$RunTests
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '../scripts/local-config.ps1')
$envName = if ($Profile -eq 'H2') { '.env.h2' } else { '.env' }
$envPath = Join-Path $PSScriptRoot $envName

if ($Initialize -or ($Profile -eq 'H2' -and -not $RunTests -and -not (Test-Path -LiteralPath $envPath))) {
    if (-not (Test-Path -LiteralPath $envPath)) {
        $bytes = New-Object byte[] 32
        $random = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $random.GetBytes($bytes) } finally { $random.Dispose() }
        $secret = [Convert]::ToBase64String($bytes)
        $template = Get-Content -LiteralPath (Join-Path $PSScriptRoot '.env.example') -Raw -Encoding UTF8
        $contents = $template -replace '(?m)^JWT_SECRET=(?=\r?$)', "JWT_SECRET=$secret"
        $file = [IO.File]::Open($envPath, [IO.FileMode]::CreateNew)
        try {
            $encoded = [Text.Encoding]::UTF8.GetBytes($contents)
            $file.Write($encoded, 0, $encoded.Length)
        } finally {
            $file.Dispose()
        }
        Write-Host "Created backend/$envName."
    }
    if ($Initialize) {
        Write-Host "Configuration file: backend/$envName"
        return
    }
}

$wrapper = Join-Path $PSScriptRoot 'mvnw.cmd'
$java = Get-Command java.exe -ErrorAction SilentlyContinue
if ($env:JAVA_HOME) {
    $javaPath = Join-Path $env:JAVA_HOME 'bin/java.exe'
} elseif ($java) {
    $javaPath = $java.Source
}
if (-not $javaPath -or -not (Test-Path -LiteralPath $javaPath -PathType Leaf)) {
    throw 'A JDK (17 or later) is required. Check JAVA_HOME and PATH.'
}
$javaInfo = & $javaPath --version
if ($LASTEXITCODE -ne 0 -or ($javaInfo | Select-Object -First 1) -notmatch '\b(\d+)\.\d+') {
    throw 'Could not detect the Java version. Set JAVA_HOME to a JDK (17 or later).'
}
if ([int]$Matches[1] -lt 17 -or -not (Test-Path -LiteralPath (Join-Path (Split-Path $javaPath) 'javac.exe'))) {
    throw 'Use a JDK version 17 or later.'
}
if (-not (Test-Path -LiteralPath $wrapper -PathType Leaf)) { throw 'Missing backend/mvnw.cmd.' }

$settings = @{
    SPRING_APPLICATION_JSON = '{"debug":false,"spring":{"jpa":{"show-sql":false}},"logging":{"level":{"org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration":"ERROR"}}}'
}
$mavenArguments = @('test', '-Dtest=*,!MySqlConfigurationIntegrationTests,!MySqlReleaseVerificationTests')
if (-not $RunTests) {
    if (-not (Test-Path -LiteralPath $envPath -PathType Leaf)) {
        throw 'Run backend/run-backend.ps1 -Initialize, then fill the confirmed MySQL settings in backend/.env.'
    }
    $keys = @('SERVER_PORT', 'JWT_SECRET', 'JWT_EXPIRATION_SECONDS', 'GEMINI_API_KEY', 'GEMINI_MODEL')
    if ($Profile -eq 'MySQL') {
        $keys += @('DB_HOST', 'DB_PORT', 'DB_NAME', 'DB_USERNAME', 'DB_PASSWORD',
            'SPRING_JPA_HIBERNATE_DDL_AUTO', 'SPRING_SQL_INIT_MODE')
    }
    $fileSettings = Read-Cdtn2Env -Path $envPath -Keys $keys
    foreach ($name in $fileSettings.Keys) { $settings[$name] = $fileSettings[$name] }
    if ([string]::IsNullOrWhiteSpace($settings.JWT_SECRET) -or $settings.JWT_SECRET.Length -lt 32) {
        throw "Set JWT_SECRET (at least 32 characters) in backend/$envName."
    }
    $port = Get-Cdtn2Port -Value $settings.SERVER_PORT -Default 8081 -Name SERVER_PORT
    Assert-Cdtn2PortFree -Port $port
    $settings.SERVER_PORT = "$port"
    $settings.SERVER_ADDRESS = '127.0.0.1'
    if (-not $settings.JWT_EXPIRATION_SECONDS) { $settings.JWT_EXPIRATION_SECONDS = '7200' }
    $expiration = 0L
    if (-not [long]::TryParse($settings.JWT_EXPIRATION_SECONDS, [ref]$expiration) -or $expiration -le 0) {
        throw 'JWT_EXPIRATION_SECONDS must be a positive integer.'
    }

    $springProfile = 'h2'
    if ($Profile -eq 'MySQL') {
        foreach ($key in 'DB_NAME', 'DB_USERNAME', 'DB_PASSWORD') {
            if ([string]::IsNullOrWhiteSpace($settings[$key])) {
                throw "Set $key in backend/.env for the confirmed local demo database."
            }
        }
        if (-not $settings.DB_HOST) { $settings.DB_HOST = '127.0.0.1' }
        if ($settings.DB_HOST -notin @('localhost', '127.0.0.1', '::1')) {
            throw 'DB_HOST must refer to the local MySQL server.'
        }
        if ($settings.DB_NAME -notmatch '^[\w-]+$') { throw 'Invalid DB_NAME syntax.' }
        $dbPort = Get-Cdtn2Port -Value $settings.DB_PORT -Default 3306 -Name DB_PORT
        $client = New-Object Net.Sockets.TcpClient
        try {
            if (-not $client.ConnectAsync($settings.DB_HOST, $dbPort).Wait(3000) -or -not $client.Connected) {
                throw 'Connection failed.'
            }
        } catch {
            throw "Cannot reach local MySQL on port $dbPort. Check the MySQL service and DB_PORT."
        } finally {
            $client.Dispose()
        }
        if (($settings.SPRING_JPA_HIBERNATE_DDL_AUTO -and $settings.SPRING_JPA_HIBERNATE_DDL_AUTO -ne 'validate') -or
            ($settings.SPRING_SQL_INIT_MODE -and $settings.SPRING_SQL_INIT_MODE -ne 'never')) {
            throw 'MySQL requires SPRING_JPA_HIBERNATE_DDL_AUTO=validate and SPRING_SQL_INIT_MODE=never.'
        }
        $springProfile = 'release'
        $jdbcHost = if ($settings.DB_HOST -eq '::1') { '[::1]' } else { $settings.DB_HOST }
        $settings.SPRING_DATASOURCE_URL = "jdbc:mysql://${jdbcHost}:${dbPort}/$($settings.DB_NAME)?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8"
        $settings.SPRING_DATASOURCE_USERNAME = $settings.DB_USERNAME
        $settings.SPRING_DATASOURCE_PASSWORD = $settings.DB_PASSWORD
        $settings.SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
        $settings.SPRING_SQL_INIT_MODE = 'never'
        $settings.SPRING_JPA_DEFER_DATASOURCE_INITIALIZATION = 'false'
    }
    $mavenArguments = @('spring-boot:run', "-Dspring-boot.run.profiles=$springProfile",
        '-Dspring-boot.run.main-class=com.marketplace.ParttimeMarketplaceApplication')
    if ($DebugJvm) {
        Assert-Cdtn2PortFree -Port 5005
        $mavenArguments += '-Dspring-boot.run.jvmArguments=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5005'
    }
}

$isolated = '^(DB_|SPRING_|SERVER_|JWT_|GEMINI_|CDTN2_MYSQL_|APP_JWT_|AI_GEMINI_)'
$original = @{}
foreach ($name in @(Get-ChildItem Env: | Where-Object Name -match $isolated | Select-Object -ExpandProperty Name) + @($settings.Keys)) {
    $original[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}
Push-Location -LiteralPath $PSScriptRoot
try {
    foreach ($name in $original.Keys) { [Environment]::SetEnvironmentVariable($name, $null, 'Process') }
    foreach ($name in $settings.Keys) { [Environment]::SetEnvironmentVariable($name, $settings[$name], 'Process') }
    if ($RunTests) {
        & $wrapper @mavenArguments
    } else {
        Write-Host "CDTN2 STARTING ($Profile, port $port)"
        & $wrapper @mavenArguments | ForEach-Object {
            Write-Output $_
            if ($_ -match '\bStarted ParttimeMarketplaceApplication in \d') {
                $response = Invoke-RestMethod -Uri "http://127.0.0.1:$port/api/v1/categories" -TimeoutSec 5
                if ($null -eq $response.data) { throw 'CDTN2 categories API did not return a data payload.' }
                Write-Host 'CDTN2 READY'
            }
        }
    }
    $exitCode = $LASTEXITCODE
} finally {
    foreach ($name in $original.Keys) { [Environment]::SetEnvironmentVariable($name, $original[$name], 'Process') }
    Pop-Location
}
exit $exitCode
