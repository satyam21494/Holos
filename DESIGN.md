---
name: Holos
description: A liquid signal observatory for governed AI voice conversations.
colors:
  signal-black: "#050608"
  panel-black: "#11151b"
  ice-surface: "#edf5f2"
  near-white: "#fbfdfc"
  primary-text: "#f4f7f6"
  muted-text: "#9aa8b1"
  signal-cyan: "#55ddff"
  signal-coral: "#ff7594"
  signal-amber: "#ffb340"
  action-lime: "#e6ff63"
  live-green: "#60e6ad"
typography:
  display:
    fontFamily: "Manrope, Arial, sans-serif"
    fontSize: "88px"
    fontWeight: 530
    lineHeight: 0.98
    letterSpacing: "0"
  headline:
    fontFamily: "Manrope, Arial, sans-serif"
    fontSize: "50px"
    fontWeight: 500
    lineHeight: 1.08
    letterSpacing: "0"
  title:
    fontFamily: "Manrope, Arial, sans-serif"
    fontSize: "36px"
    fontWeight: 530
    lineHeight: 1.1
    letterSpacing: "0"
  body:
    fontFamily: "Manrope, Arial, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 1.7
    letterSpacing: "0"
  label:
    fontFamily: "Manrope, Arial, sans-serif"
    fontSize: "11px"
    fontWeight: 600
    lineHeight: 1.5
    letterSpacing: "0"
  data:
    fontFamily: "SFMono-Regular, Consolas, monospace"
    fontSize: "9px"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0"
rounded:
  instrument: "8px"
  control: "24px"
  status: "50%"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "24px"
  xl: "32px"
  2xl: "48px"
  3xl: "64px"
  section-mobile: "92px"
  section-desktop: "128px"
components:
  button-primary:
    backgroundColor: "{colors.action-lime}"
    textColor: "{colors.signal-black}"
    typography: "{typography.label}"
    rounded: "{rounded.control}"
    padding: "0 22px"
    height: "48px"
  button-quiet:
    backgroundColor: "rgba(7, 9, 12, 0.34)"
    textColor: "{colors.near-white}"
    typography: "{typography.label}"
    rounded: "{rounded.control}"
    padding: "0 22px"
    height: "48px"
  liquid-instrument:
    backgroundColor: "rgba(10, 13, 17, 0.76)"
    textColor: "{colors.primary-text}"
    rounded: "{rounded.instrument}"
    padding: "24px"
  navigation:
    backgroundColor: "rgba(7, 9, 12, 0.84)"
    textColor: "{colors.near-white}"
    typography: "{typography.label}"
    rounded: "{rounded.instrument}"
    padding: "0 12px"
    height: "58px"
  operational-card:
    backgroundColor: "{colors.panel-black}"
    textColor: "{colors.primary-text}"
    rounded: "{rounded.instrument}"
    padding: "24px"
---

# Design System: Holos

## Overview

**Creative North Star: "Liquid Signal Observatory"**

Holos makes an AI voice conversation visible as a governed signal. The system alternates near-black operational stages with ice-white editorial bands, using bounded liquid glass only where the interface is representing a real instrument, policy surface, or system state.

The visual voice is precise, alive, and enterprise-ready. The page should feel like a production conversation system under observation, not an AI-themed marketing template. Signal motion explains listening, routing, state, or continuity; it is never ambient decoration without product meaning.

**Key Characteristics:**
- Conversation-first imagery rendered through signal fields, waveforms, routes, and operating consoles.
- Strong black and ice-white contrast with cyan, coral, amber, lime, and green used as distinct signals.
- Editorial headlines paired with compact operational telemetry.
- Liquid glass constrained to functional instruments and overlays.
- Transparent product evidence in place of invented logos, testimonials, or commercial claims.

## Colors

The palette combines a neutral observatory base with a multi-signal spectrum. No single accent color should dominate the experience.

### Primary
- **Action Lime** (`#e6ff63`): Primary actions, active route points, and the most important resolved state.
- **Signal Cyan** (`#55ddff`): Voice, connection, focus, and developer-facing system paths.

### Secondary
- **Signal Amber** (`#ffb340`): Human judgment, operational attention, and warm signal depth.
- **Signal Coral** (`#ff7594`): Transcript energy, risk context, and contrast within signal visualizations.
- **Live Green** (`#60e6ad`): Live sessions, healthy runtime state, and positive completion.

### Neutral
- **Signal Black** (`#050608`): Primary dark stage.
- **Panel Black** (`#11151b`): Instrument and console surfaces.
- **Ice Surface** (`#edf5f2`): Editorial and explanatory bands.
- **Near White** (`#fbfdfc`): High-emphasis text and light surfaces.
- **Muted Text** (`#9aa8b1`): Supporting text on dark surfaces.

### Named Rules

**The Signal Separation Rule.** Cyan means connection, lime means action, green means live or complete, and amber or coral provide context. Do not collapse these roles into one brand hue.

**The Honest Evidence Rule.** Illustrative values are labeled. Unavailable customer proof is replaced by inspectable product evidence, never fabricated logos or quotes.

## Typography

**Display Font:** Manrope (self-hosted, with Arial fallback)

**Body Font:** Manrope (self-hosted, with Arial fallback)

**Label/Mono Font:** SFMono-Regular with Consolas fallback

**Character:** Manrope gives Holos an open, contemporary enterprise voice without losing warmth. Monospace appears only for events, timestamps, identifiers, and measured system state.

### Hierarchy
- **Display** (530, 88px desktop / 43px phone, 0.98): The literal product offer in the first viewport.
- **Headline** (500, 50px desktop / 36px phone, 1.08): Section-level product statements.
- **Title** (530, 30-36px, 1.1): Instrument, journey, and plan titles.
- **Body** (400, 14-18px, 1.55-1.7): Explanations with a readable maximum measure around 65-75 characters.
- **Label** (600, 9-13px, 1.5): Controls, status labels, and compact console copy.
- **Data** (400, 8-11px, 1.5): Timestamps, events, state codes, and telemetry only.

### Named Rules

**The No Costume Mono Rule.** Monospace labels must describe real data or workflow state. They are not decorative eyebrows.

## Layout

The homepage uses a maximum `1440px` shell with `24px` desktop gutters and `14px` phone gutters. Section composition alternates between editorial split headings, full-width operating instruments, tabbed layers, ordered rows, and genuinely repeated cards. Desktop sections typically use `128-140px` vertical space; phone sections use `92px`.

The responsive system changes composition at `1180px`, `900px`, `640px`, and `390px`. Multi-column tools stack at `900px`; the navigation collapses into a menu; the hero console simplifies; and all primary actions become full-width on phones. Stable heights, grid tracks, and minimum dimensions prevent content and animated state from shifting layout.

## Elevation & Depth

Holos uses tonal layering plus directional, soft-blur depth. Dark instruments combine a one-pixel boundary, subtle inset highlights, and a diffuse downward shadow. Cyan and amber shadows may appear on opposite sides of signal-bearing objects, but never as isolated decorative halos.

### Shadow Vocabulary
- **Instrument Depth** (`inset 1px 1px 0 rgba(255,255,255,.2), inset -1px -1px 0 rgba(255,255,255,.04), 0 28px 80px rgba(0,0,0,.34)`): Primary liquid instruments.
- **Signal Lift** (`-18px 0 46px rgba(255,179,64,.08), 18px 0 46px rgba(85,221,255,.08)`): Selected or featured operational surfaces.
- **Action Lift** (`0 10px 30px rgba(230,255,99,.15)`): Primary action at rest, increasing on hover.

### Named Rules

**The Bounded Glass Rule.** Blur and refraction belong inside an instrument, navigation surface, or operating overlay. Page sections remain solid and readable.

## Shapes

Functional surfaces use an `8px` corner radius and a one-pixel boundary. Command buttons use a `24px` radius because they are compact controls. Circular shapes are reserved for status dots, icon targets, and explicit route nodes. Large decorative orbs and soft background blobs are outside the system.

Diagrams use crisp lines, routes, waveform bars, and rectangular lenses. Cards never nest inside decorative page-section cards.

## Components

### Buttons
- **Shape:** `48px` high with a `24px` control radius.
- **Primary:** Action lime with signal-black text and `22px` horizontal padding.
- **Hover / Focus:** Soft action lift on hover; a `2px` cyan focus ring with `4px` offset.
- **Secondary:** Transparent dark surface with a subtle white boundary and readable white text.

### Cards / Containers
- **Corner Style:** `8px` for instruments, plan cards, evidence panels, and repeated operational items.
- **Background:** Solid panel black by default; liquid transparency only for instrument surfaces.
- **Shadow Strategy:** Use Instrument Depth or Signal Lift, never a hard offset shadow.
- **Border:** One pixel with low-contrast white on dark or muted blue-gray on ice.
- **Internal Padding:** `22-64px`, scaled by information density and viewport.

### Navigation
- **Style:** A fixed three-part liquid-black bar containing brand, concise platform links, login, and one demo action.
- **States:** Lime hover text, cyan focus, and explicit expanded state for menus.
- **Mobile:** A `56px` header with a `44px` menu target and full-width, scrollable menu surface.

### Conversation Instrument

The signature component combines a waveform or signal field, transcript, intent, policy, confidence, route, and outcome. It must label illustrative data and preserve the content when motion or blur is unavailable.

### Hero Operations Console

The first viewport contains one complete illustrative operations surface: navigation rail, session search, KPI summary, confidence trend, live calls, intent topology, and service level. Desktop preserves the full console, tablet reduces secondary topology, and phone retains the KPI summary without shrinking copy below legible sizes.

### Operational Evidence

Dashboards use compact metrics, tables, status dots, route labels, and honest demo captions. Color always pairs with text or state naming.

### Product Evidence Reel

Three full-viewport chapters present voice, governed workflows, and the OCI production path. A single scroll timeline controls chapter state, copy transitions, the progress rail, and a canvas signal field that morphs with product meaning. Copy alternates sides on desktop and moves below the field on phones. Pointer movement may disturb the signal, but wheel and touch scrolling remain native. Reduced-motion mode removes pinning and presents all three chapters as ordinary document sections.

### Motion Contract

Pinned storytelling is limited to the runtime and product evidence sections. Each uses one continuous section-level progress source rather than competing element observers. Transitions favor opacity, translation, clipping, and subtle blur; layout dimensions remain stable. Every animated surface has a readable static state, and no animation blocks navigation or changes document order.

## Do's and Don'ts

### Do:
- **Do** make the live conversation or its operating state the primary visual subject.
- **Do** use Lucide icons or precise CSS geometry with descriptive accessible names.
- **Do** keep controls at least `44px` on touch breakpoints and preserve visible keyboard focus.
- **Do** label synthetic metrics, demos, configurable journeys, and external integration requirements.
- **Do** respect reduced motion and keep all content present before animation initializes.
- **Do** alternate dark operating stages with ice editorial bands to maintain pacing and contrast.

### Don't:
- **Don't** use background video, decorative orbs, bokeh blobs, or generic grid overlays.
- **Don't** use purple as the default AI shorthand or reduce the interface to one hue family.
- **Don't** invent customer logos, testimonials, prices, benchmarks, or certifications.
- **Don't** use monospace as a decorative overline or create unsupported marketing claims.
- **Don't** put page sections inside floating cards or place cards inside other cards.
- **Don't** use liquid glass where the blur has no product or interaction meaning.
