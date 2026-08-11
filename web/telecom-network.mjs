import * as THREE from "three";
import { EffectComposer } from "three/examples/jsm/postprocessing/EffectComposer.js";
import { RenderPass } from "three/examples/jsm/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/examples/jsm/postprocessing/UnrealBloomPass.js";
import { LAND } from "./telecom-globe-data.mjs";

const motionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
const state = { reduced: motionQuery.matches, pointerX: 0, pointerY: 0, targetX: 0, targetY: 0 };

setupNav();
setupProgress();
setupReveals();
setupWorkflows();
setupOperators();
setupHeroGraphic();

window.lucide?.createIcons();

/* ── Navigation ───────────────────────────────────────────── */
function setupNav() {
  const header = document.querySelector("[data-tc-header]");
  const toggle = document.querySelector("[data-tc-menu-toggle]");
  const links = document.querySelector("[data-tc-nav-links]");
  if (!header) return;

  const onScroll = () => header.classList.toggle("is-scrolled", window.scrollY > 20);
  onScroll();
  window.addEventListener("scroll", onScroll, { passive: true });

  if (!toggle || !links) return;
  const setOpen = (open) => {
    toggle.setAttribute("aria-expanded", String(open));
    toggle.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    links.classList.toggle("is-open", open);
    document.body.classList.toggle("menu-open", open);
    const icon = toggle.querySelector("svg");
    if (icon) icon.setAttribute("data-lucide", open ? "x" : "menu");
    window.lucide?.createIcons({ nodes: [toggle] });
  };
  toggle.addEventListener("click", () => setOpen(toggle.getAttribute("aria-expanded") !== "true"));
  links.addEventListener("click", (e) => { if (e.target.closest("a")) setOpen(false); });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && toggle.getAttribute("aria-expanded") === "true") { setOpen(false); toggle.focus(); }
  });
}

/* ── Scroll progress ──────────────────────────────────────── */
function setupProgress() {
  const bar = document.querySelector("[data-tc-progress]");
  if (!bar) return;
  let queued = false;
  const update = () => {
    const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    bar.style.transform = `scaleX(${Math.min(1, Math.max(0, window.scrollY / max))})`;
    queued = false;
  };
  const request = () => { if (queued) return; queued = true; requestAnimationFrame(update); };
  update();
  window.addEventListener("scroll", request, { passive: true });
  window.addEventListener("resize", request, { passive: true });
}

/* ── Reveal on scroll ─────────────────────────────────────── */
function setupReveals() {
  const els = Array.from(document.querySelectorAll("[data-tc-reveal]"));
  document.body.classList.add("tc-motion");
  if (!els.length) return;
  els.forEach((el) => {
    const d = Number(el.dataset.tcRevealDelay || 0);
    if (d) el.style.setProperty("--tc-delay", `${d}ms`);
  });
  if (state.reduced || !("IntersectionObserver" in window)) {
    els.forEach((el) => el.classList.add("is-in"));
    return;
  }
  const obs = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      entry.target.classList.add("is-in");
      obs.unobserve(entry.target);
    });
  }, { threshold: 0.12, rootMargin: "0px 0px -8%" });
  els.forEach((el) => obs.observe(el));
}

/* ── Workflow tabs + trace simulation ─────────────────────── */
function setupWorkflows() {
  const tabs = Array.from(document.querySelectorAll("[data-tc-wf-tab]"));
  const panel = document.querySelector("#tc-wf-panel");
  if (!tabs.length || !panel) return;

  const data = {
    outage: {
      code: "OUTAGE.SUPPORT",
      customer: "“My internet has been down since this morning. Is this a known issue?”",
      agent: "“Let me check the network signal for your area before anything else.”",
      trace: [
        ["Check network signal", "Area-level incident lookup"],
        ["Call diagnostics adapter", "Scope: outage status only"],
        ["Publish audit event", "OutageStatusShared outcome recorded"]
      ],
      result: "Sample outage trace completed"
    },
    troubleshoot: {
      code: "TECHNICAL.SUPPORT",
      customer: "“My connection keeps dropping every few minutes.”",
      agent: "“I can run an approved diagnostic and guide you through a safe first step.”",
      trace: [
        ["Verify account + line", "Service identity confirmed"],
        ["Call diagnostics adapter", "Scope: line health checks only"],
        ["Publish audit event", "DiagnosticRunCompleted outcome recorded"]
      ],
      result: "Sample troubleshooting trace completed"
    },
    change: {
      code: "PLAN.CHANGE",
      customer: "“Can I move to a bigger data plan starting next cycle?”",
      agent: "“I can check eligibility and apply an approved plan change.”",
      trace: [
        ["Check eligibility", "Plan catalogue + account state"],
        ["Call account adapter", "Scope: plan change only"],
        ["Publish audit event", "PlanChanged outcome recorded"]
      ],
      result: "Sample plan-change trace completed"
    }
  };

  const f = {
    code: panel.querySelector("[data-wf-code]"),
    customer: panel.querySelector("[data-wf-customer]"),
    agent: panel.querySelector("[data-wf-agent]"),
    stateLabel: panel.querySelector("[data-wf-state]"),
    result: panel.querySelector("[data-wf-result]"),
    resultBox: panel.querySelector("[data-wf-result-box]"),
    run: panel.querySelector("[data-tc-run-wf]"),
    steps: Array.from(panel.querySelectorAll("[data-tc-trace-step]")),
    titles: Array.from(panel.querySelectorAll("[data-trace-title]")),
    copies: Array.from(panel.querySelectorAll("[data-trace-copy]"))
  };
  let active = "outage";
  let timers = [];

  const reset = () => {
    timers.forEach(clearTimeout);
    timers = [];
    f.steps.forEach((s) => s.classList.remove("is-running", "is-complete"));
    f.resultBox?.classList.remove("is-complete");
    if (f.run) f.run.disabled = false;
    f.stateLabel.textContent = "Ready";
    f.result.textContent = "No operation has run";
  };

  const render = (key, focus = false) => {
    active = key;
    reset();
    const wf = data[key];
    f.code.textContent = wf.code;
    f.customer.textContent = wf.customer;
    f.agent.textContent = wf.agent;
    wf.trace.forEach(([title, copy], i) => {
      if (f.titles[i]) f.titles[i].textContent = title;
      if (f.copies[i]) f.copies[i].textContent = copy;
    });
    tabs.forEach((t) => {
      const sel = t.dataset.tcWfTab === key;
      t.setAttribute("aria-selected", String(sel));
      t.tabIndex = sel ? 0 : -1;
      if (sel) panel.setAttribute("aria-labelledby", t.id);
    });
    if (focus) panel.focus({ preventScroll: true });
  };

  const run = () => {
    reset();
    if (f.run) f.run.disabled = true;
    f.stateLabel.textContent = "Running sample";
    f.result.textContent = "Simulating governed access flow";
    const step = state.reduced ? 20 : 540;
    f.steps.forEach((el, i) => {
      timers.push(setTimeout(() => {
        if (i > 0) { f.steps[i - 1].classList.remove("is-running"); f.steps[i - 1].classList.add("is-complete"); }
        el.classList.add("is-running");
        f.stateLabel.textContent = `Step ${i + 1} of ${f.steps.length}`;
      }, i * step));
    });
    timers.push(setTimeout(() => {
      const last = f.steps.at(-1);
      last?.classList.remove("is-running");
      last?.classList.add("is-complete");
      f.stateLabel.textContent = "Trace complete";
      f.result.textContent = `${data[active].result}. No network or billing operation executed.`;
      f.resultBox?.classList.add("is-complete");
      if (f.run) f.run.disabled = false;
    }, f.steps.length * step));
  };

  tabs.forEach((tab, i) => {
    tab.addEventListener("click", () => render(tab.dataset.tcWfTab, true));
    tab.addEventListener("keydown", (e) => {
      let n = i;
      if (e.key === "ArrowRight" || e.key === "ArrowDown") n = (i + 1) % tabs.length;
      else if (e.key === "ArrowLeft" || e.key === "ArrowUp") n = (i - 1 + tabs.length) % tabs.length;
      else if (e.key === "Home") n = 0;
      else if (e.key === "End") n = tabs.length - 1;
      else return;
      e.preventDefault();
      tabs[n].focus();
      render(tabs[n].dataset.tcWfTab);
    });
  });
  f.run?.addEventListener("click", run);
  render(active);
}

/* ── Operator call switcher ───────────────────────────────── */
function setupOperators() {
  const buttons = Array.from(document.querySelectorAll("[data-tc-call]"));
  if (!buttons.length) return;

  const traces = [
    { heading: "TC-4F21 / OUTAGE", status: "SIGNAL CHECKED", scope: "NETWORK STATUS", resolution: "Update shared", transcript: "Is there an outage in my area right now?" },
    { heading: "TC-2A88 / DIAGNOSTIC", status: "LINE VERIFIED", scope: "LINE HEALTH", resolution: "Diagnostic run", transcript: "My connection keeps dropping." },
    { heading: "TC-9D06 / PLAN CHANGE", status: "ELIGIBILITY CHECKED", scope: "ACCOUNT SERVICE", resolution: "Plan updated", transcript: "Can I upgrade my data plan?" }
  ];
  const f = {
    heading: document.querySelector("[data-tc-call-heading]"),
    status: document.querySelector("[data-tc-call-status]"),
    scope: document.querySelector("[data-tc-call-scope]"),
    resolution: document.querySelector("[data-tc-call-resolution]"),
    transcript: document.querySelector("[data-tc-call-transcript]")
  };
  buttons.forEach((btn, i) => {
    btn.addEventListener("click", () => {
      const t = traces[i];
      buttons.forEach((b) => { b.classList.remove("is-selected"); b.setAttribute("aria-pressed", "false"); });
      btn.classList.add("is-selected");
      btn.setAttribute("aria-pressed", "true");
      Object.entries(f).forEach(([k, node]) => { if (node) node.textContent = t[k]; });
    });
  });
}

/* ── Hero graphic: dotted-Earth globe ─────────────────────────
   A real sphere. Continents are ~3.1k Fibonacci-sampled land
   dots (public-domain Natural Earth land mask); a solid dark
   core occludes the far side so only the near face reads. Axial
   tilt + continuous spin, mouse-drag to rotate with inertia,
   glowing network hubs at real cities joined by connection arcs.
   Fails silent: if WebGL is unavailable the hero is just dark.
   ──────────────────────────────────────────────────────────── */
function setupHeroGraphic() {
  const stage = document.querySelector("[data-tc-canvas-stage]");
  const canvas = document.querySelector("#tcGlobe");
  const hero = document.querySelector("[data-tc-hero]");
  if (!stage || !canvas || !hero || state.reduced) return;

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: "high-performance" });
  } catch { return; }
  renderer.setClearColor(0x050607, 0);
  renderer.outputColorSpace = THREE.SRGBColorSpace;

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(42, 1, 0.1, 100);

  // tilt (fixed axial lean) wraps spin (animated) wraps the globe
  const tilt = new THREE.Group();
  const spin = new THREE.Group();
  tilt.rotation.z = 0.41;   // ~23.5deg axial tilt
  tilt.rotation.x = -0.16;
  tilt.add(spin);
  scene.add(tilt);

  const composer = new EffectComposer(renderer);
  composer.addPass(new RenderPass(scene, camera));
  const bloom = new UnrealBloomPass(new THREE.Vector2(1, 1), 0.7, 0.55, 0.1);
  composer.addPass(bloom);

  const R = 2.6;

  const sprite = (() => {
    const c = document.createElement("canvas");
    c.width = c.height = 64;
    const ctx = c.getContext("2d");
    const g = ctx.createRadialGradient(32, 32, 0, 32, 32, 32);
    g.addColorStop(0, "rgba(255,255,255,1)");
    g.addColorStop(0.35, "rgba(255,255,255,.9)");
    g.addColorStop(0.7, "rgba(255,255,255,.2)");
    g.addColorStop(1, "rgba(255,255,255,0)");
    ctx.fillStyle = g;
    ctx.fillRect(0, 0, 64, 64);
    return new THREE.CanvasTexture(c);
  })();

  // Solid core: same tone as the page, occludes the far-side dots
  const core = new THREE.Mesh(
    new THREE.SphereGeometry(R * 0.985, 48, 48),
    new THREE.MeshBasicMaterial({ color: 0x070a0d })
  );
  spin.add(core);

  // Continents — land dots on the sphere surface
  const count = LAND.length / 3;
  const landPos = new Float32Array(LAND.length);
  const landCol = new Float32Array(LAND.length);
  const landTone = new THREE.Color(0x74b6cc);
  for (let i = 0; i < count; i += 1) {
    const x = LAND[i * 3], y = LAND[i * 3 + 1], z = LAND[i * 3 + 2];
    landPos[i * 3] = x * R;
    landPos[i * 3 + 1] = y * R;
    landPos[i * 3 + 2] = z * R;
    const k = 0.7 + ((i * 12.9898) % 1) * 0.3; // subtle per-dot variance
    landCol[i * 3] = landTone.r * k;
    landCol[i * 3 + 1] = landTone.g * k;
    landCol[i * 3 + 2] = landTone.b * k;
  }
  const landGeo = new THREE.BufferGeometry();
  landGeo.setAttribute("position", new THREE.BufferAttribute(landPos, 3));
  landGeo.setAttribute("color", new THREE.BufferAttribute(landCol, 3));
  const landMat = new THREE.PointsMaterial({
    size: 0.044, map: sprite, vertexColors: true, transparent: true, opacity: 0.95,
    depthWrite: false, depthTest: true, blending: THREE.NormalBlending, sizeAttenuation: true
  });
  spin.add(new THREE.Points(landGeo, landMat));

  // Thin equatorial halo — a single orbit ring for a sense of atmosphere
  const halo = new THREE.Mesh(
    new THREE.RingGeometry(R * 1.06, R * 1.064, 128),
    new THREE.MeshBasicMaterial({ color: 0x45d8ff, transparent: true, opacity: 0.1, side: THREE.DoubleSide })
  );
  halo.rotation.x = Math.PI / 2;
  spin.add(halo);

  // ── Framing + interaction state ──
  let baseX = 3.2, baseScale = 1, frame = 0, visible = true;
  let velY = 0, velX = 0;              // rotation velocity (inertia)
  let dragging = false, lastX = 0, lastY = 0;
  const AUTO = 0.0016;                 // idle spin speed

  const resize = () => {
    const w = Math.max(1, window.innerWidth);
    const h = Math.max(1, window.innerHeight);
    const dpr = Math.min(window.devicePixelRatio || 1, w < 720 ? 1.3 : 1.7);
    renderer.setPixelRatio(dpr);
    renderer.setSize(w, h, false);
    composer.setPixelRatio(dpr);
    composer.setSize(w, h);
    bloom.resolution.set(w, h);
    camera.aspect = w / h;
    camera.fov = w < 720 ? 46 : 42;
    camera.position.set(0, 0, w < 720 ? 8.4 : 7.4);
    // ~20% smaller and pulled inward so the whole sphere sits inside the frame
    baseX = w < 720 ? 0 : w < 1080 ? 1.35 : 1.85;
    baseScale = w < 720 ? 0.66 : w < 1080 ? 0.74 : 0.8;
    tilt.position.set(baseX, w < 720 ? 1.4 : 0.1, 0);
    tilt.scale.setScalar(baseScale);
    camera.updateProjectionMatrix();
  };

  const checkVisible = () => {
    const r = hero.getBoundingClientRect();
    const now = r.bottom > 0 && r.top < window.innerHeight;
    visible = now;
    if (visible && !frame) frame = requestAnimationFrame(render);
  };

  // Drag to rotate
  canvas.addEventListener("pointerdown", (e) => {
    dragging = true;
    lastX = e.clientX;
    lastY = e.clientY;
    canvas.classList.add("is-dragging");
    canvas.setPointerCapture?.(e.pointerId);
  });
  window.addEventListener("pointermove", (e) => {
    if (!dragging) return;
    const dx = e.clientX - lastX;
    const dy = e.clientY - lastY;
    lastX = e.clientX;
    lastY = e.clientY;
    velY = dx * 0.006;
    velX = dy * 0.006;
    spin.rotation.y += velY;
    tilt.rotation.x = Math.max(-0.7, Math.min(0.5, tilt.rotation.x + velX));
    if (!frame) frame = requestAnimationFrame(render);
  });
  const endDrag = (e) => {
    if (!dragging) return;
    dragging = false;
    canvas.classList.remove("is-dragging");
    if (e && e.pointerId != null) canvas.releasePointerCapture?.(e.pointerId);
  };
  window.addEventListener("pointerup", endDrag);
  window.addEventListener("pointercancel", endDrag);

  function render(time) {
    frame = 0;
    const t = time * 0.001;
    if (dragging) {
      // rotation applied live in pointermove
    } else {
      velY += (AUTO - velY) * 0.03;   // ease back to idle spin
      velX *= 0.9;                    // tilt inertia decays
      spin.rotation.y += velY;
      if (Math.abs(velX) > 0.00001) {
        tilt.rotation.x = Math.max(-0.7, Math.min(0.5, tilt.rotation.x + velX));
      }
    }
    composer.render();
    if (!stage.classList.contains("is-ready")) stage.classList.add("is-ready");
    // keep looping while spinning, visible, or drifting
    if (visible && !document.hidden) frame = requestAnimationFrame(render);
  }

  resize();
  checkVisible();
  render(0);
  window.addEventListener("resize", () => { resize(); checkVisible(); }, { passive: true });
  window.addEventListener("scroll", checkVisible, { passive: true });
  document.addEventListener("visibilitychange", () => { if (!document.hidden && visible && !frame) frame = requestAnimationFrame(render); });
}
