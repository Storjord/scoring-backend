# PreToolUse hook: denies file edits under src/test/kotlin/**/acceptance/**.
# David approves acceptance tests, so Claude may not change them.
# Claude Code passes the tool call as JSON on stdin. File tools put the path in
# tool_input.file_path (always absolute); NotebookEdit uses notebook_path.

$ErrorActionPreference = 'Stop'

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
if ($normalized -notmatch '(^|/)src/test/kotlin/(.+/)?acceptance/') {
    exit 0
}

$decision = @{
    hookSpecificOutput = @{
        hookEventName            = 'PreToolUse'
        permissionDecision       = 'deny'
        permissionDecisionReason = "Acceptance tests under src/test/kotlin/**/acceptance/ are approved by David. Don't change them; ask him instead."
    }
}
[Console]::Out.Write(($decision | ConvertTo-Json -Compress -Depth 3))
exit 0
