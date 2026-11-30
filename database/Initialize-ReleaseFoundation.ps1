[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[A-Za-z0-9_]+$')]
    [string]$Database,
    [Parameter(Mandatory = $true)]
    [string]$HostName,
    [Parameter(Mandatory = $true)]
    [ValidateRange(1, 65535)]
    [int]$Port,
    [Parameter(Mandatory = $true)]
    [string]$User,
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[A-Za-z0-9.!%+_-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')]
    [ValidateLength(3, 150)]
    [string]$AdminEmail,
    [Security.SecureString]$AdminHash,
    [string]$LoginPath,
    [string]$MySql = 'mysql.exe'
)

$ErrorActionPreference = 'Stop'
$OutputEncoding = [Text.UTF8Encoding]::new($false)
$clientOptions = @('--no-defaults')
if ($LoginPath) {
    $clientOptions += "--login-path=$LoginPath"
} else {
    $clientOptions += '--no-login-paths'
}
$clientOptions += @('--protocol=TCP', "--host=$HostName", "--port=$Port", "--user=$User",
    "--database=$Database", '--default-character-set=utf8mb4', '--batch', '--skip-column-names')

function Invoke-FoundationSql([string]$Sql) {
    $result = $Sql | & $MySql @clientOptions 2>$null
    if ($LASTEXITCODE -ne 0) {
        throw 'MySQL foundation step failed. Verify the target, schema and account permissions.'
    }
    $result
}

if ((Invoke-FoundationSql 'SELECT DATABASE();') -cne $Database) {
    throw 'Selected database does not match the requested target.'
}
$email = $AdminEmail.ToLowerInvariant()
$role = Invoke-FoundationSql "SELECT role FROM tbl_users WHERE email = '$email';"
if ($role -and $role -ne 'ADMIN') {
    throw 'The requested email already belongs to a non-admin account.'
}
$adminCount = [int](Invoke-FoundationSql "SELECT COUNT(*) FROM tbl_users WHERE role = 'ADMIN';")

$insertAdmin = ''
$buffer = [IntPtr]::Zero
try {
    if ($adminCount -eq 0) {
        if (!$AdminHash) { $AdminHash = Read-Host 'BCrypt hash for the first Admin' -AsSecureString }
        $buffer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($AdminHash)
        $hash = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($buffer)
        if ($hash -cnotmatch '^\$2[aby]\$(0[4-9]|[12][0-9]|3[01])\$[./A-Za-z0-9]{53}$') {
            throw 'A valid BCrypt hash is required.'
        }
        $insertAdmin = @"
INSERT INTO tbl_users (email, password_hash, role, status)
SELECT '$email', '$hash', 'ADMIN', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM tbl_users WHERE role = 'ADMIN');
"@
    }

    # Natural-key uniqueness avoids duplicates without updating operator-managed data.
    $sql = @"
START TRANSACTION;
INSERT IGNORE INTO tbl_categories (name) VALUES
    ('Phục vụ & F&B'), ('Gia sư & Trợ giảng'), ('Bán hàng & Thu ngân'), ('Sự kiện & PG/PB'),
    ('Thiết kế & Sáng tạo nội dung'), ('Công nghệ thông tin & Lập trình'),
    ('Hành chính & Nhập liệu'), ('Giao hàng & Kho vận');
INSERT IGNORE INTO tbl_locations (city, district) VALUES
    ('TP. Hồ Chí Minh', 'Quận 1'), ('TP. Hồ Chí Minh', 'Quận 3'), ('TP. Hồ Chí Minh', 'Quận 7'),
    ('TP. Hồ Chí Minh', 'Quận 10'), ('TP. Hồ Chí Minh', 'Quận Bình Thạnh'),
    ('TP. Hồ Chí Minh', 'Quận Gò Vấp'), ('TP. Hồ Chí Minh', 'Quận Phú Nhuận'),
    ('TP. Hồ Chí Minh', 'Quận Tân Bình'), ('TP. Hồ Chí Minh', 'TP. Thủ Đức'), ('TP. Hồ Chí Minh', 'Quận 5');
$insertAdmin
COMMIT;
"@
    Invoke-FoundationSql $sql | Out-Null
} finally {
    if ($buffer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($buffer) }
    $hash = $null
    $insertAdmin = $null
    $sql = $null
}

Write-Output "Foundation initialization completed for $Database."
