/*
 * Keeps docs/capability-matrix.md honest: every row has all five status cells drawn from the allowed
 * vocabulary, and every file it names as a source of truth exists. It cannot judge whether a "yes" is
 * deserved; that is what review of the evidence column is for. Run with `npm run check:matrix`.
 */
const fs = require('node:fs');
const path = require('node:path');

const root = path.join(__dirname, '..');
const lines = fs.readFileSync(path.join(root, 'docs', 'capability-matrix.md'), 'utf8').split('\n');
const failures = [];
const starts = {
  implemented: /^(yes|partial|no)\b/,
  tested: /^(auto|none|partial|n\/a)\b/,
  configured: /^(on|creds|off)\b/,
  live: /^(yes|no|partial|n\/a)\b/,
};
let rows = 0;
for (const line of lines) {
  if (!line.startsWith('| ') || /^\|\s*-/.test(line) || line.startsWith('| Capability')) continue;
  const cells = line.split('|').slice(1, -1).map((c) => c.trim());
  if (cells.length !== 6) { failures.push(`row has ${cells.length} cells, expected 6: ${line.slice(0, 70)}`); continue; }
  rows += 1;
  const [name, implemented, tested, configured, live, source] = cells;
  if (!starts.implemented.test(implemented)) failures.push(`${name}: Implemented must start with yes, partial or no`);
  if (!starts.tested.test(tested)) failures.push(`${name}: Tested must start with auto, none, partial or n/a`);
  if (!starts.configured.test(configured)) failures.push(`${name}: Configured must start with on, creds or off`);
  if (!starts.live.test(live)) failures.push(`${name}: Live-verified must start with yes, no, partial or n/a`);
  if (/^yes\b/.test(live) && !/[(,]/.test(live)) failures.push(`${name}: a live-verified "yes" must name its evidence in parentheses`);
  for (const ref of source.match(/`[^`]+`/g) || []) {
    const target = ref.slice(1, -1).split(/[ (]/)[0];
    if (/[./]/.test(target) && !target.startsWith('http') && !fs.existsSync(path.join(root, target))) {
      failures.push(`${name}: source of truth \`${target}\` does not exist`);
    }
  }
}
if (rows < 20) failures.push(`expected at least 20 capability rows, found ${rows}`);
if (failures.length) { console.error(`Capability matrix: ${failures.length} problem(s)\n - ` + failures.join('\n - ')); process.exit(1); }
console.log(`Capability matrix: ${rows} rows ok`);
