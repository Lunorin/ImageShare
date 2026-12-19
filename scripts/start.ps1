# ImageShare 一键启动脚本（Windows）
# 使用方式：双击项目根目录的 start.bat
# 数据库连接信息从 application.yml 或 SPRING_DATASOURCE_* 环境变量读取；
# 本脚本不会读取或输出 application-local.yml 中的 OSS 密钥。
param(
    [switch]$CheckOnly,
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
try {
    [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
    $OutputEncoding = New-Object System.Text.UTF8Encoding($false)
} catch {
}

function Write-Info {
    param([string]$Message)
    Write-Host "[ImageShare] $Message" -ForegroundColor Cyan
}

function Write-Ok {
    param([string]$Message)
    Write-Host "[OK] $Message" -ForegroundColor Green
}

function Write-Tip {
    param([string]$Message)
    Write-Host "[提示] $Message" -ForegroundColor Yellow
}

function Fail {
    param([string]$Message)
    Write-Host "[错误] $Message" -ForegroundColor Red
    exit 1
}

function Get-CommandPath {
    param([string]$Name)
    $command = Get-Command $Name -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($null -eq $command) {
        return $null
    }
    return $command.Source
}

function Invoke-ExternalCommand {
    param(
        [string]$FilePath,
        [string[]]$Arguments = @(),
        [string]$WorkingDirectory = $null
    )
    $previousEap = $ErrorActionPreference
    $pushedDirectory = $false
    $output = ''
    $exitCode = 1
    try {
        if ($WorkingDirectory) {
            Push-Location -LiteralPath $WorkingDirectory
            $pushedDirectory = $true
        }
        $ErrorActionPreference = 'Continue'
        $output = (& $FilePath @Arguments 2>&1 | Out-String)
        $exitCode = $LASTEXITCODE
    } catch {
        $output = $_.Exception.Message
        $exitCode = 1
    } finally {
        $ErrorActionPreference = $previousEap
        if ($pushedDirectory) {
            Pop-Location
        }
    }
    return [pscustomobject]@{
        Output = $output
        ExitCode = $exitCode
    }
}

$rootDir = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $rootDir 'ImageShareBackend\ImageShare'
$frontendDir = Join-Path $rootDir 'ImageShareFrontend'
$backendPom = Join-Path $backendDir 'pom.xml'
$frontendPackage = Join-Path $frontendDir 'package.json'
$appYaml = Join-Path $backendDir 'src\main\resources\application.yml'
$initSql = Join-Path $rootDir 'ImageShareDB\init.sql'

if (-not (Test-Path -LiteralPath $backendPom)) {
    Fail "未找到后端项目，请确认脚本位于 ImageShare 项目根目录的 scripts 文件夹中。"
}
if (-not (Test-Path -LiteralPath $frontendPackage)) {
    Fail "未找到前端项目，请确认 ImageShareFrontend 目录存在。"
}

Write-Info "项目目录：$rootDir"

# ---------------------------------------------------------------------------
# 环境检查
# ---------------------------------------------------------------------------
Write-Info "检查 Java 环境..."
$javaPath = Get-CommandPath 'java.exe'
if (-not $javaPath) {
    Fail "未找到 Java。请安装 JDK 17 或更高版本，并配置 JAVA_HOME 和 PATH。"
}
$javaResult = Invoke-ExternalCommand -FilePath $javaPath -Arguments @('-version')
$javaVersionText = $javaResult.Output
if ($javaResult.ExitCode -ne 0 -or $javaVersionText -notmatch 'version "(\d+)') {
    Fail "无法识别 Java 版本。请安装 JDK 17 或更高版本。"
}
$javaMajor = [int]$Matches[1]
if ($javaMajor -lt 17) {
    Fail "当前 Java 版本为 $javaMajor，需要 JDK 17 或更高版本。"
}
Write-Ok "Java $javaMajor"

Write-Info "检查 Node.js 和 npm 环境..."
$nodePath = Get-CommandPath 'node.exe'
if (-not $nodePath) {
    Fail "未找到 Node.js。请安装 Node.js 18+，建议使用 20+。"
}
$nodeVersion = (& $nodePath -v 2>$null).Trim()
if ($nodeVersion -notmatch '^v(\d+)') {
    Fail "无法识别 Node.js 版本，需要 Node.js 18+。"
}
$nodeMajor = [int]$Matches[1]
if ($nodeMajor -lt 18) {
    Fail "当前 Node.js 版本为 $nodeVersion，需要 18+。"
}
$npmPath = Get-CommandPath 'npm.cmd'
if (-not $npmPath) {
    Fail "未找到 npm。请重新安装 Node.js 并确保 npm 在 PATH 中。"
}
Write-Ok "Node.js $nodeVersion"

Write-Info "检查 Maven..."
$mvnwPath = Join-Path $backendDir 'mvnw.cmd'
$mvnwProps = Join-Path $backendDir '.mvn\wrapper\maven-wrapper.properties'
if ((Test-Path -LiteralPath $mvnwPath) -and (Test-Path -LiteralPath $mvnwProps)) {
    Write-Info "使用项目自带的 Maven Wrapper（首次运行可能需要下载 Maven，请稍候）..."
    $mvnResult = Invoke-ExternalCommand -FilePath $mvnwPath -Arguments @('-v') -WorkingDirectory $backendDir
    if ($mvnResult.ExitCode -ne 0) {
        $mvnResult.Output | Write-Host
        Fail "Maven Wrapper 启动失败。请检查网络，或安装 Maven 3.8+ 后重试。"
    }
    $mvnLaunch = 'call mvnw.cmd'
    Write-Ok "Maven Wrapper 可用"
} else {
    $mvnPath = Get-CommandPath 'mvn.cmd'
    if (-not $mvnPath) {
        Fail "未找到 Maven。请安装 Maven 3.8+ 并加入 PATH，或者保留项目中的 mvnw.cmd 与 .mvn/wrapper 文件。"
    }
    $mvnLaunch = 'call mvn'
    Write-Tip "未找到 Maven Wrapper，将使用系统 Maven。"
    Write-Ok "系统 Maven 可用"
}

# ---------------------------------------------------------------------------
# 读取数据源配置（只读取数据库地址、用户名和密码，不读取或输出 OSS 密钥）
# ---------------------------------------------------------------------------
function Read-YamlScalar {
    param([string]$Value)
    $v = $Value.Trim()
    if ($v.Length -ge 2) {
        $first = $v.Substring(0, 1)
        $last = $v.Substring($v.Length - 1, 1)
        if (($first -eq '"' -and $last -eq '"') -or ($first -eq "'" -and $last -eq "'")) {
            return $v.Substring(1, $v.Length - 2)
        }
    }
    return $v
}

function Read-DatasourceConfig {
    param([string]$YamlPath)
    $result = @{ Url = $null; User = $null; Password = $null }
    if (-not (Test-Path -LiteralPath $YamlPath)) {
        return $result
    }
    $text = Get-Content -LiteralPath $YamlPath -Raw -Encoding UTF8
    $urlMatch = [regex]::Match($text, '(?m)^[ \t]*url:[ \t]*(jdbc:mysql://[^\r\n#]+)')
    $userMatch = [regex]::Match($text, '(?m)^[ \t]*username:[ \t]*([^\r\n#]+)')
    $passwordMatch = [regex]::Match($text, '(?m)^[ \t]*password:[ \t]*([^\r\n#]*)')
    if ($urlMatch.Success) {
        $result.Url = Read-YamlScalar $urlMatch.Groups[1].Value
    }
    if ($userMatch.Success) {
        $result.User = Read-YamlScalar $userMatch.Groups[1].Value
    }
    if ($passwordMatch.Success) {
        $result.Password = Read-YamlScalar $passwordMatch.Groups[1].Value
    }
    return $result
}

function Find-MySqlClient {
    $command = Get-CommandPath 'mysql.exe'
    if ($command) {
        return $command
    }
    $patterns = @()
    if ($env:ProgramFiles) {
        $patterns += (Join-Path $env:ProgramFiles 'MySQL\MySQL Server *\bin\mysql.exe')
        $patterns += (Join-Path $env:ProgramFiles 'MariaDB *\bin\mysql.exe')
    }
    $programFilesX86 = [Environment]::GetEnvironmentVariable('ProgramFiles(x86)')
    if ($programFilesX86) {
        $patterns += (Join-Path $programFilesX86 'MySQL\MySQL Server *\bin\mysql.exe')
    }
    $patterns += 'C:\xampp\mysql\bin\mysql.exe'
    $patterns += 'C:\wamp64\bin\mysql\mysql*\bin\mysql.exe'
    $patterns += 'C:\laragon\bin\mysql\mysql*\bin\mysql.exe'
    foreach ($pattern in $patterns) {
        $found = @(Get-ChildItem -Path $pattern -ErrorAction SilentlyContinue |
            Where-Object { -not $_.PSIsContainer } |
            Select-Object -First 1)
        if ($found.Count -gt 0) {
            return $found[0].FullName
        }
    }
    return $null
}

Write-Info "检查数据库..."
$db = Read-DatasourceConfig $appYaml
$dbUrl = $db.Url
$dbUser = $db.User
$dbPassword = $db.Password

if ($env:SPRING_DATASOURCE_URL) {
    $dbUrl = $env:SPRING_DATASOURCE_URL
}
if ($env:SPRING_DATASOURCE_USERNAME) {
    $dbUser = $env:SPRING_DATASOURCE_USERNAME
}
if ($null -ne $env:SPRING_DATASOURCE_PASSWORD) {
    $dbPassword = $env:SPRING_DATASOURCE_PASSWORD
}

if ([string]::IsNullOrWhiteSpace($dbUrl) -or [string]::IsNullOrWhiteSpace($dbUser)) {
    Write-Tip "未能在 application.yml 中读取数据源配置，跳过数据库自动初始化。请确认数据库已按 README 初始化。"
} else {
    $urlMatch = [regex]::Match($dbUrl, 'jdbc:mysql://([^/:?]+)(?::(\d+))?/([^?]+)')
    if (-not $urlMatch.Success) {
        Write-Tip "无法解析 JDBC 地址，跳过数据库自动初始化。请确认数据库已按 README 初始化。"
    } else {
        $dbHost = $urlMatch.Groups[1].Value
        if ($urlMatch.Groups[2].Success) {
            $dbPort = [int]$urlMatch.Groups[2].Value
        } else {
            $dbPort = 3306
        }
        $dbName = $urlMatch.Groups[3].Value
        if ($null -eq $dbPassword) {
            $dbPassword = ''
        }

        $mysqlClient = Find-MySqlClient
        if (-not $mysqlClient) {
            Write-Tip "未找到 mysql 命令行客户端，跳过数据库自动检查。首次运行请先在 MySQL 客户端执行 ImageShareDB/init.sql。"
        } else {
            $oldMysqlPwdExists = Test-Path Env:MYSQL_PWD
            $oldMysqlPwd = $env:MYSQL_PWD
            try {
                $env:MYSQL_PWD = $dbPassword
                $mysqlArgs = @(
                    "--host=$dbHost",
                    "--port=$dbPort",
                    "--user=$dbUser",
                    "--default-character-set=utf8mb4"
                )
                $tableQuery = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$dbName' AND table_name IN ('users','images','annotations','backup_records');"
                $countOutput = (& $mysqlClient @mysqlArgs '--batch' '--skip-column-names' "--execute=$tableQuery" 2>$null)
                if ($LASTEXITCODE -ne 0) {
                    throw "无法连接 MySQL。"
                }
                $tableCount = 0
                if ($countOutput) {
                    $firstCountLine = ($countOutput | Select-Object -First 1).ToString().Trim()
                    [void][int]::TryParse($firstCountLine, [ref]$tableCount)
                }
                if ($tableCount -lt 4) {
                    if ($dbName -ne 'image_share_annotate') {
                        throw "当前数据库名为 $dbName，与 init.sql 中的默认数据库 image_share_annotate 不一致。请先手动导入 ImageShareDB/init.sql（并把其中的数据库名改为 $dbName）后再运行。"
                    }
                    if (-not (Test-Path -LiteralPath $initSql)) {
                        throw "数据库缺少表，并且找不到初始化脚本：$initSql"
                    }
                    Write-Info "数据库缺少表，执行 ImageShareDB/init.sql 初始化..."
                    $tmpOut = [System.IO.Path]::GetTempFileName()
                    $tmpErr = [System.IO.Path]::GetTempFileName()
                    try {
                        $mysqlProcess = Start-Process -FilePath $mysqlClient -ArgumentList $mysqlArgs `
                            -RedirectStandardInput $initSql -RedirectStandardOutput $tmpOut `
                            -RedirectStandardError $tmpErr -NoNewWindow -Wait -PassThru
                        if ($mysqlProcess.ExitCode -ne 0) {
                            $errorText = ''
                            if (Test-Path -LiteralPath $tmpErr) {
                                $errorText = (Get-Content -LiteralPath $tmpErr -Raw -Encoding UTF8)
                            }
                            throw "执行 init.sql 失败：$errorText"
                        }
                    } finally {
                        Remove-Item -LiteralPath $tmpOut -Force -ErrorAction SilentlyContinue
                        Remove-Item -LiteralPath $tmpErr -Force -ErrorAction SilentlyContinue
                    }
                    $countOutput = (& $mysqlClient @mysqlArgs '--batch' '--skip-column-names' "--execute=$tableQuery" 2>$null)
                    $tableCount = 0
                    if ($countOutput) {
                        $firstCountLine = ($countOutput | Select-Object -First 1).ToString().Trim()
                        [void][int]::TryParse($firstCountLine, [ref]$tableCount)
                    }
                    if ($tableCount -lt 4) {
                        throw "init.sql 执行后仍未能找到全部数据表。"
                    }
                    Write-Ok "数据库已初始化（$dbName）"
                } else {
                    Write-Ok "数据库已就绪（$dbName）"
                }
            } catch {
                Fail "数据库检查失败：$($_.Exception.Message) 请确认 MySQL 已启动、数据库配置正确，并已执行 ImageShareDB/init.sql。"
            } finally {
                if ($oldMysqlPwdExists) {
                    $env:MYSQL_PWD = $oldMysqlPwd
                } else {
                    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
                }
            }
        }
    }
}

if ($CheckOnly) {
    Write-Ok "环境检查完成（未启动服务）。"
    exit 0
}

# ---------------------------------------------------------------------------
# 安装前端依赖
# ---------------------------------------------------------------------------
$nodeModules = Join-Path $frontendDir 'node_modules'
if (-not (Test-Path -LiteralPath $nodeModules)) {
    Write-Info "未找到前端依赖，开始执行 npm install（首次运行可能需要几分钟）..."
    $previousEap = $ErrorActionPreference
    Push-Location -LiteralPath $frontendDir
    try {
        $ErrorActionPreference = 'Continue'
        & $npmPath install --no-audit --no-fund
        $npmExitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previousEap
        Pop-Location
    }
    if ($npmExitCode -ne 0) {
        Fail "npm install 失败。请检查网络后，在 ImageShareFrontend 目录手动执行 npm install。"
    }
    Write-Ok "前端依赖安装完成"
} else {
    Write-Ok "前端依赖已存在"
}

# ---------------------------------------------------------------------------
# 端口检查与启动
# ---------------------------------------------------------------------------
function Test-PortOpen {
    param([int]$Port)
    try {
        # Use the OS listener table so IPv4/IPv6-only listeners are both detected.
        $listeners = [System.Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
        foreach ($listener in $listeners) {
            if ($listener.Port -eq $Port) {
                return $true
            }
        }
    } catch {
    }
    return $false
}

function Wait-ForPort {
    param(
        [int]$Port,
        [int]$TimeoutSeconds
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-PortOpen -Port $Port) {
            return $true
        }
        Start-Sleep -Seconds 1
    }
    return $false
}

$backendRunning = Test-PortOpen -Port 8080
if ($backendRunning) {
    Write-Tip "端口 8080 已在监听，跳过后端启动（可能已经在运行）。"
} else {
    Write-Info "启动后端服务（新窗口）..."
    $backendCommand = '/k "chcp 65001 >nul & title ImageShare Backend & ' + $mvnLaunch + ' spring-boot:run"'
    Start-Process -FilePath 'cmd.exe' -ArgumentList $backendCommand -WorkingDirectory $backendDir | Out-Null
}

$frontendRunning = Test-PortOpen -Port 5173
if ($frontendRunning) {
    Write-Tip "端口 5173 已在监听，跳过前端启动（可能已经在运行）。"
} else {
    Write-Info "启动前端开发服务器（新窗口）..."
    $frontendCommand = '/k "chcp 65001 >nul & title ImageShare Frontend & call npm run dev"'
    Start-Process -FilePath 'cmd.exe' -ArgumentList $frontendCommand -WorkingDirectory $frontendDir | Out-Null
}

Write-Info "等待后端端口 8080 就绪（最多 150 秒）..."
if (-not (Wait-ForPort -Port 8080 -TimeoutSeconds 150)) {
    Fail "后端未在预期时间内启动。请查看“ImageShare Backend”窗口中的日志；常见原因是数据库配置错误或 Maven 下载失败。"
}

$apiReady = $false
for ($i = 0; $i -lt 20; $i++) {
    try {
        $response = Invoke-WebRequest -Uri 'http://localhost:8080/api/public/images?page=1&size=1' -UseBasicParsing -TimeoutSec 5
        if ($response.StatusCode -eq 200) {
            $apiReady = $true
            break
        }
    } catch {
    }
    Start-Sleep -Seconds 1
}
if ($apiReady) {
    Write-Ok "后端接口检查通过：http://localhost:8080"
} else {
    Write-Tip "后端端口已就绪，但 /api/public/images 尚未返回 200。可能是数据库未初始化或表结构不一致，请查看后端窗口日志。"
}

Write-Info "等待前端端口 5173 就绪（最多 90 秒）..."
if (-not (Wait-ForPort -Port 5173 -TimeoutSeconds 90)) {
    Fail "前端开发服务器未在预期时间内启动。请查看“ImageShare Frontend”窗口中的日志。"
}
Write-Ok "前端已启动：http://localhost:5173"

if ($NoBrowser) {
    Write-Tip "已设置 -NoBrowser，跳过自动打开浏览器。请手动访问 http://localhost:5173。"
} else {
    try {
        Start-Process 'http://localhost:5173' | Out-Null
        Write-Ok "已在默认浏览器中打开前端页面。"
    } catch {
        Write-Tip "自动打开浏览器失败，请手动访问 http://localhost:5173。"
    }
}

Write-Ok "服务已启动。关闭对应的命令行窗口即可停止后端或前端服务。"
Write-Tip "演示账号见 README，登录时请选择与账户实际角色一致的角色。"
