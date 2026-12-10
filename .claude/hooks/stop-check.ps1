# Stop hook: locks the acceptance tests again, then runs `gradlew check` and
# sends Claude back once if it fails.
# Claude Code passes the hook input as JSON on stdin. When stop_hook_active is
# true, Claude is already continuing because of this hook, so it may stop now
# and report the failure. That is the loop guard.

$ErrorActionPreference = 'Stop'

$projectDir = $env:CLAUDE_PROJECT_DIR
if (-not $projectDir) {
    $projectDir = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
}

# An unlock of the acceptance tests lasts one turn. See block-acceptance-edits.ps1.
Remove-Item -LiteralPath (Join-Path $projectDir '.claude/acceptance-unlocked') -Force -ErrorAction SilentlyContinue

$hookInput = $null
try {
    $hookInput = [Console]::In.ReadToEnd() | ConvertFrom-Json
} catch {
    # Unreadable input: run the check anyway, as if this were the first stop.
}
if ($hookInput -and $hookInput.stop_hook_active) {
    exit 0
}

# cmd inherits the process directory, not PowerShell's location, so set both.
Set-Location $projectDir
[Environment]::CurrentDirectory = $projectDir

# cmd merges stderr into stdout as plain text, so PowerShell 5.1 doesn't wrap
# Gradle's stderr lines in error records.
$output = cmd /c "`"$projectDir\gradlew.bat`" check --console=plain 2>&1"
if ($LASTEXITCODE -eq 0) {
    exit 0
}

$tail = $output |
    Where-Object { $_ -and $_ -notmatch '^> Task .* (UP-TO-DATE|NO-SOURCE|SKIPPED)$' } |
    Select-Object -Last 60
$reason = "gradlew check failed. Fix it, or if you can't, stop and tell David what is failing.`n`n"
# The database tests need Docker for Testcontainers.
if ($output -match 'DockerClientProviderStrategy|valid Docker environment') {
    $reason += "Is Docker running? The database tests start PostgreSQL with Testcontainers.`n`n"
}
$reason += ($tail -join "`n")

[Console]::Out.Write((@{ decision = 'block'; reason = $reason } | ConvertTo-Json -Compress))
exit 0
