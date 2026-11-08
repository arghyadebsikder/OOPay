param(
    [string]$Profile = 'demo',
    [switch]$Test,
    [string]$JavaHome,
    [switch]$Check
)

$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
Set-Location -LiteralPath $projectRoot

function Get-CompatibleJdk {
    param([string]$Directory)
    if ([string]::IsNullOrWhiteSpace($Directory)) { return }
    $Directory = $Directory.Trim('"')
    $javaPath = Join-Path $Directory 'bin/java.exe'
    $compilerPath = Join-Path $Directory 'bin/javac.exe'
    $releasePath = Join-Path $Directory 'release'
    if (-not (Test-Path -LiteralPath $javaPath) -or
        -not (Test-Path -LiteralPath $compilerPath) -or
        -not (Test-Path -LiteralPath $releasePath)) { return }

    $versionLine = Get-Content -LiteralPath $releasePath |
        Where-Object { $_ -match '^JAVA_VERSION=' } | Select-Object -First 1
    if ($versionLine -match '^JAVA_VERSION="(?<major>\d+)(?:[.\-+"]|$)') {
        $major = [int]$Matches['major']
        if ($major -ge 21) {
            [PSCustomObject]@{ Home = (Resolve-Path -LiteralPath $Directory).Path; Major = $major }
        }
    }
}

# Honour an explicit compatible JDK, but never let an old JAVA_HOME launch Java 21 classes.
if ($JavaHome) {
    $selectedJdk = Get-CompatibleJdk $JavaHome
    if (-not $selectedJdk) { throw '-JavaHome must point to a complete JDK version 21 or newer.' }
} else {
    $selectedJdk = Get-CompatibleJdk $env:JAVA_HOME
    if (-not $selectedJdk) {
        $candidates = @()
        $jdkRoots = @(
            (Join-Path $env:USERPROFILE '.jdks'),
            (Join-Path $env:ProgramFiles 'Java'),
            (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
            (Join-Path $env:ProgramFiles 'Microsoft')
        )
        foreach ($root in $jdkRoots) {
            if (Test-Path -LiteralPath $root) {
                foreach ($directory in Get-ChildItem -LiteralPath $root -Directory) {
                    $candidates += Get-CompatibleJdk $directory.FullName
                }
            }
        }
        $pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
        if ($pathJava) {
            $candidates += Get-CompatibleJdk (Split-Path (Split-Path $pathJava.Source -Parent) -Parent)
        }
        # Prefer the project's Java 21 baseline when several supported JDKs are installed.
        $selectedJdk = $candidates | Where-Object { $null -ne $_ } |
            Sort-Object Major, Home | Select-Object -First 1
    }
}
if (-not $selectedJdk) {
    throw 'OOPay requires JDK 21 or newer. Install JDK 21, then run .\run.ps1 -JavaHome "C:\path\to\jdk-21". Java 17 cannot run this application.'
}

$mavenCommand = Join-Path $projectRoot '.tools/apache-maven-3.9.11/bin/mvn.cmd'
if (-not (Test-Path -LiteralPath $mavenCommand)) {
    if (Get-Command mvn -ErrorAction SilentlyContinue) { $mavenCommand = 'mvn' }
    else { throw 'Install Maven 3.9+ or run ./scripts/bootstrap.ps1 first.' }
}

$previousJavaHome = $env:JAVA_HOME
$previousPath = $env:PATH
$resultCode = 0
try {
    $env:JAVA_HOME = $selectedJdk.Home
    $env:PATH = (Join-Path $selectedJdk.Home 'bin') + ';' + $previousPath
    Write-Host "OOPay is using Java $($selectedJdk.Major): $($selectedJdk.Home)"
    if ($Check) {
        & $mavenCommand --version
    } elseif ($Test) {
        & $mavenCommand test '-Djdk.net.unixdomain.tmpdir=.'
    } else {
        & $mavenCommand spring-boot:run "-Dspring-boot.run.profiles=$Profile" '-Dspring-boot.run.jvmArguments=-Djdk.net.unixdomain.tmpdir=.'
    }
    $resultCode = $LASTEXITCODE
} finally {
    $env:JAVA_HOME = $previousJavaHome
    $env:PATH = $previousPath
}
exit $resultCode
