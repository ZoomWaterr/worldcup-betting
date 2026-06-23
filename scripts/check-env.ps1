<# ============================================================
  World Cup Betting 环境检查脚本
  用途: 逐个检查微服务依赖的所有中间件是否已就绪
  用法: powershell -ExecutionPolicy Bypass -File .\scripts\check-env.ps1
  ============================================================ #>

$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  World Cup Betting - 环境检查" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$allOk = $true

# ----------------------------------------------------------
# 辅助函数：检测 TCP 端口是否监听
# ----------------------------------------------------------
function Test-Port {
    param([string]$HostAddr, [int]$Port, [int]$TimeoutMs = 2000)
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $result = $client.BeginConnect($HostAddr, $Port, $null, $null)
        if ($result.AsyncWaitHandle.WaitOne($TimeoutMs)) {
            $client.EndConnect($result)
            $client.Close()
            return $true
        } else {
            $client.Close()
            return $false
        }
    } catch {
        return $false
    }
}

# ----------------------------------------------------------
# 1. Java 11
# ----------------------------------------------------------
Write-Host "[1] Java 11 (java -version)" -ForegroundColor White
$javaOutput = & java -version 2>&1 | Out-String
if ($LASTEXITCODE -eq 0 -and $javaOutput -match 'version "(\d+)') {
    $ver = [int]$Matches[1]
    if ($ver -ge 11) {
        Write-Host "    ✅ 已就绪  (版本: $ver)" -ForegroundColor Green
    } else {
        Write-Host "    ❌ 版本过低 (当前: $ver, 要求: >=11)" -ForegroundColor Red
        Write-Host "    下载: https://adoptium.net/download/" -ForegroundColor DarkYellow
        $allOk = $false
    }
} else {
    Write-Host "    ❌ 未找到 Java" -ForegroundColor Red
    Write-Host "    下载: https://adoptium.net/download/  (选择 JDK 11)" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 2. Maven 3.6+
# ----------------------------------------------------------
Write-Host "[2] Maven 3.6+ (mvn -version)" -ForegroundColor White
$mvnOut = & mvn -version 2>&1 | Out-String
if ($LASTEXITCODE -eq 0 -and $mvnOut -match 'Apache Maven ([\d.]+)') {
    $mvnVer = $Matches[1]
    $major = [int]$mvnVer.Split('.')[0]
    $minor = [int]$mvnVer.Split('.')[1]
    if ($major -gt 3 -or ($major -eq 3 -and $minor -ge 6)) {
        Write-Host "    ✅ 已就绪  (版本: $mvnVer)" -ForegroundColor Green
    } else {
        Write-Host "    ❌ 版本过低 (当前: $mvnVer, 要求: >=3.6)" -ForegroundColor Red
        Write-Host "    下载: https://maven.apache.org/download.cgi" -ForegroundColor DarkYellow
        $allOk = $false
    }
} else {
    Write-Host "    ❌ 未找到 Maven" -ForegroundColor Red
    Write-Host "    下载: https://maven.apache.org/download.cgi" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 3. MySQL 8.0 (3306)
# ----------------------------------------------------------
Write-Host "[3] MySQL 8.0 (端口 3306)" -ForegroundColor White
if (Test-Port 'localhost' 3306) {
    Write-Host "    ✅ 已就绪  (端口 3306 监听中)" -ForegroundColor Green
} else {
    Write-Host "    ❌ 端口 3306 未监听" -ForegroundColor Red
    Write-Host "    下载: https://dev.mysql.com/downloads/mysql/8.0.html" -ForegroundColor DarkYellow
    Write-Host "    或使用 Docker: docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=123456 mysql:8.0" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 4. Redis (6379)
# ----------------------------------------------------------
Write-Host "[4] Redis (端口 6379)" -ForegroundColor White
if (Test-Port 'localhost' 6379) {
    Write-Host "    ✅ 已就绪  (端口 6379 监听中)" -ForegroundColor Green
} else {
    Write-Host "    ❌ 端口 6379 未监听" -ForegroundColor Red
    Write-Host "    下载: https://github.com/tporadowski/redis/releases (Windows)" -ForegroundColor DarkYellow
    Write-Host "    或使用 Docker: docker run -d --name redis -p 6379:6379 redis:7-alpine" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 5. RabbitMQ (5672 + 15672)
# ----------------------------------------------------------
Write-Host "[5] RabbitMQ (端口 5672 + 管理界面 15672)" -ForegroundColor White
$rb5672 = Test-Port 'localhost' 5672
$rb15672 = Test-Port 'localhost' 15672
if ($rb5672 -and $rb15672) {
    Write-Host "    ✅ 已就绪  (AMQP:5672 + 管理界面:15672 均监听)" -ForegroundColor Green
} elseif ($rb5672) {
    Write-Host "    ⚠️  AMQP 端口 5672 正常，但管理界面 15672 未监听 (请开启 rabbitmq_management 插件)" -ForegroundColor DarkYellow
    $allOk = $false
} else {
    Write-Host "    ❌ 端口 5672 未监听" -ForegroundColor Red
    Write-Host "    下载: https://www.rabbitmq.com/download.html" -ForegroundColor DarkYellow
    Write-Host "    或使用 Docker: docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 6. Nacos (8848)
# ----------------------------------------------------------
Write-Host "[6] Nacos (端口 8848)" -ForegroundColor White
if (Test-Port 'localhost' 8848) {
    Write-Host "    ✅ 已就绪  (端口 8848 监听中)" -ForegroundColor Green
} else {
    Write-Host "    ❌ 端口 8848 未监听" -ForegroundColor Red
    Write-Host "    下载: https://github.com/alibaba/nacos/releases  (选择 nacos-server-2.x.x.zip)" -ForegroundColor DarkYellow
    Write-Host "    或使用 Docker: docker run -d --name nacos -p 8848:8848 -e MODE=standalone nacos/nacos-server:v2.3.1" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 7. Zipkin (9411)
# ----------------------------------------------------------
Write-Host "[7] Zipkin (端口 9411)" -ForegroundColor White
if (Test-Port 'localhost' 9411) {
    Write-Host "    ✅ 已就绪  (端口 9411 监听中)" -ForegroundColor Green
} else {
    Write-Host "    ❌ 端口 9411 未监听" -ForegroundColor Red
    Write-Host "    下载: https://zipkin.io/pages/quickstart.html" -ForegroundColor DarkYellow
    Write-Host "    或使用 Docker: docker run -d --name zipkin -p 9411:9411 openzipkin/zipkin" -ForegroundColor DarkYellow
    $allOk = $false
}

# ----------------------------------------------------------
# 汇总
# ----------------------------------------------------------
Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
if ($allOk) {
    Write-Host "  ✅ 所有依赖已就绪，可以运行启动脚本！" -ForegroundColor Green
} else {
    Write-Host "  ❌ 存在未就绪的组件，请先安装上述缺失项" -ForegroundColor Red
}
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
