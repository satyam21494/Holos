# Website launch checklist: what matters for Holos

Two lists were screenshotted from social posts: "20 things to do before launching your website" and a performance checklist
("cache API responses, add a CDN, index the database ..."). This document triages every item against what this repository
actually contains, so the work that matters is separated from the work that does not.

**Scope.** "The website" is two things with different needs: the **public marketing site** (static HTML under
`src/main/resources/static`, served by Caddy from `/srv/holos`, see `infra/oci/Caddyfile`) and the **signed-in product**
(console, builder, operations; served by the Spring app). Items are marked for whichever applies.

**Evidence rule.** Every status below comes from reading the repository or measuring a page on 2026-10-05. Where nothing was
measured, it says "not measured" instead of guessing. Lighthouse and real load times were not run.

Status key: **Missing** (not there), **Partial**, **Done**, **N/A** (does not apply here), **Not measured**.

## Part 1: the "20 things before launch" list

| # | Item | Status | Evidence | Priority |
| --- | --- | --- | --- | --- |
| 1 | Privacy policy page | **Missing** | No privacy page exists and no page links one (the home page has a footer but no legal links). Holos handles call audio metadata, transcripts and phone numbers, and its own `docs/dpdp-cert-in-readiness.md` assumes DPDP applicability. | **P0, blocks launch** |
| 2 | Terms and conditions | **Missing** | Same: none exist. Signup creates a workspace with no terms acceptance. | **P0, blocks launch** |
| 3 | Secrets off the frontend | **Done** (with one open item) | A pattern search of `static/`, `console/src` and `web/` found no keys; CI runs Trivy's secret scan on every PR. **Open:** an SSH private key (`infra/oci/dev/keys/holos-dev`) is still in git history and must be rotated. | P0 for the rotation only |
| 4 | Force HTTPS | **Partial** | Caddy provisions TLS and redirects HTTP to HTTPS by default for `holos.co.in`. There is **no HSTS header** in `Caddyfile`, so a first visit over plain HTTP is not pinned to HTTPS. Session cookie `secure` is deliberately left to the proxy's `X-Forwarded-Proto`. | P1: add `Strict-Transport-Security` |
| 5 | Cookie consent banner | **N/A today** | No analytics or marketing cookies exist; the only cookie is the sign-in session cookie (HttpOnly, SameSite=Lax), which is strictly necessary and needs no banner. **This flips to required** the moment analytics (item 19) is added. | Decide with item 19 |
| 6 | Meta titles and descriptions | **Partial** | Titles exist. Six pages have no meta description: `billing`, `checkout-demo`, `models`, `inbox`, `status`, `live-calls`. Of these only `status` is public; the rest are signed-in pages and should be `noindex` rather than described. | P2 |
| 7 | Social preview image | **Missing** | No page has `og:image` (or any Open Graph / Twitter card tags). A shared link shows no preview. | P1 |
| 8 | Favicon | **Missing** | No `<link rel="icon">` on any page and no `.ico`/icon file in `static/`; browsers show a blank tab icon and request `/favicon.ico` (served as the home page by `try_files`). | P1 (10 minutes) |
| 9 | Sitemap and robots.txt | **Done** | Both exist; the sitemap lists 12 URLs under `https://holos.co.in`, robots disallows `/admin/` and `/api/`. Check once that every listed URL returns real content (the sitemap uses clean paths like `/industries/hotels` that rely on Caddy rewrites). | P2 |
| 10 | Alt text on images | **Done** | Of 2 `<img>` tags in the static pages, both are decorative with `alt=""`/`aria-hidden`. Hero images are CSS backgrounds or marked decorative. The demo `<video>` has an `aria-label`. | none |
| 11 | Compress images | **Partial** | Hero JPEGs are 200-320 KB and some have responsive `srcset`. `consumer-services-hero.png` is **1.3 MB** (a PNG photo; as WebP/JPEG it would be about 200 KB). | P2 |
| 12 | Check page load speed | **Not measured** | No Lighthouse or WebPageTest run exists in the repo. Known heavy items: `holos-network.mp4` 6.9 MB; Three.js scene bundles of 550-640 KB each (`telecom-network.js`, `finance-vault.js`, `architecture-scene.js`, `healthcare-helix.js`); `graph-editor.js` 600 KB. See Part 2 for the fix that matters most (caching). | P1: run Lighthouse on home, one industry page and sign-in |
| 13 | Fix color contrast | **Partial** | Sign-in was measured and fixed in light and dark (text 1.04:1 and links 1.11:1 before, none below 3:1 after). **Marketing pages and populated signed-in pages were not measured.** | P1 for the marketing pages |
| 14 | Mobile friendly | **Partial** | Signed-in pages (dashboard, operations, integrations, settings, inbox, knowledge, billing, console, builder) and sign-in were probed at 375 px: no horizontal overflow, no overlapping text. The marketing home and industry pages were **not** probed. | P1 |
| 15 | Custom 404 page | **Missing** | Caddy uses `try_files {path} /index.html`, so every unknown URL returns the **home page with HTTP 200** (a "soft 404": bad for SEO and confusing). There is no `404.html`. | P1 |
| 16 | Fix broken links | **Partial** | An internal-link check found two oddities: `index.html` links `/admin/graph-editor`, which is a Spring route and, on the Caddy-only static host, falls through to the home page unless the app proxy fronts it; `dashboard.html` links `/actuator/prometheus`, an operator-only endpoint. External links were not checked. | P2 |
| 17 | Form validation | **Partial** | Signup uses `required` attributes with `novalidate` and validates in script; the server also validates (`Request validation failed` 400s elsewhere in the API). Not audited field by field for error messages and accessibility. | P2 |
| 18 | Spam protection | **Missing** | `POST /api/v1/signup` is public (`SecurityConfig` permits it) and creates a workspace with an API key. `SignupService` states captcha and rate limiting are out of scope, and the only rate limiter in the codebase (`InMemoryRateLimiter`) is used by Vibe Studio, not signup. Anyone can script-create workspaces. | **P0, blocks public launch** |
| 19 | Analytics | **Missing** | No analytics script on any page. Without it there is no view of visits, sign-up funnel or drop-off. A privacy-respecting option (self-hosted Plausible/Umami, no cookies) avoids needing a consent banner. | P1 |
| 20 | One clear call to action | **Partial** | The home page offers "Open the graph editor", signup and sign-in in different places; there is no single primary action, and the editor link is an admin route. Needs a copy and layout decision, not code. | P2 (product decision) |

## Part 2: the performance list

Most of this list assumes a database-backed, client-rendered app. The marketing site is static HTML, so most items do not
apply to it; several apply to the signed-in product and the API.

| Item | Applies to | Status | Evidence and verdict |
| --- | --- | --- | --- |
| Add a CDN | Marketing site | **Missing** | Caddy serves everything from one VM. A CDN (Cloudflare in front is enough) would help global load times and absorb traffic. Worth it before any campaign; not needed for a pilot. P2. |
| Caching headers (the real win) | Marketing site | **Wrong** | Caddy sets `Cache-Control: no-cache` on **every** response, including the 6.9 MB video and every JS/CSS bundle, so repeat visitors revalidate everything. Assets are versioned with `?v=` query strings, so they can be cached for a long time safely. **This is the highest-value performance fix here.** P1. |
| Compression | Marketing site | **Partial** | `encode gzip` is on. Adding `zstd` and Brotli (`encode zstd gzip`) gives smaller JS/CSS. The mp4 and images are already compressed. P2. |
| Minify JS and CSS | Both | **Partial** | JS bundles are minified (esbuild `--minify`, Vite). The page CSS under `static/assets` is hand-written and **not** minified (about 21,000 lines; `motion-system.css` alone is 3,000). Minifying is a build-step change, modest win after gzip. P2. |
| Defer non-critical scripts | Marketing site | **Done** | 5 of the 6 scripts on the home page are `defer` or modules. |
| Lazy loading | Marketing site | **Partial** | Only 2 `<img>` tags exist, so there is little to lazy-load; the demo video uses `preload="metadata"`. The heavy Three.js scenes load per page; check they are not loaded above the fold on mobile. Not measured. P2. |
| Split code into chunks | Console | **Not done** | The builder ships one 600 KB bundle (`graph-editor.js`, about 188 KB gzipped). Vite could split the rarely used panels (simulation, Vibe) but it is a single-purpose app page, not a public landing page. P3. |
| Compress images | Marketing site | see Part 1 #11 | |
| Loading skeletons | Console | **Not audited** | Several console pages show spinners or empty states; no systematic review. P3. |
| Debounce input handlers | Console | **Done where it matters** | The builder's autosave is debounced (1.2 s); search inputs were not audited. |
| Unnecessary re-renders | Console | **Not measured** | No profiling done. P3 unless the builder feels slow on large graphs. |
| Unused dependencies | Both | **Done** | Four unused root dependencies were removed in the cleanup (PR #114). Re-check periodically. |
| Index the database | Backend | **Done (broadly)** | The Flyway migrations contain about 130 `CREATE INDEX` statements. Not verified against real query plans. Check the slow-query log after a pilot load instead of guessing. |
| Database connection pooling | Backend | **Done** | HikariCP is configured (`DB_POOL_MAX_SIZE` 20, `DB_POOL_MIN_IDLE` 4). |
| Paginate large lists | Backend | **Partial** | Only about 49 uses of `Pageable`/`Page` in the code; many list endpoints (calls, versions, agents) return everything. Fine for pilot tenants, a problem when one tenant has tens of thousands of calls. P2, starting with call history. |
| Cache API responses / expensive queries / server-side caching | Backend | **Missing** | There is no `@Cacheable` anywhere. Nothing here needs it yet; add caching only after measuring a slow read endpoint. P3. |
| N+1 queries | Backend | **Not measured** | Not audited. The way to find them is to enable Hibernate statistics on a realistic dataset, not to read code. P2 after a load test. |
| Compress API payloads | Backend | **Missing** | Spring `server.compression` is not enabled (the Caddy gzip covers only static files; API traffic goes to the app). One line of config. P2. |
| Load balancer | Backend | **N/A for now** | One VM is the documented primary path; the Kubernetes and AWS paths exist for later. Not a launch item. |
| Lighthouse audit | Marketing site | **Not done** | Same as Part 1 #12. |

## What to do, in order

**Before any public launch (P0)**
1. Write the **privacy policy** and **terms**, link both from the footer of every page and from the signup form (with an
   acceptance checkbox that the server records). This needs a lawyer or a template you have reviewed; it is not a code task
   alone.
2. Add **spam protection to signup**: rate limit `POST /api/v1/signup` per IP (the `InMemoryRateLimiter` pattern, or Caddy's
   rate limit module in front) and a captcha or proof-of-work challenge. Consider email verification before the API key is
   shown.
3. **Rotate the SSH key** that is in git history.

**Before sharing the link widely (P1)**
4. Fix **caching headers** in Caddy (long `immutable` for versioned assets, short for HTML, none for the API).
5. Add **HSTS**, a **favicon**, **Open Graph / Twitter tags with a preview image**, and a real **404 page** (return 404, not
   the home page).
6. Run **Lighthouse** on the home page, one industry page and sign-in on mobile; measure contrast and mobile layout on the
   marketing pages, which were not checked.
7. Add **privacy-friendly analytics**. If you choose a cookie-based tool, add a consent banner at the same time.

**Later (P2/P3)**
8. Compress the 1.3 MB PNG; enable API response compression; paginate call history; minify page CSS; add a CDN; add
   `noindex` to signed-in pages; settle one primary call to action.
9. Profile for N+1 queries and slow endpoints under a realistic load before adding caching.

## Not on either list but worth a line

- **Security headers** beyond `nosniff`, `X-Frame-Options` and `Referrer-Policy`: there is no `Content-Security-Policy`.
  Worth adding once the inline scripts on the pages are inventoried.
- **Accessibility** beyond contrast: keyboard focus and dialog naming are covered by `npm run check:ui`; screen-reader
  behaviour and heading order were not audited.
- **Backups and uptime**: not website items, but a status page exists (`/status`) and an incident runbook
  (`docs/incident-runbook.md`).
