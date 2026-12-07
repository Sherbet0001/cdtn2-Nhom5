function Read-Cdtn2Env {
    param([string]$Path, [string[]]$Keys)

    $values = @{}
    $lineNumber = 0
    foreach ($line in Get-Content -LiteralPath $Path -Encoding UTF8) {
        $lineNumber++
        if ($line -match '^\s*(#|$)') { continue }
        if ($line -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
            throw "Invalid KEY=value syntax at line $lineNumber in $Path."
        }
        $name = $Matches[1]
        if ($name -notin $Keys) { continue }
        $value = $Matches[2].Trim()
        if ($value.StartsWith('"') -or $value.StartsWith("'")) {
            if ($value.Length -lt 2 -or $value[$value.Length - 1] -ne $value[0]) {
                throw "Unclosed quote for $name at line $lineNumber in $Path."
            }
            $value = $value.Substring(1, $value.Length - 2)
        }
        if ($values.ContainsKey($name)) { throw "Duplicate setting $name in $Path." }
        $values[$name] = $value
    }
    return $values
}

function Get-Cdtn2Port {
    param([string]$Value, [int]$Default, [string]$Name)
    if ([string]::IsNullOrWhiteSpace($Value)) { return $Default }
    $port = 0
    if (-not [int]::TryParse($Value, [ref]$port) -or $port -lt 1 -or $port -gt 65535) {
        throw "Invalid $Name. Use a port between 1 and 65535."
    }
    return $port
}

function Assert-Cdtn2PortFree {
    param([int]$Port)
    $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
    if ($listeners.Port -contains $Port) {
        throw "Port $Port is already in use. Stop the relevant project task or choose a free backend port."
    }
}
