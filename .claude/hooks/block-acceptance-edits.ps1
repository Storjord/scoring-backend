# PreToolUse hook: denies file edits under src/test/kotlin/**/acceptance/**.
# David approves acceptance tests, so Claude may not change them unless he asks.
# To allow it for one turn, David runs `! New-Item .claude/acceptance-unlocked`.
# The Stop hook deletes that file when Claude's turn ends. Claude may never
# write the unlock file itself.
# Claude Code passes the tool call as JSON on stdin. File tools put the path in
# tool_input.file_path (always absolute); NotebookEdit uses notebook_path.

$ErrorActionPreference = 'Stop'

function Deny-Edit($reason) {
    $decision = @{
        hookSpecificOutput = @{
            hookEventName            = 'PreToolUse'
            permissionDecision       = 'deny'
            permissionDecisionReason = $reason
        }
    }
    [Console]::Out.Write(($decision | ConvertTo-Json -Compress -Depth 3))
    exit 0
}

try {
    $hookInput = [Console]::In.ReadToEnd() | ConvertFrom-Json
} catch {
    exit 0
}

$path = $hookInput.tool_input.file_path
if (-not $path) {
    $path = $hookInput.tool_input.notebook_path
}
if (-not $path) {
    exit 0
}

# Windows paths arrive with backslashes. -match ignores case, like Windows does.
$normalized = $path -replace '\\', '/'
if ($normalized -match '(^|/)\.claude/acceptance-unlocked$') {
    Deny-Edit "Only David unlocks acceptance tests. Ask him to run: ! New-Item .claude/acceptance-unlocked"
}
if ($normalized -notmatch '(^|/)src/test/kotlin/(.+/)?acceptance/') {
    exit 0
}

$projectDir = $env:CLAUDE_PROJECT_DIR
if (-not $projectDir) {
    $projectDir = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
}
if (Test-Path -LiteralPath (Join-Path $projectDir '.claude/acceptance-unlocked')) {
    exit 0
}

Deny-Edit "Acceptance tests under src/test/kotlin/**/acceptance/ are approved by David. Don't change them; ask him instead. If he wants you to, he unlocks them for one turn with: ! New-Item .claude/acceptance-unlocked"
