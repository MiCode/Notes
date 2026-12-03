param(
    [switch]$Build,
    [string]$OutputDirectory = '../.work/final-verification',
    [string]$Python = 'python',
    [string]$JavaHome = ''
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$output = [System.IO.Path]::GetFullPath((Join-Path $repoRoot $OutputDirectory))
New-Item -ItemType Directory -Force -Path $output | Out-Null
Push-Location $repoRoot
try {
    $head = (git rev-parse HEAD).Trim()
    $results = @()

    function Run-Check([string]$name, [string]$program, [string[]]$arguments) {
        $log = Join-Path $output ($name + '.log')
        if (-not (Get-Command $program -ErrorAction SilentlyContinue)) {
            "Command not found: $program" | Set-Content -Path $log -Encoding utf8
            $code = -1
        } else {
            $ErrorActionPreference = 'Continue'
            try {
                & $program @arguments 2>&1 | Out-File -FilePath $log -Encoding utf8
                $code = $LASTEXITCODE
            } catch {
                $_ | Out-File -FilePath $log -Encoding utf8
                $code = -1
            }
        }
        $script:results += [pscustomobject]@{ Check = $name; ExitCode = $code; Log = $log }
        Write-Host "$name : exit $code ($log)"
    }

    $javac = if ($JavaHome) { Join-Path $JavaHome 'bin/javac.exe' } else { 'javac' }
    $java = if ($JavaHome) { Join-Path $JavaHome 'bin/java.exe' } else { 'java' }
    Run-Check 'quality-source' $Python @('-m', 'unittest', 'discover', '-s', 'tests/quality', '-p', 'test_*.py', '-v')
    $classes = Join-Path $output 'jvm-classes'
    New-Item -ItemType Directory -Force -Path $classes | Out-Null
    Run-Check 'reminder-jvm-compile' $javac @('--release', '8', '-encoding', 'UTF-8', '-d', $classes, 'src/net/micode/notes/tool/QuickReminder.java', 'tests/reminder/QuickReminderTest.java')
    if ($results[-1].ExitCode -eq 0) {
        Run-Check 'reminder-jvm' $java @('-cp', $classes, 'net.micode.notes.tool.QuickReminderTest')
    }
    if ($Build) {
        Run-Check 'android-build-lint' (Join-Path $repoRoot 'gradlew.bat') @('clean', 'assembleDebug', 'lintDebug', '--console=plain')
    }

    $summary = Join-Path $output 'summary.txt'
    @("Commit: $head", "Date: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')", "Build requested: $Build", '', 'Exit code 0 means the command completed successfully.', 'Device tests are separate and are not run by this script.', '') +
        ($results | ForEach-Object { "$($_.Check): exit $($_.ExitCode); log=$($_.Log)" }) |
        Set-Content -Path $summary -Encoding utf8
    Write-Host "Summary: $summary"
    if ($results | Where-Object { $_.ExitCode -ne 0 }) { exit 1 }
} finally {
    Pop-Location
}
