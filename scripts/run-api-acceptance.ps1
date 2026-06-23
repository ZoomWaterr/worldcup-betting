param(
    [string]$Gateway = "http://localhost:9000",
    [string]$Zipkin = "http://localhost:9411",
    [string]$User1 = "user1",
    [string]$User2 = "user2",
    [string]$Password = "123456"
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

function Write-Step {
    param([string]$No, [string]$Title)
    Write-Host ""
    Write-Host ("=" * 72) -ForegroundColor Cyan
    Write-Host "[$No] $Title" -ForegroundColor Yellow
    Write-Host ("=" * 72) -ForegroundColor Cyan
}

function Write-Ok {
    param([string]$Message)
    Write-Host "[OK] $Message" -ForegroundColor Green
}

function Write-Warn {
    param([string]$Message)
    Write-Host "[WARN] $Message" -ForegroundColor DarkYellow
}

function Get-ResultMessage {
    param($Response)
    if ($null -eq $Response) { return "" }
    if ($Response.PSObject.Properties.Name -contains "msg") { return [string]$Response.msg }
    if ($Response.PSObject.Properties.Name -contains "message") { return [string]$Response.message }
    return ""
}

function Show-Json {
    param($Value)
    if ($null -eq $Value) {
        Write-Host "null"
        return
    }
    $Value | ConvertTo-Json -Depth 20
}

function Invoke-JsonApi {
    param(
        [Parameter(Mandatory = $true)][ValidateSet("GET", "POST", "PUT", "DELETE")][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [object]$Body = $null,
        [string]$Token = ""
    )

    $headers = @{ Accept = "application/json" }
    if (-not [string]::IsNullOrWhiteSpace($Token)) {
        $headers.Authorization = "Bearer $Token"
    }

    $params = @{
        Uri     = "$Gateway$Path"
        Method  = $Method
        Headers = $headers
    }

    if ($null -ne $Body) {
        $params.ContentType = "application/json;charset=utf-8"
        $params.Body = ($Body | ConvertTo-Json -Depth 20 -Compress)
    }

    Write-Host "REQUEST $Method $Path" -ForegroundColor DarkCyan
    if ($Token) { Write-Host "Header  Authorization: Bearer <token>" -ForegroundColor DarkGray }
    if ($null -ne $Body) { Write-Host "Body    $($params.Body)" -ForegroundColor DarkGray }

    try {
        $response = Invoke-RestMethod @params
        Write-Host "RESPONSE" -ForegroundColor DarkCyan
        Show-Json $response
        return $response
    } catch {
        $raw = $null
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
            $raw = $_.ErrorDetails.Message
        }
        if (-not $raw -and $_.Exception.Response) {
            try {
                $stream = $_.Exception.Response.GetResponseStream()
                $reader = New-Object System.IO.StreamReader($stream)
                $raw = $reader.ReadToEnd()
            } catch {
                $raw = $_.Exception.Message
            }
        }
        if (-not $raw) { $raw = $_.Exception.Message }

        Write-Host "RESPONSE $raw" -ForegroundColor Red
        try {
            return ($raw | ConvertFrom-Json)
        } catch {
            return [pscustomobject]@{
                code = 500
                message = $raw
                data = $null
            }
        }
    }
}

function Assert-Success {
    param($Response, [string]$Context)
    if ($null -eq $Response -or $Response.code -ne 200) {
        $message = Get-ResultMessage $Response
        throw "$Context failed. code=$($Response.code), message=$message"
    }
}

function Register-TestUser {
    param([string]$Username)
    $response = Invoke-JsonApi -Method POST -Path "/user/register" -Body @{
        username = $Username
        password = $Password
    }

    if ($response.code -eq 200) {
        Write-Ok "$Username registered. Expected initial points: 100"
    } else {
        Write-Warn "$Username register returned code=$($response.code). If the user already exists, continue with login; for strict initial 100 points, reset the database and rerun."
    }
    return $response
}

function Get-RankItem {
    param($RankResponse, [string]$Username)
    if ($null -eq $RankResponse -or $null -eq $RankResponse.data) { return $null }
    return @($RankResponse.data | Where-Object { $_.username -eq $Username })[0]
}

function Invoke-BurstBet {
    param(
        [long]$MatchId,
        [string]$Token,
        [int]$Count = 10
    )

    Add-Type -AssemblyName System.Net.Http
    $client = [System.Net.Http.HttpClient]::new()
    $client.DefaultRequestHeaders.Accept.ParseAdd("application/json")
    $client.DefaultRequestHeaders.Authorization =
        [System.Net.Http.Headers.AuthenticationHeaderValue]::new("Bearer", $Token)

    $uri = "$Gateway/bet/place"
    $payload = @{
        matchId = $MatchId
        betOn = 1
        amount = 10
    } | ConvertTo-Json -Depth 10 -Compress

    $tasks = @()
    for ($i = 1; $i -le $Count; $i++) {
        $content = [System.Net.Http.StringContent]::new($payload, [System.Text.Encoding]::UTF8, "application/json")
        $tasks += $client.PostAsync($uri, $content)
    }

    [System.Threading.Tasks.Task]::WaitAll([System.Threading.Tasks.Task[]]$tasks)

    $limited = $false
    for ($i = 0; $i -lt $tasks.Count; $i++) {
        $raw = $tasks[$i].Result.Content.ReadAsStringAsync().Result
        Write-Host ("#{0}: {1}" -f ($i + 1), $raw)
        if ($raw -match "下注繁忙|限流|稍后|fallback|Blocked") {
            $limited = $true
        }
    }

    $client.Dispose()
    return $limited
}

Write-Host "Gateway: $Gateway"
Write-Host "Zipkin : $Zipkin"

Write-Step "0" "Preflight: only call public APIs through gateway 9000"
try {
    Invoke-RestMethod -Uri "$Gateway/match/list" -Method GET -TimeoutSec 5 | Out-Null
    Write-Ok "Gateway is reachable."
} catch {
    throw "Gateway is not reachable at $Gateway. Start Nacos, MySQL, Redis, RabbitMQ, Zipkin, Sentinel, user-service, match-service, and gateway first."
}

Write-Step "1" "Register two users: $User1 and $User2"
Register-TestUser -Username $User1 | Out-Null
Register-TestUser -Username $User2 | Out-Null

Write-Step "2" "Login $User1 and capture JWT"
$login1 = Invoke-JsonApi -Method POST -Path "/user/login" -Body @{
    username = $User1
    password = $Password
}
Assert-Success $login1 "$User1 login"
$token1 = $login1.data.token
$user1Id = $login1.data.userInfo.id
Write-Ok "$User1 login success. userId=$user1Id, initial points shown by login=$($login1.data.userInfo.points)"

Write-Step "3" "Create match as admin demo user and observe AI prediction"
$startTime = (Get-Date).AddDays(7).ToString("yyyy-MM-ddTHH:mm:ss")
$create = Invoke-JsonApi -Method POST -Path "/match/create" -Token $token1 -Body @{
    title = "France vs Brazil - API acceptance"
    teamA = "France"
    teamB = "Brazil"
    startTime = $startTime
}
Assert-Success $create "create match"
$matchId = [long]$create.data.id
Write-Ok "matchId=$matchId, aiPredictA=$($create.data.aiPredictA), aiPredictB=$($create.data.aiPredictB), confidence=$($create.data.confidence), upsetRisk=$($create.data.upsetRisk)"

Write-Step "4" "$User1 bets 50 points on team A"
$bet1 = Invoke-JsonApi -Method POST -Path "/bet/place" -Token $token1 -Body @{
    matchId = $matchId
    betOn = 1
    amount = 50
}
Assert-Success $bet1 "$User1 place bet"
Write-Ok "$User1 bet accepted. Expected points after deduction: 50"

Write-Step "5" "Login $User2 and bet 30 points on team B"
$login2 = Invoke-JsonApi -Method POST -Path "/user/login" -Body @{
    username = $User2
    password = $Password
}
Assert-Success $login2 "$User2 login"
$token2 = $login2.data.token
$user2Id = $login2.data.userInfo.id
Write-Ok "$User2 login success. userId=$user2Id"

$bet2 = Invoke-JsonApi -Method POST -Path "/bet/place" -Token $token2 -Body @{
    matchId = $matchId
    betOn = 2
    amount = 30
}
Assert-Success $bet2 "$User2 place bet"
Write-Ok "$User2 bet accepted. Expected points after deduction: 70"

Write-Step "6" "Check Redis leaderboard before settlement"
$rankBefore = Invoke-JsonApi -Method GET -Path "/user/rank" -Token $token1
Assert-Success $rankBefore "rank before settlement"
$rankUser1Before = Get-RankItem -RankResponse $rankBefore -Username $User1
$rankUser2Before = Get-RankItem -RankResponse $rankBefore -Username $User2
Write-Ok "Expected before settlement: $User1=50, $User2=70. Actual: $User1=$($rankUser1Before.points), $User2=$($rankUser2Before.points)"

Write-Step "7" "Settle match: team A wins, RabbitMQ broadcasts settlement"
$settle = Invoke-JsonApi -Method POST -Path "/match/settle/$matchId" -Token $token1 -Body @{
    winner = 1
}
Assert-Success $settle "settle match"
Write-Ok "Settlement request returned success. Watch match-service logs for settle.queue consumer activity."

Write-Step "8" "Check leaderboard again after RabbitMQ consumer updates points"
Start-Sleep -Seconds 3
$rankAfter = Invoke-JsonApi -Method GET -Path "/user/rank" -Token $token1
Assert-Success $rankAfter "rank after settlement"
$rankUser1After = Get-RankItem -RankResponse $rankAfter -Username $User1
$rankUser2After = Get-RankItem -RankResponse $rankAfter -Username $User2
Write-Ok "Expected after settlement: $User1=140 (100-50+90), $User2=70. Actual: $User1=$($rankUser1After.points), $User2=$($rankUser2After.points)"

if ($rankUser1After -and $rankUser1After.points -eq 140) {
    Write-Ok "$User1 points verification passed: 50 x 1.8 = 90 reward."
} else {
    Write-Warn "$User1 points are not exactly 140. If this is a repeated run, reset data first; otherwise inspect RabbitMQ consumer and user-service /user/points/add."
}

Write-Step "9" "Trigger Sentinel by quickly calling /bet/place 10 times"
$sentinelStartTime = (Get-Date).AddDays(8).ToString("yyyy-MM-ddTHH:mm:ss")
$sentinelMatch = Invoke-JsonApi -Method POST -Path "/match/create" -Token $token1 -Body @{
    title = "Sentinel flow - API acceptance"
    teamA = "Argentina"
    teamB = "Germany"
    startTime = $sentinelStartTime
}
Assert-Success $sentinelMatch "create sentinel match"
$sentinelMatchId = [long]$sentinelMatch.data.id
Write-Ok "sentinelMatchId=$sentinelMatchId. This match is intentionally left unsettled for the burst test."

$limited = Invoke-BurstBet -MatchId $sentinelMatchId -Token $token1 -Count 10
if ($limited) {
    Write-Ok "Sentinel fallback was observed."
} else {
    Write-Warn "No fallback text was observed. Confirm Nacos has match-service-sentinel flow rule for resource placeBet with count=5, then rerun this step."
}

Write-Step "10" "Open Zipkin trace"
Write-Host "Open $Zipkin in a browser."
Write-Host "Filter serviceName=gateway or match-service, then find POST /match/settle/$matchId."
Write-Host "Expected trace path: Gateway -> MatchService -> RabbitMQ -> SettleConsumer -> UserService."
try {
    $zipkinApi = Invoke-RestMethod -Uri "$Zipkin/api/v2/traces?serviceName=gateway&limit=10" -Method GET -TimeoutSec 5
    if ($zipkinApi.Count -gt 0) {
        Write-Ok "Zipkin API returned traces. Open the UI to show the full waterfall."
    } else {
        Write-Warn "Zipkin API returned an empty trace list. Wait a few seconds, then refresh Zipkin."
    }
} catch {
    Write-Warn "Zipkin API is not reachable at $Zipkin. Start Zipkin or open the UI manually if it is already running under a different path."
}

Write-Step "DONE" "API acceptance test finished"
Write-Host "Captured values:"
Write-Host "  USER1_ID=$user1Id"
Write-Host "  USER2_ID=$user2Id"
Write-Host "  MATCH_ID=$matchId"
