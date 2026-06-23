<# ============================================================
  World Cup Betting 一键启动脚本
  用途: 按依赖顺序启动全部微服务
  用法: powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1
  ============================================================ #>

$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

# ============================================================
# 可配置变量（按实际路径修改）
# ============================================================
$ProjectRoot    = "F:\Aweifuwu\worldcup-betting"   # 项目根目录
$NacosCmd       = "D:\nacos\bin\startup.cmd"       # Nacos 启动脚本路径
$NacosStartArgs = "-m standalone"                   # Nacos 启动参数（单机模式）
$ZipkinJar      = "D:\zipkin\zipkin-server.jar"     # Zipkin JAR 包路径
$MvnPath        = "mvn"                             # Maven 可执行文件（若不在 PATH 则写完整路径）

# 各服务端口
$PortNacos      = 8848
$PortZipkin     = 9411
$PortUser       = 8001
$PortMatch      = 8002
$PortGateway    = 9000

# 轮询等待参数
$NacosWaitSec   = 30   # Nacos 最多等 30 秒
$AppWaitSec     = 60   # 业务服务最多等 60 秒

# ============================================================
# 辅助函数
# ============================================================

# 检测 TCP 端口是否监听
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

# 轮询端口直到就绪，超时返回 $false
function Wait-Port {
    param([string]$ServiceName, [int]$Port, [int]$MaxWaitSec)
    Write-Host "  ⏳ 等待 $ServiceName 就绪 (端口 $Port) ..." -ForegroundColor DarkYellow -NoNewline
    $elapsed = 0
    do {
        if (Test-Port 'localhost' $Port) {
            Write-Host " ✅" -ForegroundColor Green
            return $true
        }
        Start-Sleep -Seconds 1
        $elapsed++
        Write-Host "." -NoNewline
    } while ($elapsed -lt $MaxWaitSec)
    Write-Host " ❌ 超时" -ForegroundColor Red
    return $false
}

# 在新窗口中启动 Maven 微服务
function Start-ServiceInNewWindow {
    param([string]$ServiceName, [string]$ModuleName, [int]$Port)
    $title = "$ServiceName ($ModuleName)"
    # 构建在新窗口中执行的命令：先 cd 到项目根目录，再 mvn spring-boot:run
    $cmd = "cd /d `"$ProjectRoot`" && $MvnPath spring-boot:run -pl $ModuleName 2>&1 | Write-Host"
    Write-Host "  🚀 启动 $ServiceName (模块: $ModuleName, 端口: $Port) 在新窗口中..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Write-Host '=== $title ===' -ForegroundColor Yellow; $cmd" -WindowStyle Normal
}

# 打印分隔线
function Write-Separator {
    Write-Host ("-" * 55) -ForegroundColor DarkGray
}

# ============================================================
# 主流程
# ============================================================

Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  World Cup Betting 微服务一键启动" -ForegroundColor Yellow
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

# ---- 第 0 步：切换到项目根目录 ----
Set-Location $ProjectRoot
Write-Host "[目录] $ProjectRoot" -ForegroundColor DarkGray
Write-Separator

# ---- 第 1 步：检查基础设施 ----
Write-Host "[①] 检查基础设施 (MySQL / Redis / RabbitMQ)" -ForegroundColor White
Write-Host "  这三个组件需手动启动，脚本仅检查它们是否已在运行..." -ForegroundColor DarkGray

$infraOk = $true

if (Test-Port 'localhost' 3306) {
    Write-Host "    ✅ MySQL      端口 3306 已就绪" -ForegroundColor Green
} else {
    Write-Host "    ❌ MySQL      端口 3306 未监听 —— 请先启动 MySQL！" -ForegroundColor Red
    $infraOk = $false
}

if (Test-Port 'localhost' 6379) {
    Write-Host "    ✅ Redis      端口 6379 已就绪" -ForegroundColor Green
} else {
    Write-Host "    ❌ Redis      端口 6379 未监听 —— 请先启动 Redis！" -ForegroundColor Red
    $infraOk = $false
}

if ((Test-Port 'localhost' 5672) -and (Test-Port 'localhost' 15672)) {
    Write-Host "    ✅ RabbitMQ   端口 5672 + 15672 已就绪" -ForegroundColor Green
} elseif (Test-Port 'localhost' 5672) {
    Write-Host "    ⚠️  RabbitMQ   端口 5672 正常，但管理界面 15672 未开启" -ForegroundColor DarkYellow
} else {
    Write-Host "    ❌ RabbitMQ   端口 5672 未监听 —— 请先启动 RabbitMQ！" -ForegroundColor Red
    $infraOk = $false
}

if (-not $infraOk) {
    Write-Host ""
    Write-Host "❌ 基础设施未就绪，请先启动 MySQL / Redis / RabbitMQ 后重试。" -ForegroundColor Red
    Write-Host "   Docker 快速启动: docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=123456 mysql:8.0" -ForegroundColor DarkGray
    Write-Host "   Docker 快速启动: docker run -d --name redis -p 6379:6379 redis:7-alpine" -ForegroundColor DarkGray
    Write-Host "   Docker 快速启动: docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management" -ForegroundColor DarkGray
    exit 1
}

Write-Separator

# ---- 第 2 步：启动 Nacos ----
Write-Host "[②] 启动 Nacos" -ForegroundColor White

if (Test-Port 'localhost' $PortNacos) {
    Write-Host "    ✅ Nacos 已在运行 (端口 $PortNacos)" -ForegroundColor Green
} else {
    Write-Host "  执行: $NacosCmd $NacosStartArgs" -ForegroundColor DarkGray
    Start-Process $NacosCmd -ArgumentList $NacosStartArgs -WindowStyle Minimized
    if (-not (Wait-Port 'Nacos' $PortNacos $NacosWaitSec)) {
        Write-Host "❌ Nacos 启动超时，请检查路径是否正确: $NacosCmd" -ForegroundColor Red
        Write-Host "   下载地址: https://github.com/alibaba/nacos/releases" -ForegroundColor DarkGray
        exit 1
    }
    Write-Host "    ✅ Nacos 启动成功 (http://localhost:$PortNacos/nacos)" -ForegroundColor Green
}

Write-Separator

# ---- 第 3 步：启动 Zipkin ----
Write-Host "[③] 启动 Zipkin" -ForegroundColor White

if (Test-Port 'localhost' $PortZipkin) {
    Write-Host "    ✅ Zipkin 已在运行 (端口 $PortZipkin)" -ForegroundColor Green
} else {
    if (-not (Test-Path $ZipkinJar)) {
        Write-Host "    ❌ 找不到 Zipkin JAR: $ZipkinJar" -ForegroundColor Red
        Write-Host "    下载: curl -sSL https://zipkin.io/quickstart.sh | bash -s  (或直接下载 zipkin-server.jar)" -ForegroundColor DarkGray
        exit 1
    }
    Write-Host "  执行: java -jar $ZipkinJar" -ForegroundColor DarkGray
    Start-Process java -ArgumentList "-jar", "`"$ZipkinJar`"" -WindowStyle Minimized
    if (-not (Wait-Port 'Zipkin' $PortZipkin $NacosWaitSec)) {
        Write-Host "❌ Zipkin 启动超时，请检查 JAR 文件是否正常" -ForegroundColor Red
        exit 1
    }
    Write-Host "    ✅ Zipkin 启动成功 (http://localhost:$PortZipkin)" -ForegroundColor Green
}

Write-Separator

# ---- 第 4 步：提示确认 Nacos 配置 ----
Write-Host "[④] Nacos 配置确认" -ForegroundColor White
Write-Host "    ⚠️  请打开浏览器访问 http://localhost:8848/nacos" -ForegroundColor Yellow
Write-Host "    在 Nacos 控制台中确认以下三个配置文件已创建 (在 DEFAULT_GROUP 下):" -ForegroundColor White
Write-Host "      1. user-service-dev.yaml" -ForegroundColor DarkCyan
Write-Host "      2. match-service.yaml" -ForegroundColor DarkCyan
Write-Host "      3. gateway.yaml" -ForegroundColor DarkCyan
Write-Host "    详细说明请参考: docs\nacos-config-guide.md" -ForegroundColor DarkGray
Write-Host ""

do {
    $confirm = Read-Host "    确认已上传三个配置文件？(y/n)"
} while ($confirm -notmatch '^(y|n|yes|no)$')

if ($confirm -match '^(n|no)$') {
    Write-Host "⚠️  请先完成 Nacos 配置上传后再运行本脚本。" -ForegroundColor Yellow
    exit 0
}

Write-Separator

# ---- 第 5 步：启动 user-service (8001) ----
Write-Host "[⑤] 启动 user-service (端口 $PortUser)" -ForegroundColor White
Start-ServiceInNewWindow -ServiceName "user-service" -ModuleName "user-service" -Port $PortUser
if (-not (Wait-Port 'user-service' $PortUser $AppWaitSec)) {
    Write-Host "❌ user-service 启动超时 (端口 $PortUser 未监听)" -ForegroundColor Red
    Write-Host "   请检查该窗口的报错信息，常见原因：" -ForegroundColor DarkYellow
    Write-Host "   - Nacos 配置未上传 (user-service-dev.yaml)" -ForegroundColor DarkGray
    Write-Host "   - MySQL user_db 数据库未创建 (执行 init.sql)" -ForegroundColor DarkGray
    exit 1
}
Write-Host "    ✅ user-service 启动成功 (http://localhost:$PortUser)" -ForegroundColor Green

Write-Separator

# ---- 第 6 步：启动 match-service (8002) ----
Write-Host "[⑥] 启动 match-service (端口 $PortMatch)" -ForegroundColor White
Start-ServiceInNewWindow -ServiceName "match-service" -ModuleName "match-service" -Port $PortMatch
if (-not (Wait-Port 'match-service' $PortMatch $AppWaitSec)) {
    Write-Host "❌ match-service 启动超时 (端口 $PortMatch 未监听)" -ForegroundColor Red
    Write-Host "   请检查该窗口的报错信息，常见原因：" -ForegroundColor DarkYellow
    Write-Host "   - Nacos 配置未上传 (match-service.yaml)" -ForegroundColor DarkGray
    Write-Host "   - MySQL match_db 数据库未创建 (执行 init.sql)" -ForegroundColor DarkGray
    Write-Host "   - RabbitMQ 未连接" -ForegroundColor DarkGray
    exit 1
}
Write-Host "    ✅ match-service 启动成功 (http://localhost:$PortMatch)" -ForegroundColor Green

Write-Separator

# ---- 第 7 步：启动 gateway (9000) ----
Write-Host "[⑦] 启动 gateway (端口 $PortGateway)" -ForegroundColor White
Start-ServiceInNewWindow -ServiceName "gateway" -ModuleName "gateway" -Port $PortGateway
if (-not (Wait-Port 'gateway' $PortGateway $AppWaitSec)) {
    Write-Host "❌ gateway 启动超时 (端口 $PortGateway 未监听)" -ForegroundColor Red
    Write-Host "   请检查该窗口的报错信息，常见原因：" -ForegroundColor DarkYellow
    Write-Host "   - Nacos 配置未上传 (gateway.yaml)" -ForegroundColor DarkGray
    Write-Host "   - user-service / match-service 未注册到 Nacos" -ForegroundColor DarkGray
    exit 1
}
Write-Host "    ✅ gateway 启动成功 (http://localhost:$PortGateway)" -ForegroundColor Green

# ---- 全部就绪 ----
Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  ✅  全部服务启动成功！" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host ""
Write-Host "  各服务地址:" -ForegroundColor White
Write-Host "    Nacos    http://localhost:$PortNacos/nacos" -ForegroundColor DarkCyan
Write-Host "    Zipkin   http://localhost:$PortZipkin" -ForegroundColor DarkCyan
Write-Host "    Gateway  http://localhost:$PortGateway" -ForegroundColor DarkCyan
Write-Host "    user-service   内部端口 $PortUser (通过 Gateway /user/** 访问)" -ForegroundColor DarkGray
Write-Host "    match-service  内部端口 $PortMatch (通过 Gateway /match/** 和 /bet/** 访问)" -ForegroundColor DarkGray
Write-Host ""
Write-Host "  下一步: 运行验收脚本" -ForegroundColor Yellow
Write-Host "    powershell -ExecutionPolicy Bypass -File .\scripts\run-api-acceptance.ps1" -ForegroundColor White
Write-Host ""

# ---- 可选：打开关键页面 ----
$openBrowser = Read-Host "  是否在浏览器中打开 Nacos 和 Zipkin？(y/n)"
if ($openBrowser -match '^(y|yes)$') {
    Start-Process "http://localhost:$PortNacos/nacos"
    Start-Process "http://localhost:$PortZipkin"
}
Write-Host ""
