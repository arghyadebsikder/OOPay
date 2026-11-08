$ErrorActionPreference = 'Stop'
$toolDirectory = Join-Path $PSScriptRoot '../.tools'
New-Item -ItemType Directory -Force -Path $toolDirectory | Out-Null
$archivePath = Join-Path $toolDirectory 'maven.zip'
Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.zip' -OutFile $archivePath
Expand-Archive -LiteralPath $archivePath -DestinationPath $toolDirectory -Force
Write-Output 'Maven ready. With Java 21 installed, run ./run.ps1.'
