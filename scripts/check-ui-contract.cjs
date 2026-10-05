/*
 * Static UI-contract check (no browser needed): the rules that keep theme, dialog and keyboard-focus
 * behaviour owned in one place. Run with `npm run check:ui`; exits non-zero on any violation.
 *
 * It cannot prove visual correctness. scripts/ui-alignment-audit.cjs (run against a seeded local
 * server) covers layout at several widths; this catches the regressions that are cheap to detect
 * from source: a page that forgot the shared stylesheet or the theme bootstrap, a dialog with no
 * accessible name, or a stylesheet that removes the focus outline without replacing it.
 */
const fs = require('node:fs');
const path = require('node:path');

const root = path.join(__dirname, '..', 'src', 'main', 'resources', 'static');
const failures = [];
const fail = (message) => failures.push(message);

const pages = fs.readdirSync(root).filter((name) => name.endsWith('.html'));
const shared = pages.filter((name) => fs.readFileSync(path.join(root, name), 'utf8').includes('console-layout.css'));
if (shared.length < 10) fail(`expected the signed-in pages to share console-layout.css, found ${shared.length}`);

for (const name of shared) {
  const html = fs.readFileSync(path.join(root, name), 'utf8');
  const styles = [...html.matchAll(/<link[^>]+rel="stylesheet"[^>]+href="\/assets\/([^"?]+)/g)].map((m) => m[1]);
  if (styles[styles.length - 1] !== 'ui-contract.css') {
    fail(`${name}: ui-contract.css must be the last stylesheet (found ${styles[styles.length - 1]})`);
  }
  const bootstrap = html.indexOf('holos-theme');
  const firstStyle = html.search(/<link[^>]+rel="stylesheet"/);
  if (bootstrap === -1 || bootstrap > firstStyle) fail(`${name}: theme bootstrap must run before the first stylesheet`);
  for (const dialog of html.matchAll(/<dialog\b([^>]*)>/g)) {
    if (!/aria-label(ledby)?=/.test(dialog[1])) fail(`${name}: <dialog${dialog[1]}> has no accessible name`);
  }
  if (!/<meta[^>]+name="viewport"/.test(html)) fail(`${name}: missing viewport meta`);
}

const contract = fs.readFileSync(path.join(root, 'assets', 'ui-contract.css'), 'utf8');
for (const needle of [':focus-visible', 'dialog::backdrop', 'prefers-reduced-motion', 'forced-colors', ':root[data-theme="light"]']) {
  if (!contract.includes(needle)) fail(`ui-contract.css no longer covers ${needle}`);
}

// A stylesheet may remove the default outline only where it supplies its own focus style in the same rule.
for (const name of fs.readdirSync(path.join(root, 'assets')).filter((n) => n.endsWith('.css') && n !== 'ui-contract.css')) {
  const css = fs.readFileSync(path.join(root, 'assets', name), 'utf8');
  for (const rule of css.matchAll(/([^{}]+)\{([^{}]*)\}/g)) {
    const [, selector, body] = rule;
    if (/outline\s*:\s*(none|0)\b/.test(body) && !/:focus-visible/.test(selector) && /:focus\b(?!-visible)/.test(selector)
        && !/box-shadow|border-color|outline-color/.test(body)) {
      fail(`${name}: "${selector.trim().slice(0, 80)}" removes the focus outline with no replacement`);
    }
  }
}

if (failures.length) {
  console.error(`UI contract: ${failures.length} problem(s)\n - ` + failures.join('\n - '));
  process.exit(1);
}
console.log(`UI contract: ${shared.length} pages ok`);
