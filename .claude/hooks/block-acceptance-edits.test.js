// Pipes PreToolUse inputs into block-acceptance-edits.ps1 and checks allow or deny.
// Run: node .claude/hooks/block-acceptance-edits.test.js
const { execFileSync } = require('child_process');

const script = process.argv[2] || require('path').join(__dirname, 'block-acceptance-edits.ps1');
const root = 'C:\\example\\scoring-backend';
const p = (...parts) => [root, ...parts].join('\\');

const cases = [
  ['deny', 'Edit acceptance/X.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'test', 'kotlin', 'no', 'storjord', 'scoring', 'acceptance', 'X.kt') } }],
  ['deny', 'Write acceptance/deeper/Y.kt', { tool_name: 'Write', tool_input: { file_path: p('src', 'test', 'kotlin', 'no', 'storjord', 'scoring', 'acceptance', 'deeper', 'Y.kt') } }],
  ['deny', 'Edit rules/src/test/.../acceptance/X.kt', { tool_name: 'Edit', tool_input: { file_path: p('rules', 'src', 'test', 'kotlin', 'no', 'storjord', 'scoring', 'acceptance', 'X.kt') } }],
  ['deny', 'Edit src/test/kotlin/acceptance/Z.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'test', 'kotlin', 'acceptance', 'Z.kt') } }],
  ['deny', 'Edit forward slashes, ACCEPTANCE upper case', { tool_name: 'Edit', tool_input: { file_path: 'C:/example/scoring-backend/src/test/kotlin/no/ACCEPTANCE/X.kt' } }],
  ['deny', 'NotebookEdit acceptance/n.ipynb', { tool_name: 'NotebookEdit', tool_input: { notebook_path: p('src', 'test', 'kotlin', 'acceptance', 'n.ipynb') } }],
  ['allow', 'Edit src/test/kotlin/.../scoring/Y.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'test', 'kotlin', 'no', 'storjord', 'scoring', 'Y.kt') } }],
  ['allow', 'Edit src/main/.../acceptance/Z.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'main', 'kotlin', 'no', 'storjord', 'scoring', 'acceptance', 'Z.kt') } }],
  ['allow', 'Edit .../acceptanceHelpers/H.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'test', 'kotlin', 'no', 'storjord', 'scoring', 'acceptanceHelpers', 'H.kt') } }],
  ['allow', 'Edit file named acceptance.kt', { tool_name: 'Edit', tool_input: { file_path: p('src', 'test', 'kotlin', 'acceptance.kt') } }],
  ['allow', 'Edit with no file_path', { tool_name: 'Edit', tool_input: {} }],
];

let failures = 0;
for (const [want, name, input] of cases) {
  const out = execFileSync('powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', script], {
    input: JSON.stringify(input),
  }).toString().trim();
  let got;
  if (out === '') got = 'allow';
  else if (JSON.parse(out).hookSpecificOutput.permissionDecision === 'deny') got = 'deny';
  else got = 'other: ' + out;
  const ok = got === want;
  if (!ok) failures++;
  console.log(`${ok ? 'PASS' : 'FAIL'}  want ${want.padEnd(5)} got ${got.padEnd(5)}  ${name}`);
}
console.log(failures === 0 ? 'all passed' : `${failures} failed`);
process.exit(failures === 0 ? 0 : 1);
