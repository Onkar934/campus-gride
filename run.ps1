# Starts CampusGrid.
#   .\run.ps1              MySQL on localhost:3306 (asks for the MySQL password)
#   .\run.ps1 -Demo        no database server needed (H2 file in .\data)
#   .\run.ps1 -Port 9090   use another port
param([switch]$Demo, [int]$Port = 8080, [string]$DbUser = 'root')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

# JDK 17+ and Maven: use what is installed, else the copies bundled with IntelliJ IDEA
$ides = @(Get-ChildItem 'D:\', 'C:\Program Files\JetBrains', "$env:LOCALAPPDATA\Programs" -Directory -Filter 'IntelliJ*' -ErrorAction SilentlyContinue)
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $jdk = $ides | ForEach-Object { Join-Path $_.FullName 'jbr' } | Where-Object { Test-Path "$_\bin\javac.exe" } | Select-Object -First 1
    if (-not $jdk) { throw 'No JDK found. Install JDK 17 or newer and set JAVA_HOME.' }
    $env:JAVA_HOME = $jdk
}
$mvn = (Get-Command mvn -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    $mvn = $ides | ForEach-Object { Get-ChildItem "$($_.FullName)\plugins\maven*\lib\maven3\bin\mvn.cmd" -ErrorAction SilentlyContinue } | Select-Object -First 1 -ExpandProperty FullName
    if (-not $mvn) { throw 'Maven not found. Install Maven 3.9 or open the project in IntelliJ IDEA.' }
}
# Antivirus HTTPS scanning re-signs certificates with a root that Windows trusts but Java does not
$env:MAVEN_OPTS = '-Djavax.net.ssl.trustStoreType=Windows-ROOT'

$env:PORT = "$Port"
if ($Demo) {
    $env:SPRING_PROFILES_ACTIVE = 'demo'
} else {
    $env:SPRING_PROFILES_ACTIVE = 'mysql'
    if (-not $env:DB_USERNAME) { $env:DB_USERNAME = $DbUser }
    if (-not $env:DB_PASSWORD) {
        $secure = Read-Host "MySQL password for $env:DB_USERNAME" -AsSecureString
        $env:DB_PASSWORD = [Net.NetworkCredential]::new('', $secure).Password
    }
}
& $mvn -q -DskipTests package
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
Write-Host "Starting on http://localhost:$Port  (Ctrl+C to stop)" -ForegroundColor Green
& "$env:JAVA_HOME\bin\java.exe" -jar target\campusgrid.war
