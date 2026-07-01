param(
    [switch]$SkipBuild,
    [switch]$NoBrowser
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$RuntimeDir = Join-Path $ProjectRoot ".runtime"
$LogsDir = Join-Path $RuntimeDir "logs"
$NacosConfigDir = Join-Path $ProjectRoot "nacos-config"

# ========================================
# Auto-detect JDK
# ========================================
function Find-JavaHome {
    if ($env:JAVA_HOME) {
        $candidate = "$env:JAVA_HOME\bin\java.exe"
        if (Test-Path $candidate) { return $env:JAVA_HOME }
    }

    # check PATH
    $javaInPath = Get-Command "java.exe" -ErrorAction SilentlyContinue
    if ($javaInPath) {
        $full = $javaInPath.Source
        if ($full -match '^(.*)\\bin\\java\.exe$') { return $Matches[1] }
        return Split-Path -Parent (Split-Path -Parent $full)
    }

    # scan common install locations
    foreach ($base in @("$env:ProgramFiles\Java", "${env:ProgramFiles(x86)}\Java",
                        "$env:ProgramFiles\Eclipse Adoptium", "${env:ProgramFiles(x86)}\Eclipse Adoptium")) {
        if (Test-Path $base) {
            $latest = Get-ChildItem $base -Directory -Filter "jdk*" -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending | Select-Object -First 1
            if ($latest) { return $latest.FullName }
            $latest = Get-ChildItem $base -Directory -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending | Select-Object -First 1
            if ($latest) { return $latest.FullName }
        }
    }

    throw @"

JDK not found. Please install JDK 11+ or set JAVA_HOME.

Download: https://adoptium.net
After install, run: setx JAVA_HOME "C:\path\to\jdk"
"@
}

# ========================================
# Auto-detect Maven
# ========================================
function Find-MavenCmd {
    # check PATH first
    $mvn = Get-Command "mvn.cmd" -ErrorAction SilentlyContinue
    if (-not $mvn) { $mvn = Get-Command "mvn" -ErrorAction SilentlyContinue }
    if ($mvn) { return $mvn.Source }

    if ($env:MAVEN_HOME) {
        $candidate = "$env:MAVEN_HOME\bin\mvn.cmd"
        if (Test-Path $candidate) { return $candidate }
    }
    if ($env:M2_HOME) {
        $candidate = "$env:M2_HOME\bin\mvn.cmd"
        if (Test-Path $candidate) { return $candidate }
    }

    # scan common install locations
    foreach ($base in @("$env:ProgramFiles", "${env:ProgramFiles(x86)}")) {
        $found = Get-ChildItem $base -Directory -Filter "apache-maven*" -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending | Select-Object -First 1
        if ($found) {
            $candidate = "$($found.FullName)\bin\mvn.cmd"
            if (Test-Path $candidate) { return $candidate }
        }
    }

    throw @"

Maven not found. Please install Maven 3.6+ or set MAVEN_HOME.

Download: https://maven.apache.org
After install, run: setx MAVEN_HOME "C:\path\to\maven"
"@
}

$JavaHome = Find-JavaHome
$MavenCmd = Find-MavenCmd
$MavenDir = Split-Path -Parent $MavenCmd
$ErlangHome = Join-Path $RuntimeDir "erlang-27.3.4.13"
$RabbitServer = Join-Path $RuntimeDir "rabbitmq-4.3.2\rabbitmq_server-4.3.2\sbin\rabbitmq-server.bat"
$NacosStartup = Join-Path $RuntimeDir "nacos-2.3.1\nacos\bin\startup.cmd"
$ZipkinJar = Join-Path $RuntimeDir "downloads\zipkin-server-3.4.4-exec.jar"

$Ports = @{
    MySQL = 3306
    Redis = 6379
    RabbitMQ = @(5672, 15672)
    Nacos = 8848
    Zipkin = 9411
    UserService = 8001
    MatchService = 8002
    Gateway = 9000
    Frontend = 5176
}

New-Item -ItemType Directory -Path $LogsDir -Force | Out-Null

$env:JAVA_HOME = $JavaHome
$env:Path = "$JavaHome\bin;$MavenDir;$env:Path"

function Write-Step {
    param([string]$Message)
    Write-Host ""
    Write-Host "== $Message ==" -ForegroundColor Cyan
}

function Write-Ok {
    param([string]$Message)
    Write-Host "[OK] $Message" -ForegroundColor Green
}

function Write-Warn {
    param([string]$Message)
    Write-Host "[WARN] $Message" -ForegroundColor Yellow
}

function Require-Path {
    param([string]$Path, [string]$Name)
    if (-not (Test-Path -LiteralPath $Path)) {
        throw "$Name not found: $Path"
    }
}

function Test-Port {
    param([string]$HostName, [int]$Port, [int]$TimeoutMs = 1000)
    $client = $null
    try {
        $client = [System.Net.Sockets.TcpClient]::new()
        $result = $client.BeginConnect($HostName, $Port, $null, $null)
        if ($result.AsyncWaitHandle.WaitOne($TimeoutMs)) {
            $client.EndConnect($result)
            return $true
        }
        return $false
    } catch {
        return $false
    } finally {
        if ($client) {
            $client.Close()
        }
    }
}

function Wait-Ports {
    param([string]$Name, [int[]]$PortList, [int]$MaxWaitSec = 60)

    $elapsed = 0
    Write-Host "Waiting for $Name ($($PortList -join ', '))" -NoNewline
    while ($elapsed -lt $MaxWaitSec) {
        $missing = @($PortList | Where-Object { -not (Test-Port "localhost" $_) })
        if ($missing.Count -eq 0) {
            Write-Host ""
            Write-Ok "$Name is ready"
            return
        }
        Start-Sleep -Seconds 1
        $elapsed += 1
        Write-Host "." -NoNewline
    }
    Write-Host ""
    throw "$Name did not become ready. Missing ports: $($missing -join ', ')"
}

function Get-PortProcessId {
    param([int]$Port)

    $connection = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($connection) {
        return [int]$connection.OwningProcess
    }
    return $null
}

function Stop-ListeningPort {
    param([string]$Name, [int]$Port)

    $pidOnPort = Get-PortProcessId $Port
    if (-not $pidOnPort) {
        return
    }

    Write-Warn "Restarting $Name on port $Port (PID $pidOnPort)"
    Stop-Process -Id $pidOnPort -Force
    $elapsed = 0
    while ((Test-Port "localhost" $Port) -and $elapsed -lt 15) {
        Start-Sleep -Seconds 1
        $elapsed += 1
    }
    if (Test-Port "localhost" $Port) {
        throw "$Name on port $Port did not stop"
    }
}

function Test-FrontendWorldcupProxy {
    try {
        $response = Invoke-WebRequest `
            -Uri "http://localhost:$($Ports.Frontend)/worldcup/overview" `
            -UseBasicParsing `
            -TimeoutSec 8
        $content = "$($response.Content)".TrimStart()
        return $response.StatusCode -eq 200 -and $content.StartsWith("{")
    } catch {
        return $false
    }
}

function Ensure-ServicePort {
    param([string]$Name, [int]$Port, [string[]]$ServiceNames)

    if (Test-Port "localhost" $Port) {
        Write-Ok "$Name is already listening on $Port"
        return
    }

    foreach ($serviceName in $ServiceNames) {
        $service = Get-Service -Name $serviceName -ErrorAction SilentlyContinue
        if ($service) {
            if ($service.Status -ne "Running") {
                Write-Host "Starting Windows service $($service.Name)..."
                Start-Service -Name $service.Name
            }
            Wait-Ports $Name @($Port) 45
            return
        }
    }

    throw "$Name is not listening on $Port, and no matching Windows service was found: $($ServiceNames -join ', ')"
}

function Start-CmdProcess {
    param(
        [string]$Name,
        [string]$FilePath,
        [string[]]$ArgumentList,
        [string]$WorkingDirectory,
        [string]$OutLog,
        [string]$ErrLog
    )

    Remove-Item -LiteralPath $OutLog, $ErrLog -Force -ErrorAction SilentlyContinue
    Write-Host "Starting $Name..."
    $startArgs = @{
        FilePath               = $FilePath
        WorkingDirectory       = $WorkingDirectory
        WindowStyle            = 'Hidden'
        RedirectStandardOutput = $OutLog
        RedirectStandardError  = $ErrLog
        PassThru               = $true
    }
    if ($ArgumentList -and $ArgumentList.Count -gt 0) {
        $startArgs.ArgumentList = $ArgumentList
    }
    Start-Process @startArgs | Out-Null
}

function Start-PowerShellCommand {
    param(
        [string]$Name,
        [string]$Command,
        [string]$WorkingDirectory
    )

    $encoded = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($Command))
    Write-Host "Starting $Name..."
    return Start-Process -FilePath "powershell.exe" `
        -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $encoded) `
        -WorkingDirectory $WorkingDirectory `
        -WindowStyle Hidden `
        -PassThru
}

function Start-RabbitMQ {
    if ((Test-Port "localhost" 5672) -and (Test-Port "localhost" 15672)) {
        Write-Ok "RabbitMQ is already listening on 5672 and 15672"
        return
    }

    Require-Path $ErlangHome "Erlang runtime"
    Require-Path $RabbitServer "RabbitMQ server"

    $env:ERLANG_HOME = $ErlangHome
    $env:RABBITMQ_BASE = Join-Path $RuntimeDir "rabbitmq-base"
    $env:Path = "$ErlangHome\bin;$env:Path"

    Start-CmdProcess `
        -Name "RabbitMQ" `
        -FilePath $RabbitServer `
        -ArgumentList @() `
        -WorkingDirectory (Split-Path -Parent $RabbitServer) `
        -OutLog (Join-Path $LogsDir "rabbitmq.out.log") `
        -ErrLog (Join-Path $LogsDir "rabbitmq.err.log")

    Wait-Ports "RabbitMQ" $Ports.RabbitMQ 90
}

function Start-Nacos {
    if (Test-Port "localhost" $Ports.Nacos) {
        Write-Ok "Nacos is already listening on $($Ports.Nacos)"
        return
    }

    Require-Path $NacosStartup "Nacos startup script"

    Start-CmdProcess `
        -Name "Nacos" `
        -FilePath $NacosStartup `
        -ArgumentList @("-m", "standalone") `
        -WorkingDirectory (Split-Path -Parent $NacosStartup) `
        -OutLog (Join-Path $LogsDir "nacos.out.log") `
        -ErrLog (Join-Path $LogsDir "nacos.err.log")

    Wait-Ports "Nacos" @($Ports.Nacos) 120
}

function Start-Zipkin {
    if (Test-Port "localhost" $Ports.Zipkin) {
        Write-Ok "Zipkin is already listening on $($Ports.Zipkin)"
        return
    }

    Require-Path $ZipkinJar "Zipkin jar"

    Start-CmdProcess `
        -Name "Zipkin" `
        -FilePath (Join-Path $JavaHome "bin\java.exe") `
        -ArgumentList @("-jar", $ZipkinJar) `
        -WorkingDirectory $RuntimeDir `
        -OutLog (Join-Path $LogsDir "zipkin.out.log") `
        -ErrLog (Join-Path $LogsDir "zipkin.err.log")

    Wait-Ports "Zipkin" @($Ports.Zipkin) 90
}

function Publish-NacosConfig {
    param([string]$DataId, [string]$FileName, [string]$Type)

    $path = Join-Path $NacosConfigDir $FileName
    Require-Path $path "Nacos config file"

    $content = Get-Content -LiteralPath $path -Encoding UTF8 -Raw
    $result = Invoke-RestMethod `
        -Method Post `
        -Uri "http://localhost:$($Ports.Nacos)/nacos/v1/cs/configs" `
        -ContentType "application/x-www-form-urlencoded" `
        -Body @{
            dataId = $DataId
            group = "DEFAULT_GROUP"
            content = $content
            type = $Type
        } `
        -TimeoutSec 20

    if ($result -ne $true -and "$result" -ne "true") {
        throw "Nacos rejected config $DataId. Response: $result"
    }
    Write-Ok "Published Nacos config: $DataId"
}

function Build-Project {
    if ($SkipBuild) {
        Write-Warn "Skipping Maven build because -SkipBuild was supplied"
        return
    }

    Require-Path $JavaHome "JDK"
    Require-Path $MavenCmd "Maven"

    $log = Join-Path $LogsDir "maven-install.log"
    Remove-Item -LiteralPath $log -Force -ErrorAction SilentlyContinue

    Write-Host "Running Maven build. Log: $log"
    Push-Location $ProjectRoot
    try {
        & $MavenCmd "-DskipTests" install > $log 2>&1
        if ($LASTEXITCODE -ne 0) {
            Get-Content -LiteralPath $log -Tail 80 -ErrorAction SilentlyContinue
            throw "Maven build failed. See $log"
        }
    } finally {
        Pop-Location
    }
    Write-Ok "Maven build finished"
}

function Start-MavenModule {
    param([string]$Module, [int]$Port)

    if (Test-Port "localhost" $Port) {
        Write-Ok "$Module is already listening on $Port"
        return
    }

    $outLog = Join-Path $LogsDir "$Module.out.log"
    $errLog = Join-Path $LogsDir "$Module.err.log"
    Remove-Item -LiteralPath $outLog, $errLog -Force -ErrorAction SilentlyContinue

    $command = @"
`$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
`$env:JAVA_HOME = "$JavaHome"
`$env:Path = "$JavaHome\bin;$MavenDir;" + `$env:Path
Set-Location -LiteralPath "$ProjectRoot"
& "$MavenCmd" -pl "$Module" spring-boot:run *> "$outLog"
"@

    $process = Start-PowerShellCommand -Name $Module -Command $command -WorkingDirectory $ProjectRoot

    $elapsed = 0
    Write-Host "Waiting for $Module ($Port)" -NoNewline
    while ($elapsed -lt 150) {
        if (Test-Port "localhost" $Port) {
            Write-Host ""
            Write-Ok "$Module is ready on $Port"
            return
        }
        if ($process.HasExited) {
            Write-Host ""
            Get-Content -LiteralPath $outLog -Tail 100 -ErrorAction SilentlyContinue
            Get-Content -LiteralPath $errLog -Tail 40 -ErrorAction SilentlyContinue
            throw "$Module exited before port $Port was ready. Logs: $outLog"
        }
        Start-Sleep -Seconds 1
        $elapsed += 1
        Write-Host "." -NoNewline
    }
    Write-Host ""
    throw "$Module timed out waiting for port $Port. Logs: $outLog"
}

function Start-Frontend {
    if (Test-Port "localhost" $Ports.Frontend) {
        if (Test-FrontendWorldcupProxy) {
            Write-Ok "Frontend is already listening on $($Ports.Frontend)"
            return
        }
        Write-Warn "Frontend is listening on $($Ports.Frontend), but /worldcup proxy is stale"
        Stop-ListeningPort "Frontend" $Ports.Frontend
    }

    $npm = Get-Command "npm.cmd" -ErrorAction SilentlyContinue
    if (-not $npm) {
        $npm = Get-Command "npm" -ErrorAction SilentlyContinue
    }
    if (-not $npm) {
        throw "npm was not found. Install Node.js or start the frontend manually from frontend\."
    }

    $frontendDir = Join-Path $ProjectRoot "frontend"
    $outLog = Join-Path $LogsDir "frontend-vite.out.log"
    $errLog = Join-Path $LogsDir "frontend-vite.err.log"
    Remove-Item -LiteralPath $outLog, $errLog -Force -ErrorAction SilentlyContinue

    Start-CmdProcess `
        -Name "Frontend Vite" `
        -FilePath $npm.Source `
        -ArgumentList @("run", "dev") `
        -WorkingDirectory $frontendDir `
        -OutLog $outLog `
        -ErrLog $errLog

    Wait-Ports "Frontend" @($Ports.Frontend) 30
}

function Verify-Http {
    $front = Invoke-WebRequest -Uri "http://localhost:$($Ports.Frontend)/" -UseBasicParsing -TimeoutSec 10
    if ($front.StatusCode -ne 200) {
        throw "Frontend returned HTTP $($front.StatusCode)"
    }

    if (-not (Test-FrontendWorldcupProxy)) {
        throw "Frontend Vite proxy check failed for /worldcup/overview"
    }

    $gateway = Invoke-WebRequest `
        -Uri "http://localhost:$($Ports.Gateway)/match/list" `
        -Headers @{ Origin = "http://localhost:$($Ports.Frontend)" } `
        -UseBasicParsing `
        -TimeoutSec 15
    if ($gateway.StatusCode -ne 200) {
        throw "Gateway returned HTTP $($gateway.StatusCode)"
    }

    $allowedOrigin = $gateway.Headers["Access-Control-Allow-Origin"]
    if ($allowedOrigin -ne "http://localhost:$($Ports.Frontend)") {
        throw "Gateway CORS check failed. Access-Control-Allow-Origin=$allowedOrigin"
    }

    foreach ($serviceName in @("user-service", "match-service", "gateway")) {
        $response = Invoke-RestMethod `
            -Uri "http://localhost:$($Ports.Nacos)/nacos/v1/ns/instance/list?serviceName=$serviceName" `
            -TimeoutSec 10
        $healthy = @($response.hosts | Where-Object { $_.healthy -eq $true }).Count
        if ($healthy -lt 1) {
            throw "Nacos has no healthy instance for $serviceName"
        }
        Write-Ok "Nacos healthy: $serviceName"
    }

    Write-Ok "Frontend and Gateway HTTP checks passed"
}

Write-Step "Checking tools"
Require-Path $JavaHome "JDK"
Require-Path $MavenCmd "Maven"
Write-Ok "JDK and Maven paths are valid"

Write-Step "Starting base services"
Ensure-ServicePort "MySQL" $Ports.MySQL @("MySQL80", "MySQL")
Ensure-ServicePort "Redis" $Ports.Redis @("Redis")
Start-RabbitMQ
Start-Nacos
Start-Zipkin

Write-Step "Publishing Nacos configs"
Publish-NacosConfig "user-service-dev.yaml" "user-service-dev.yaml" "yaml"
Publish-NacosConfig "match-service.yaml" "match-service.yaml" "yaml"
Publish-NacosConfig "gateway.yaml" "gateway.yaml" "yaml"
Publish-NacosConfig "match-service-sentinel" "match-service-sentinel.json" "json"

Write-Step "Building backend"
Build-Project

Write-Step "Starting backend services"
Start-MavenModule "user-service" $Ports.UserService
Start-MavenModule "match-service" $Ports.MatchService
Start-MavenModule "gateway" $Ports.Gateway

Write-Step "Starting frontend"
Start-Frontend

Write-Step "Verifying startup"
Verify-Http

Write-Step "Ready"
Write-Host "Home      : http://localhost:$($Ports.Frontend)/index.html"
Write-Host "Data page : http://localhost:$($Ports.Frontend)/app.html#/data"
Write-Host "Bet page  : http://localhost:$($Ports.Frontend)/app.html#/bet"
Write-Host "Gateway   : http://localhost:$($Ports.Gateway)"
Write-Host "Nacos     : http://localhost:$($Ports.Nacos)/nacos"
Write-Host "Zipkin    : http://localhost:$($Ports.Zipkin)"
Write-Host "RabbitMQ  : http://localhost:15672"
Write-Host "Logs      : $LogsDir"

if (-not $NoBrowser) {
    Start-Process "http://localhost:$($Ports.Frontend)/index.html"
}
