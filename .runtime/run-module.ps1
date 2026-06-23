param(
    [Parameter(Mandatory = $true)]
    [string]$Module
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$JavaHome = "C:\Program Files\Java\jdk-21.0.11"
$MavenCmd = "F:\IntelliJ IDEA 2024.1.2\plugins\maven\lib\maven3\bin\mvn.cmd"

$env:JAVA_HOME = $JavaHome
$env:Path = "$JavaHome\bin;$(Split-Path $MavenCmd);$env:Path"

Set-Location $ProjectRoot
& $MavenCmd -pl $Module spring-boot:run
