# Holos Liquid Glass — Redesign Prompt (HIG-grounded)

> Source of truth for every rule below: the live rendered text of Apple's
> **Materials**, **Layout**, **Toolbars**, **Sidebars**, **Color**,
> **Accessibility**, **Scroll views**, **Dark Mode**, and **Buttons** HIG
> pages; **Adopting Liquid Glass** and **Applying Liquid Glass to custom
> views**; and the W3C **CSS Filter Effects Level 2**, **Media Queries Level
> 5**, and **WCAG 2.2** specs — fetched and read in full on 2026-08-29, not
> paraphrased from memory. Quotes below are verbatim. Apple's guidance
> targets native SwiftUI/UIKit/AppKit rendering with a compositor-level
> lensing effect; nothing in CSS reproduces true refraction. Every rule here
> is stated as **(Apple principle) → (web mechanism)**, and where no honest
> web equivalent exists, that's said plainly instead of faked. Where two
> sources genuinely disagree on a number (contrast ratio, target size), this
> document says so explicitly rather than picking one silently — see the
> "precedence" notes in §8 and §12.

---

## 0. Non-negotiables (quoted, not summarized)

1. **"Don't use Liquid Glass in the content layer."** — Materials. Tables,
   transcripts, graph nodes, call records, logs, forms stay opaque, no
   `backdrop-filter`, ever. The one named exception: "*transient interactive
   element[s] like sliders and toggles*" may pick up glass **only while
   actively engaged**.
2. **"Use Liquid Glass effects sparingly... limit these effects to the most
   important functional elements."** — Materials / Adopting Liquid Glass.
3. **"Apply color sparingly to the Liquid Glass material... refrain from
   adding color to the background of multiple controls."** — Color. One
   tinted/prominent action per view, max.
   > **Precedence note (added from Buttons HIG):** Apple's Buttons page
   > states the real ceiling is "*Keep the number of prominent buttons to
   > one or two per view*" — a looser number than the "one, max" read above.
   > Holos keeps the stricter single-tint rule as house style (it's already
   > inside Apple's band, just more conservative); see §7.2 for the full
   > reasoning and the style-not-color escape hatch for a genuine second
   > emphasized action.
4. **"Combine custom Liquid Glass effects... using a GlassEffectContainer,
   which helps optimize performance."** — Adopting Liquid Glass. Web
   equivalent: one `backdrop-filter` per shared glass region; children never
   get their own. (This is also a hard requirement of how the CSS compositor
   works — see §9.1's Backdrop Root definition, and §7.4's translation of
   Apple's visionOS thin-vs-glass rule for buttons living inside glass.)
5. **"Minimize the number of groups... aim for a maximum of three."** —
   Toolbars.
6. **"In general, show no more than two levels of hierarchy in a
   sidebar."** — Sidebars.
7. Accessibility settings — reduced transparency, reduced motion, increased
   contrast, forced colors — are not an afterthought pass; every rule above
   must degrade cleanly under each one before this is done.

---

## 1. Two-layer model, mapped to real Holos files

**Functional glass layer** (may use `backdrop-filter`):
header/nav chrome, `.agent-sidebar`, `.graph-editor-toolbar`,
`.node-inspector`, `.test-panel`, `.simulation-panel`, `.trigger-bar`,
`.status-toast`, `.onboarding-card`, `.shortcuts-card`, `.onboarding-overlay`,
React-Flow canvas controls (`.react-flow__controls-button`,
`.react-flow__minimap`), any modal/popover/menu.

**Content layer** (opaque, no blur, ever): graph nodes, the transcript view
in Live Calls, call/campaign/QA tables across `operations.html`,
`dashboard.html`, `inbox.html`, `billing.html`, code blocks in
`api-docs.html`, form fields inside `settings.html` / `integrations.html` /
`knowledge.html` / `sms-registration.html`.

Rule 1 above means: audit `.vibe-studio` specifically — if it renders
graph/config content rather than acting as a floating control surface, pull
it into the content layer and remove its glass. Everything else already
classified as "tier 1/tier 2 glass" in `console/src/styles.css` is
consistent with the functional-layer definition and can stay.

---

## 2. Regular vs. Clear — pick one per surface, don't blend

Regular is the default per Materials: "*Use the regular variant when
background content might create legibility issues, or when components have a
significant amount of text, such as alerts, sidebars, or popovers.*" That's
almost every Holos glass surface.

**Clear is scoped to exactly two candidates in this codebase** — the only
places glass sits over genuinely rich media rather than app chrome:
- Voice Lab / `voice-demo.html` waveform visualizer overlay
- Live Calls audio/video preview surface, if one exists

If either surface's backdrop is bright, "*consider adding a dark dimming
layer of 35% opacity*" — implement as a fixed `rgba(0,0,0,0.35)` scrim
between the media and the glass content, not baked into the glass alpha
itself. Do **not** introduce Clear anywhere else; mixing variants in one
control family is explicitly against the guidance.

> **Cross-reference (Dark Mode HIG):** "*Soften the color of white
> backgrounds. If you display a content image that includes a white
> background, consider slightly darkening the image to prevent the
> background from glowing in the surrounding Dark Mode context.*" If the
> waveform visualizer or a video preview frame ever renders a bright/white
> background under Clear glass in dark mode, this is the same problem as
> the 35% scrim above and can share the same mechanism — don't treat them
> as two different fixes.

---

## 3. Token architecture — extend, don't fork

Existing primitives to build on (already in `authenticated-theme.css` /
`console/src/styles.css`): `--product-panel`, `--product-panel-raised`,
`--product-line`, `--product-line-strong`, `--product-muted`,
`--product-text`, `--product-signal`, `--product-radius`, `--product-shadow`,
`--product-dim`, `--product-danger`, `--product-success`,
`--product-hover-tint`, `--product-input-bg`; glass primitives `--lg-veil-base`,
`--lg-veil-float`, `--lg-blur`, `--lg-blur-float`, `--lg-saturate`,
`--lg-specular`, `--lg-specular-lit`, `--lg-underglow`, `--lg-ambient`,
`--lg-ambient-float`, `--lg-ease`.

Add, not replace:
- `--lg-variant-regular-*` / `--lg-variant-clear-*` split (currently one
  undifferentiated set)
- `--lg-concentric-inset` (see §4)
- `--lg-tint-reserved` — a single token, applied to at most one element per
  view; anything reaching for a second tinted background in the same view is
  a lint failure, not a design choice
- `--lg-button-thin-fill` / `--lg-button-thin-border` — the lighter, no-blur
  treatment for a button that lives inside an already-glass region (see
  §7.4); distinct from the primitives a region uses for its own outer glass
- `[data-reduce-contrast="more"]` / `@media (prefers-contrast: more)` token
  overrides alongside the existing `[data-theme]` and reduced-transparency
  blocks
- A `--lg-hover-capable` gate (see §11) that disables pointer-following
  specular/highlight tokens on coarse/no-hover inputs rather than leaving
  them defined unconditionally

---

## 4. Concentricity

Apple: nested shapes (button inside toolbar, toolbar inside window) share a
center, so `child-radius = container-radius − inset`. Implement as:

```css
.glass-container { --lg-radius: var(--product-radius, 8px); border-radius: var(--lg-radius); }
.glass-container > .glass-child {
  --lg-inset: 4px;
  border-radius: calc(var(--lg-radius) - var(--lg-inset));
}
```

Apply this to `.agent-sidebar` → `.sidebar-collapse`/`.sidebar-expand`,
`.graph-editor-toolbar` → its buttons, and any inspector → its internal
controls. Stop hand-picking radii per component.

---

## 5. Toolbars — real anatomy, not a translucent strip

Three zones only, per Toolbars:
- **Leading**: back/collapse control + view title. Not customizable.
- **Center**: the working command set. This is what collapses into an
  overflow affordance as width shrinks — don't let it overflow silently.
- **Trailing**: search, inspector toggle, and **one** primary action styled
  prominent (`.graph-editor-toolbar-primary` already exists — keep it the
  *only* prominent-tinted button in the bar; see §7.2/§7.3 for the role that
  earns this treatment).

Concrete rules to apply to `.graph-editor-toolbar` and any other toolbar:
- "*Reduce the use of toolbar backgrounds and tinted controls*" — the bar
  itself stays near-neutral; don't tint the whole strip.
- "*Keep actions with text labels separate*" — insert real fixed spacing
  between any two text-labeled buttons sharing a background, so labels never
  visually run together.
- Standard Back/Close use symbols, never the words "Back"/"Close".
- Every button inside the bar needs an explicit hit region and a press
  state — see §7.1.
- Implement a scroll-edge effect for content scrolling under a toolbar
  instead of a static background — see §5.4 immediately below for the exact
  styles and rules, which supersede/expand this bullet's original
  `mask-image` sketch.

### 5.4 Scroll edge effects (Scroll views HIG)

This is the exact mechanism the earlier `mask-image` bullet was gesturing
at, now grounded in Apple's actual vocabulary:

- **Three styles exist: automatic, hard, soft.** "*Prefer the automatic
  scroll edge effect style. Where possible, use the default automatic style
  of the scroll edge effect. This style provides a more opaque visual
  separation for top toolbars that contain a large number of controls, text
  that appears outside of Liquid Glass controls, and pinned table
  headers.*" — Scroll views. Map this to `.graph-editor-toolbar`,
  `.agent-sidebar`'s header, and any pinned table header in
  `operations.html`/`dashboard.html`: these get the *stronger, more opaque*
  edge treatment (higher veil alpha at the seam) by default.
- **Soft needs explicit legibility testing before use:** "*If you use the
  soft scroll edge effect style instead, thoroughly test your interface to
  ensure your controls maintain legibility in a variety of contexts.*"
  Reserve soft for simple, single-row bars over low-contrast content, and
  don't ship it without checking it against real Holos data (busy tables,
  long transcripts), not just empty states.
- **Not decorative, and conditional on scrolling content:** "*Only use a
  scroll edge effect when a scroll view is behind floating interface
  elements. Scroll edge effects aren't decorative. They don't block or
  darken like overlays; they exist to ensure controls stay visually
  distinct.*" Don't add the seam treatment to a bar sitting over a static
  form or empty panel — it exists specifically to keep a toolbar legible
  against *moving* content underneath it.
- **One per view, matched across split panes:** "*Apply one scroll edge
  effect per view. In split view layouts on iPad and Mac, each pane can have
  its own scroll edge effect; in this case, keep them consistent in height
  to maintain alignment.*" In the graph editor's canvas + inspector split,
  each pane may carry its own edge effect, but their seam heights/opacities
  must match — don't let the canvas get a taller or more opaque fade than
  the inspector next to it.
- **Web implementation, both styles built from the same two primitives:** a
  `mask-image: linear-gradient(...)` fade on the scrolling content plus a
  `backdrop-filter: blur()` strip at the seam — automatic/hard uses a
  shorter, more opaque ramp (veil alpha ~0.85+, tuned per §5's "reduce
  tinted backgrounds" rule so it still reads as *edge treatment*, not a
  tinted bar); soft uses a longer, lower-alpha ramp. (Apple's Scroll views
  page shows labeled screenshots of "Hard scroll edge effect" and "Soft
  scroll edge effect" without further descriptive prose distinguishing them
  beyond what's quoted above — the opacity/length mapping here is Holos's
  own translation, not a literal Apple spec, and should be tuned visually
  against real content rather than treated as exact numbers.)
- Where scrolling content currently sits under a toolbar with *no* edge
  treatment today (check `operations.html`, `dashboard.html`, `inbox.html`
  tables under sticky headers), treat that as a gap against this HIG page,
  not an existing decision worth preserving.

---

## 6. Sidebars

- Max two hierarchy levels before switching to disclosure controls
  (`.sidebar-details` already exists for this — extend its use rather than
  deepening the tree).
- Icons take the accent color (`--product-signal`) by default; a fixed
  non-accent color is reserved for something that needs to stand out from
  every other sidebar icon (e.g. a compliance/danger badge) — not decoration.
- Sidebar floats above content; content should visually continue underneath
  it rather than hard-cutting at its edge. Web approximation of Apple's
  background-extension-effect: extend the panel behind it with a blurred,
  mirrored strip of the adjacent content rather than a flat matte panel —
  optional polish, skip if it doesn't fit the existing layout without a
  rewrite.
- If the sidebar has a scrolling body under its header/toolbar (long agent
  list, long node inspector), apply §5.4's scroll edge effect at that seam
  the same way a toolbar would — sidebars aren't exempt just because
  they're vertical.
- Collapse/expand state persists (already implemented via
  `.sidebar-collapse`/`.sidebar-expand`) — keep it, don't regress it.
- Never place primary actions or critical status at the very bottom edge of
  a tall sidebar — people scroll past it.

---

## 7. Buttons — role, hit region, and the glass-on-glass fix

New section: the current prompt covered *toolbar* buttons anatomically but
had no dedicated rules for button sizing, press states, roles, or how a
button should render when it already lives inside a glass ancestor. This
closes that gap.

### 7.1 Hit region & press state

- "*a button needs a hit region of at least 44x44 pt... to ensure that
  people can select it easily, whether they use a fingertip, a pointer,
  their eyes, or a remote*" — Buttons. Note this explicitly names **a
  pointer** as one of the covered interaction modes, not just touch — see
  §12's precedence note reconciling this with WCAG's smaller number. Apply
  44×44 as the *target* hit region for every icon-only button in Holos
  toolbars/sidebars/inspectors, even where the visible glyph is smaller —
  pad the clickable box, not just the visual size.
- "*Always include a press state for a custom button. Without a press
  state, a button can feel unresponsive...*" — every custom Holos button
  (`.graph-editor-toolbar` buttons, sidebar collapse toggles, React-Flow
  controls) needs an explicit `:active` state distinct from `:hover`; audit
  for any button relying on `:hover` alone, since that fails for touch and
  keyboard activation entirely.

### 7.2 Prominence ceiling

"*Keep the number of prominent buttons to one or two per view. Presenting
too many prominent buttons increases cognitive load...*" — Buttons. Apple's
actual ceiling is two. Holos's existing `--lg-tint-reserved` token (§0 rule
3, §3, §8) already enforces one, which sits inside Apple's band — **keep
the tighter number as house style rather than loosening to two.** Where a
view genuinely needs a second emphasized action (e.g. "Save" plus a
secondary "Save as draft"), the correct move per Buttons is style, not a
second tint: "*Use style — not size — to visually distinguish the preferred
choice among multiple options.*" Give the second action an outlined/bordered
treatment using existing neutral tokens, never a second color pull from
`--product-signal` or any other accent.

### 7.3 Role system

Apple defines four button roles; map every actionable Holos button to one
of them and let the role decide styling, not ad hoc class names:

- **Normal** — no specific semantic meaning; default treatment.
- **Primary** — "*the default button — the button people are most likely to
  choose*"; only a Primary-role button may claim `--lg-tint-reserved`.
  "*Assign the primary role to the button people are most likely to
  choose. When a primary button responds to the Return key, it makes it
  easy for people to quickly confirm their choice.*"
- **Cancel** — cancels the current action; neutral treatment.
- **Destructive** — "*performs an action that can result in data
  destruction*" (delete agent, delete integration, purge call log, remove
  data source, etc.); styled with `--product-danger`, never the accent tint.

**Hard rule, quoted exactly:** "*Don't assign the primary role to a button
that performs a destructive action, even if that action is the most likely
choice. Because of its visual prominence, people sometimes choose a primary
button without reading it first. Help people avoid losing content by
assigning the primary role to nondestructive buttons.*" Concrete Holos audit
target: any delete/remove confirmation dialog that currently renders its
confirm button with the primary/tinted treatment must switch to
`--product-danger`, never `--lg-tint-reserved` — regardless of which button
a user is statistically most likely to click.

### 7.4 Anti glass-on-glass (visionOS rule, translated for Holos)

Apple's visionOS guidance for buttons is spatial, but the underlying
principle — don't stack a full glass treatment on top of another glass
surface — is exactly the Backdrop Root problem this document already flags
in §9.1, just stated from the button's point of view:

> "*When a button appears on top of a glass window, use the thin material
> as the button's background. When a button appears floating in space, use
> the glass material for its background.*" — Buttons, visionOS platform
> considerations.

Holos has no z-depth, but the mapping is direct: a button that already sits
inside an established glass region (toolbar, sidebar, inspector) is "on top
of a glass window," and a button with no glass ancestor floating directly
over raw content is "floating in space." Concretely:

- Buttons inside `.graph-editor-toolbar`, `.agent-sidebar`, `.node-inspector`,
  `.test-panel`, `.simulation-panel`, `.trigger-bar` — anywhere already
  classified as functional glass in §1 — get the **thin** treatment: a
  semi-transparent fill using `--lg-button-thin-fill` (a reduced-alpha slice
  of `--lg-veil-base`, not a new blur) and a hairline border
  (`--lg-button-thin-border`). **No `backdrop-filter` of their own.** This is
  the same constraint §9.1 already derives from the CSS spec's Backdrop Root
  behavior — this section just gives it a design name and a token.
- Only a button with **no glass ancestor**, floating directly over content,
  is a candidate for its own full glass treatment (its own
  `backdrop-filter`) — e.g. a hypothetical floating action button placed
  directly over the graph canvas, if Holos ever adds one. Today, audit
  suggests no such button exists yet; this rule exists so one isn't added
  incorrectly later, stacked on top of `.graph-editor-toolbar`'s glass.

---

## 8. Color discipline

- Liquid Glass "*has no inherent color, and instead takes on colors from the
  content directly behind it*" by default — resting glass stays neutral;
  don't pre-tint idle surfaces.
- Exactly one tint reservation per view, applied to the background of the
  single prominent action (already the pattern for `--product-signal` CTAs
  — audit for any second tinted button per screen and remove the extra
  tint). See §7.2 for how this relates to Apple's actual one-or-two ceiling.
- Text/symbols on structural glass stay monochromatic
  (`--product-text`/`--product-muted`), not colored, even when the glass
  itself is tinted.
- "*Avoid using the same color to mean different things*" — `--product-signal`
  means primary action or "selected." Don't reuse it for decoration.

### 8.1 Dark Mode contrast and transparency rules

- **Stronger contrast target for custom colors:** "*make sure the contrast
  ratio between colors is no lower than 4.5:1. For custom foreground and
  background colors, strive for a contrast ratio of 7:1, especially in
  small text. This ratio ensures that your foreground content stands out
  from the background...*" — Dark Mode.
  > **Precedence note:** WCAG 2.2's 1.4.3 (§12) sets **4.5:1** as the AA
  > *testable, pass/fail* floor — that's the number a conformance check
  > gates on. Apple's Dark Mode guidance asks for **7:1** on *custom*
  > foreground/background pairs, which is more stringent but is a design
  > recommendation, not an accessibility conformance requirement. Resolve
  > this by treating **7:1 as the Holos design target** for any custom-color
  > text on glass (most of Holos, since almost nothing here uses pure system
  > colors) and **4.5:1 as the absolute non-negotiable minimum** enforced by
  > the §12/§14 acceptance tests. Don't report 7:1 as if WCAG required it —
  > it doesn't — but don't ship at exactly 4.5:1 when 7:1 is reachable
  > either.
- **Transparency only in a neutral, non-colored state:** "*add transparency
  only to a custom component that has a visible background or bezel, and
  only when the component is in a neutral state, such as a state that
  doesn't use color. You don't want to add transparency when the component
  is in a state that uses color, because doing so can cause the component's
  color to fluctuate...*" — Dark Mode (macOS desktop-tinting rationale).
  Concrete Holos rule, refining §7's "text stays monochromatic on glass"
  note: it isn't just text — a control's *container* should shed its
  translucency when it enters a meaningful colored state. A success/danger
  badge, a selected sidebar row, or a button in its accent-tinted state
  should firm up to a solid or near-opaque fill for that state rather than
  keeping the resting glass's alpha; only the neutral/idle state gets to
  stay translucent. Don't let color and translucency co-vary on the same
  element — that's exactly the fluctuation Apple is warning against.
- **Validates the existing token pair:** Dark Mode's iOS/iPadOS guidance —
  "*the system uses two sets of background colors — base and elevated — to
  enhance the perception of depth when one dark interface is layered above
  another... Prefer the system background colors*" — maps directly onto
  Holos's existing `--product-panel` (base) / `--product-panel-raised`
  (elevated) pair. No new token needed here; this is confirmation the
  existing architecture already matches the pattern, not a gap.
- **Bright media behind glass:** see §2's cross-reference — "soften the
  color of white backgrounds" behind Clear glass surfaces is the same
  concern as the 35% scrim rule already specified there.
- Test Increased Contrast and Reduced Transparency **together**, not just
  separately: "*Test your content to make sure that it remains comfortably
  legible in both appearance modes. For example, in Dark Mode with Increase
  Contrast and Reduce Transparency turned on (both separately and
  together)...*" — fold this combined case into §14's Definition of Done.

---

## 9. Performance discipline (grounded in the actual CSS spec)

### 9.1 Backdrop Root & one-`backdrop-filter`-per-region

From CSS Filter Effects Level 2: an element with a non-`none`
`backdrop-filter` becomes its own **Backdrop Root** — a nested descendant's
`backdrop-filter` cannot see past it. The exact formal definition, in full:

> "*A Backdrop Root is formed, anywhere in the document, by an element in
> any of the following scenarios: The root element of the document (HTML).
> An element with a filter property other than 'none'. An element with an
> opacity value less than 1. An element with mask, mask-image, mask-border,
> or clip-path properties with values other than 'none'. An element with a
> backdrop-filter value other than 'none'. An element with a mix-blend-mode
> value other than 'normal'. An element with a will-change value specifying
> any property that would create a Backdrop Root on non-initial value.*"

This isn't a style guideline, it's how the compositor works: nested blur is
both wasted GPU cost and produces an incorrect/flat result. The spec's own
stated rationale for this containment boundary:

> "*Performance would also be an issue, if backdrop-filter and
> mix-blend-mode were defined to filter 'everything' that comes before them
> on the page. Each application of backdrop-filter or mix-blend-mode would
> require a separate rendering pass, to temporarily finish any
> partially-complete stacking contexts, and get the 'final' output that
> would appear behind each element. That would double the required
> rendering time, and would potentially require twice the memory usage and
> GPU bandwidth to store the intermediate graphics texture...*"

Rule: **one `backdrop-filter` per glass region**; every internal
button/badge/pill inside it inherits the parent's blurred backdrop visually
via a semi-transparent fill, never its own `backdrop-filter` (this is the
same rule §7.4 states from the button's point of view, with tokens). Also
note: setting `opacity < 1`, a `mask`/`clip-path`, or a non-`normal`
`mix-blend-mode` on an *ancestor* of a glass element also creates a nearer
Backdrop Root, which can silently change/limit what the glass actually shows
through it — worth checking for on any glass element nested under an
animated-opacity wrapper (e.g. a fade-in container).

From spec: `blur()` uses `edgeMode='mirror'` at the clipped border box
(expect a soft mirrored edge, not a hard cutoff), and the effect is only
visible where the element itself has semi-transparent regions — a glass
panel at `alpha: 1` will show zero blur regardless of the `backdrop-filter`
value, which is worth an explicit lint/test. `backdrop-filter`'s own formal
definition confirms filters compose left-to-right as written: "*If the value
of the backdrop-filter property is none then there is no filter effect
applied. Otherwise, the list of functions are applied in the order
provided.*" — order matters, e.g. `blur()` then `saturate()` is not the same
result as the reverse.

An element with a non-`none` `backdrop-filter` also "*results in the
creation of both a stacking context and a Containing Block for absolute and
fixed position descendants*" — relevant for z-index layering and for
positioning any glare/specular pseudo-element inside a glass card.

### 9.2 Exact filter-function syntax (verbatim, CSS Filter Effects Level 2)

Beyond `blur()`, every function usable in a `backdrop-filter`
`<filter-value-list>` has this exact grammar (all disallow negative values;
several clamp above 100%/1 rather than erroring):

```
blur()        = blur( <length>? )                                  — no negative values
brightness()  = brightness( [ <number> | <percentage> ]? )          — no negative values
contrast()    = contrast( [ <number> | <percentage> ]? )            — no negative values
drop-shadow() = drop-shadow( [ <color>? && <length>{2,3} ] )        — no negative values
grayscale()   = grayscale( [ <number> | <percentage> ]? )           — no negative values; >100% clamps to 1
hue-rotate()  = hue-rotate( [ <angle> | <zero> ]? )                 — not normalized past 360deg (animation-safe)
invert()      = invert( [ <number> | <percentage> ]? )              — no negative values; >100% clamps to 1
opacity()     = opacity( [ <number> | <percentage> ]? )             — no negative values; >100% clamps to 1
saturate()    = saturate( [ <number> | <percentage> ]? )            — no negative values; unbounded above 100%
sepia()       = sepia( [ <number> | <percentage> ]? )               — no negative values; >100% clamps to 1
```

Notes relevant to Holos's glass tokens:
- `saturate()` is the signature ingredient of the iOS-style liquid-glass
  look (`backdrop-filter: blur(20px) saturate(180%)` is the canonical
  shape) and is explicitly unbounded above 100% — `--lg-saturate` can safely
  exceed 1 without the spec clamping it.
- `hue-rotate()`'s explicit non-normalization ("*Implementations must not
  normalize this value in order to allow animations beyond 360deg*") is
  only relevant if Holos ever animates a hue rotation continuously; not
  currently used, noted for completeness.
- `drop-shadow()` takes 2–3 `<length>` values (offset-x, offset-y, optional
  blur radius) plus an optional color — not currently used inside any
  `backdrop-filter` in this codebase; noted since it's the one function in
  the list shaped differently from the rest (a shadow, not a global
  adjustment).
- The filter-effects-2 spec text does not use the word "isolation" anywhere,
  so no exact quote exists on `backdrop-filter`'s interaction with the CSS
  `isolation` property — don't invent a rule there.

---

## 10. Motion — Apple's specific reduced-motion techniques, not a blanket kill switch

Under `prefers-reduced-motion: reduce`, Accessibility specifies:
tighten animation springs to reduce bounce; track animations directly with
gestures rather than free-running easing; never animate z-axis/depth;
replace x/y/z transitions with plain fades; **never animate into or out of a
blur**. Concretely: `.status-toast`/menu/popover enter-exit should switch
from transform+opacity to opacity-only under this query, and any
`backdrop-filter` transition (blur radius changing over time) must be
removed entirely, not just slowed — animating blur is explicitly called out
as something to avoid, reduced-motion or not, since it's also a performance
sink (see §9.1's rendering-cost rationale — an animated blur radius means
repeated expensive passes, not a one-time cost).

---

## 11. Pointer & hover gating for specular/interactive glass effects

New section: if Holos ever implements a pointer-following specular
highlight, glare, or magnification effect on a glass surface (a common
"liquid glass" flourish), it must be gated by input capability, not assumed
available. From Media Queries Level 5:

- **`pointer`** — "*the pointer feature is used to query about the
  presence and accuracy of a pointing device such as a mouse for the
  primary input mechanism*"; values `none` (no pointing device), `coarse`
  (limited-accuracy pointer, e.g. touch), `fine` (accurate pointer, e.g.
  mouse/trackpad). Syntax: `@media (pointer: coarse) { ... }`.
- **`hover`** — "*The hover media feature describes whether the primary
  pointing device can hover over elements.*" `none`: "*The primary pointing
  device cannot hover, or there is no pointing device.*" `hover`: "*The
  primary pointing device can hover over elements.*" Syntax:
  `@media (hover: hover) { ... }`.
- **`any-pointer` / `any-hover`** — the same two concepts but testing *all*
  available input mechanisms rather than just the primary/active one
  (relevant on a hybrid touchscreen laptop where the active input might be
  touch but a trackpad is also present). Syntax: `@media (any-pointer: fine)`,
  `@media (any-hover: hover)`.

**Concrete Holos rule:** gate any pointer-following specular/glare effect
behind `@media (hover: hover) and (pointer: fine)`. A coarse pointer or a
no-hover device (touchscreen, some styluses) must get the glass surface's
**resting state**, never a highlight stuck at the last-touched position —
there is no hover-exit event to clear it on such devices, so an ungated
effect will visibly stick. `any-hover`/`any-pointer` are lower-priority
secondary signals (whether to ship the hover-capable code path at all on a
hybrid device); the primary `pointer`/`hover` pair is what should gate the
*active* rendering behavior.

---

## 12. Accessibility acceptance criteria (exact, testable)

Media queries (Media Queries Level 5, exact syntax):
```css
@media (prefers-reduced-transparency: reduce) { /* opaque fallback */ }
@media (prefers-contrast: more) { /* stronger borders + text contrast */ }
@media (prefers-reduced-motion: reduce) { /* fades only, no blur transitions */ }
@media (forced-colors: active) { /* drop custom glass, defer to system colors/borders */ }
@media (hover: hover) and (pointer: fine) { /* pointer-following specular effects only here — see §11 */ }
```
`forced-colors: active` is new scope versus the first pass — currently
unhandled anywhere in `console/src/styles.css`. Note on source confidence:
the `prefers-contrast` value-order and the `forced-colors: none` per-value
prose could not be independently re-verified word-for-word against the live
spec (the fetch used to extract them was truncated) — treat the
`@media (prefers-contrast: more)` and `@media (forced-colors: active)`
syntax above as confirmed, but don't quote per-value prose for those two
features as verbatim spec text elsewhere in Holos docs without re-checking.

### 12.1 WCAG 2.2 criteria that apply directly to floating glass controls

- **1.4.1 Use of Color, A** — "*Color is not used as the only visual means
  of conveying information, indicating an action, prompting a response, or
  distinguishing a visual element.*" Applies to any glass control that
  signals state (active/error/selected) purely by a tint shift on a
  low-contrast blurred background — pair every such shift with a non-color
  cue (icon, underline, shape).
- **1.4.3 Contrast (Minimum), AA** — exact text: "*The visual presentation
  of text and images of text has a contrast ratio of at least 4.5:1, except
  for the following:*" with three exceptions — **Large Text** (≥3:1),
  **Incidental** (inactive components, pure decoration, not visible to
  anyone, or part of a picture with significant other visual content — no
  requirement), **Logotypes** (no requirement). Measure against the glass's
  *resting* composited background, not the flat token color. See §8.1 for
  the precedence note against Dark Mode's 7:1 design target — 4.5:1 (or 3:1
  large/bold) is the pass/fail floor here.
- **1.4.10 Reflow, AA** — "*Content can be presented without loss of
  information or functionality, and without requiring scrolling in two
  dimensions for: Vertical scrolling content at a width equivalent to 320
  CSS pixels; Horizontal scrolling content at a height equivalent to 256 CSS
  pixels. Except for parts of the content which require two-dimensional
  layout for usage or meaning.*" Fixed-size glass cards/panels with baked-in
  blur radii and padding must not force horizontal scrolling at 320px width
  or 400% zoom.
- **1.4.11 Non-text Contrast, AA** — exact text: "*The visual presentation
  of the following have a contrast ratio of at least 3:1 against adjacent
  colors: User Interface Components... Graphical Objects...*" Control
  borders/icons on glass ≥3:1 against whatever's behind the glass — harder
  to guarantee than with opaque UI since the backdrop is variable.
- **1.4.12 Text Spacing, AA** — "*no loss of content or functionality
  occurs by setting... Line height... at least 1.5 times the font size;
  Spacing following paragraphs to at least 2 times the font size; Letter
  spacing... at least 0.12 times the font size; Word spacing to at least
  0.16 times the font size.*" Glass cards/tooltips sized tightly around
  their content (to keep the frost effect visually contained) must still
  accommodate these overrides without clipping.
- **1.4.13 Content on Hover or Focus, AA** — **critical for Holos glass
  popovers/tooltips.** Exact text: "*Where receiving and then removing
  pointer hover or keyboard focus triggers additional content to become
  visible and then hidden, the following are true: Dismissable: A mechanism
  is available to dismiss the additional content without moving pointer
  hover or keyboard focus, unless the additional content communicates an
  input error or does not obscure or replace other content; Hoverable: If
  pointer hover can trigger the additional content, then the pointer can be
  moved over the additional content without the additional content
  disappearing; Persistent: The additional content remains visible until
  the hover or focus trigger is removed, the user dismisses it, or its
  information is no longer valid.*" Exception: "*The visual presentation of
  the additional content is controlled by the user agent and is not
  modified by the author*" (native `title` tooltips are exempt; a custom
  glass tooltip/popover is not). Concrete Holos acceptance test per
  sub-condition: **Dismissable** — Escape closes any glass tooltip/popover
  without moving focus; **Hoverable** — moving the pointer from the trigger
  onto the glass popover itself must not close it; **Persistent** — no
  glass tooltip may auto-timeout while still relevant. All three apply as a
  set to every hover/focus-triggered glass surface in Holos (node
  inspector hover cards, toolbar tooltips, any popover).
- **2.4.7 Focus Visible, AA** — "*Any keyboard operable user interface has
  a mode of operation where the keyboard focus indicator is visible.*"
- **2.4.11 Focus Not Obscured (Minimum), AA** — "*When a user interface
  component receives keyboard focus, the component is not entirely hidden
  due to author-created content.*" A focused control inside or under a
  glass panel must never be entirely hidden by it; z-index and
  scroll-margin need explicit handling — new in 2.2, wasn't checked before.
- **2.4.12 Focus Not Obscured (Enhanced), AAA** — "*When a user interface
  component receives keyboard focus, no part of the component is hidden by
  author-created content.*" Not an AA requirement so not a hard gate, but
  worth the stricter read where cheap: prefer *no part* obscured, not just
  *not entirely* obscured, for any focused control near a glass edge.
- **2.4.13 Focus Appearance, AAA** — "*When the keyboard focus indicator is
  visible, an area of the focus indicator meets all the following: is at
  least as large as the area of a 2 CSS pixel thick perimeter of the
  unfocused component or sub-component, and has a contrast ratio of at
  least 3:1...*" AAA, not required for this pass, but a reasonable design
  target for focus rings drawn on top of glass, where thin/low-contrast
  rings are especially easy to lose against a blurred backdrop.
- **2.5.8 Target Size (Minimum), AA** — exact text: "*The size of the
  target for pointer inputs is at least 24 by 24 CSS pixels, except when:*"
  with five exceptions, in the source spec's own order — **Spacing**
  (undersized targets positioned so a 24px-diameter circle centered on each
  doesn't intersect another target or another undersized target's circle),
  **Equivalent** (the function is achievable through another on-page control
  that meets this criterion), **Inline** (the target is in a sentence or
  otherwise size-constrained by surrounding text's line-height),
  **User Agent Control** (size is determined by the user agent, not the
  author), **Essential** (a particular presentation is essential or legally
  required).

  > **Precedence note (revises the earlier reasoning in this document):**
  > the original draft of this rule assumed Apple's 44×44pt figure was
  > touch-specific and therefore inapplicable to a mouse/keyboard desktop
  > console, and used WCAG's 24px number instead. §7.1's exact Buttons
  > quote undercuts that assumption — Apple's hit-region guidance names "*a
  > pointer*" explicitly as one of the covered input modes, alongside
  > fingertip/eyes/remote. So the two numbers aren't targeting different
  > device classes; they're a **design target vs. a compliance floor** for
  > the same pointer-driven interaction. Resolve as: **44×44 CSS px is the
  > Holos design target** for every interactive glass control's hit region
  > (per §7.1), and **24×24 CSS px (with the five exceptions above) is the
  > absolute minimum** that gates pass/fail acceptance testing. Don't ship
  > at 24px when 44px is reachable, but don't block a release on a control
  > that's ≥24px and covered by a documented exception either.

---

## 13. Scope

**In scope** (authenticated console + all authenticated static pages):
`dashboard.html`, `operations.html`, `knowledge.html`, `integrations.html`,
`settings.html`, `billing.html`, `models.html`, `api-docs.html`,
`live-calls.html`, `voice-demo.html`, `console.html`, `inbox.html`,
`sms-registration.html`, `graph-editor.html` (React console).

**Out of scope**: `signin.html` and any unauthenticated marketing page —
these already have their own established dark-glass identity and weren't
part of the original ask.

This is a **much larger blast radius** than the console-only work already
shipped — it touches 13 hand-authored static HTML pages plus their own CSS,
not just the Vite-built console bundle. Each page needs its own pass, not a
single shared stylesheet swap, since several predate the `--lg-*` tokens
entirely.

---

## 14. Definition of done (testable with the tools actually available here)

- Every glass surface: computed `backdrop-filter` is non-`none`; every
  content surface (tables, graph nodes, transcript turns): computed
  `backdrop-filter` is exactly `none`.
- Every button inside a glass region (§7.4): computed `backdrop-filter` is
  `none` on the button itself — only its glass ancestor carries the filter.
- Every interactive glass target: hit region ≥44×44 CSS px where feasible,
  never below 24×24 CSS px without a documented §12.1 (2.5.8) exception.
- Every custom button: has a distinct `:active`/press state, not just
  `:hover` (§7.1).
- No delete/destructive confirm button uses `--lg-tint-reserved` /
  `--product-signal` (§7.3) — it uses `--product-danger` or neutral only.
- Any pointer-following specular/glare effect only renders under
  `(hover: hover) and (pointer: fine)` (§11) — verify by emulating a coarse
  pointer / touch profile and confirming the effect falls back to resting
  state, not a stuck highlight.
- Any custom-color text on glass: contrast checked against both the 4.5:1
  WCAG floor and the 7:1 Dark Mode target (§8.1/§12.1), with the shortfall
  (if any) an explicit, acknowledged tradeoff rather than an oversight.
- Any glass tooltip/popover: passes all three 1.4.13 sub-conditions —
  dismissable via Escape without losing focus, hoverable (pointer can move
  onto it without it closing), persistent (no silent auto-timeout).
- Toggle `prefers-reduced-transparency: reduce` in the browser pane
  (`resize_window` supports color-scheme emulation; transparency emulation
  needs a manual CSS class fallback per §12) → every glass surface renders
  opaque, nothing unreadable.
- Toggle `prefers-reduced-motion: reduce` → no element still transitions
  `backdrop-filter`/`transform` on hover; only opacity fades remain.
- Toggle Increased Contrast **and** Reduced Transparency together (§8.1) —
  not just each in isolation — and confirm legibility holds, per Dark Mode's
  explicit call-out that the combination can behave differently than either
  alone.
- No horizontal scroll on the page body at 1280×800 and 1024×768
  (`resize_window` + `read_page`), and no 2D scroll requirement at 320 CSS
  px width per 1.4.10.
- Full backend suite still green (`mvn test`), no regressions to existing
  flows — this stays a purely additive CSS/token change, matching the
  original constraint ("don't break any flow, or any code present").

---

## 15. What this prompt is *not*

This is a planning/spec document, not an instruction to start editing 13
pages right now. Given the scope jump from "console only" (already shipped,
reviewed) to "every authenticated route," confirm before execution — ideally
one page at a time, verified live between each, the same way the console
pass was done.