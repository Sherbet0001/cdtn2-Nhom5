#Requires -Version 5.1
[CmdletBinding()]
param(
    [ValidateSet('MySQL', 'H2')][string]$Profile = 'MySQL',
    [switch]$Build
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '../scripts/local-config.ps1')
$node = Get-Command node.exe -ErrorAction SilentlyContinue
$npm = Get-Command npm.cmd -ErrorAction SilentlyContinue
if (-not $node -or -not $npm) { throw 'Install Node.js and ensure node.exe and npm.cmd are on PATH.' }
$version = & $node.Source --version
if ($LASTEXITCODE -ne 0 -or $version -notmatch '^v(\d+)\.' -or [int]$Matches[1] -lt 20) {
    throw 'Node.js version 20 or later is required.'
}

Push-Location -LiteralPath $PSScriptRoot
$oldTarget = $env:CDTN2_BACKEND_URL
$oldApiBase = $env:VITE_API_BASE_URL
try {
    if (-not (Test-Path -LiteralPath 'node_modules/.package-lock.json' -PathType Leaf) -or
        -not (Test-Path -LiteralPath 'node_modules/.bin/vite.cmd' -PathType Leaf)) {
        throw 'Frontend dependencies are missing. Run npm.cmd ci in frontend.'
    }
    # npm records the installed tree in its hidden lockfile. Optional packages can be absent on Windows.
    @'
const manifest = require('./package.json');
const wanted = require('./package-lock.json').packages;
const installed = require('./node_modules/.package-lock.json').packages;
const direct = { ...manifest.dependencies, ...manifest.devDependencies };
const fields = ['version', 'resolved', 'integrity'];
const mismatch = Object.keys(direct).some(name =>
    direct[name] !== (wanted[''].dependencies?.[name] ?? wanted[''].devDependencies?.[name]) ||
    !installed['node_modules/' + name]) ||
    Object.entries(installed).some(([path, entry]) =>
        !wanted[path] || fields.some(field => entry[field] !== wanted[path][field]));
process.exitCode = mismatch ? 1 : 0;
'@ | & $node.Source -
    if ($LASTEXITCODE -ne 0) { throw 'Frontend dependencies differ from package-lock.json. Run npm.cmd ci in frontend.' }
    & $npm.Source ls --all --silent > $null
    if ($LASTEXITCODE -ne 0) { throw 'Frontend dependencies are incomplete. Run npm.cmd ci in frontend.' }

    if ($Build) {
        & $npm.Source run build
    } else {
        Assert-Cdtn2PortFree -Port 5173
        $envName = if ($Profile -eq 'H2') { '.env.h2' } else { '.env' }
        $envPath = Join-Path $PSScriptRoot "../backend/$envName"
        $serverPort = ''
        if (Test-Path -LiteralPath $envPath -PathType Leaf) {
            $serverPort = (Read-Cdtn2Env -Path $envPath -Keys @('SERVER_PORT')).SERVER_PORT
        }
        $port = Get-Cdtn2Port -Value $serverPort -Default 8081 -Name SERVER_PORT
        $env:CDTN2_BACKEND_URL = "http://127.0.0.1:$port"
        $env:VITE_API_BASE_URL = '/api/v1'
        Write-Host "Vite API target: $env:CDTN2_BACKEND_URL"
        & $npm.Source run dev -- --host 127.0.0.1 --port 5173 --strictPort
    }
    $exitCode = $LASTEXITCODE
} finally {
    $env:CDTN2_BACKEND_URL = $oldTarget
    $env:VITE_API_BASE_URL = $oldApiBase
    Pop-Location
}
exit $exitCode
