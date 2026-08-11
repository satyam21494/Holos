
const motionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
const state = { reduced: motionQuery.matches };

setupNav();
setupProgress();
setupReveals();
setupWorkflows();
setupOperators();

window.lucide?.createIcons();

/* ── Navigation ───────────────────────────────────────────── */
function setupNav() {
  const header = document.querySelector("[data-mn-header]");
  const toggle = document.querySelector("[data-mn-menu-toggle]");
  const links = document.querySelector("[data-mn-nav-links]");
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
  const bar = document.querySelector("[data-mn-progress]");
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
  const els = Array.from(document.querySelectorAll("[data-mn-reveal]"));
  document.body.classList.add("mn-motion");
  if (!els.length) return;
  els.forEach((el) => {
    const d = Number(el.dataset.mnRevealDelay || 0);
    if (d) el.style.setProperty("--mn-delay", `${d}ms`);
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
  const tabs = Array.from(document.querySelectorAll("[data-mn-wf-tab]"));
  const panel = document.querySelector("#mn-wf-panel");
  if (!tabs.length || !panel) return;

  const data = {
    reservation: {
      code: "RESERVATION.BOOK",
      customer: "“I’d like a room for two nights this weekend — do you have availability?”",
      agent: "“I can check live availability and hold a room inside the approved booking path.”",
      trace: [
        ["Check availability", "Reservation engine lookup"],
        ["Call booking adapter", "Scope: hold room only"],
        ["Publish audit event", "ReservationHeld outcome recorded"]
      ],
      result: "Sample reservation trace completed"
    },
    request: {
      code: "GUEST.REQUEST",
      customer: "“Can I get extra towels and a late checkout for room 412?”",
      agent: "“I’ll capture the request with room context and route it to the right team.”",
      trace: [
        ["Capture room context", "Property system lookup"],
        ["Route to housekeeping", "Scope: service request only"],
        ["Publish audit event", "RequestDispatched outcome recorded"]
      ],
      result: "Sample guest-request trace completed"
    },
    folio: {
      code: "FOLIO.SUPPORT",
      customer: "“There’s a charge on my bill I don’t recognise. Can you explain it?”",
      agent: "“I can walk through the approved folio detail and escalate a dispute with context.”",
      trace: [
        ["Read folio detail", "Billing service lookup"],
        ["Check dispute boundary", "Scope: explain only"],
        ["Publish audit event", "FolioReviewed outcome recorded"]
      ],
      result: "Sample folio trace completed"
    }
  };

  const f = {
    code: panel.querySelector("[data-wf-code]"),
    customer: panel.querySelector("[data-wf-customer]"),
    agent: panel.querySelector("[data-wf-agent]"),
    stateLabel: panel.querySelector("[data-wf-state]"),
    result: panel.querySelector("[data-wf-result]"),
    resultBox: panel.querySelector("[data-wf-result-box]"),
    run: panel.querySelector("[data-mn-run-wf]"),
    steps: Array.from(panel.querySelectorAll("[data-mn-trace-step]")),
    titles: Array.from(panel.querySelectorAll("[data-trace-title]")),
    copies: Array.from(panel.querySelectorAll("[data-trace-copy]"))
  };
  let active = "reservation";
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
      const sel = t.dataset.mnWfTab === key;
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
      f.result.textContent = `${data[active].result}. No property or billing operation executed.`;
      f.resultBox?.classList.add("is-complete");
      if (f.run) f.run.disabled = false;
    }, f.steps.length * step));
  };

  tabs.forEach((tab, i) => {
    tab.addEventListener("click", () => render(tab.dataset.mnWfTab, true));
    tab.addEventListener("keydown", (e) => {
      let n = i;
      if (e.key === "ArrowRight" || e.key === "ArrowDown") n = (i + 1) % tabs.length;
      else if (e.key === "ArrowLeft" || e.key === "ArrowUp") n = (i - 1 + tabs.length) % tabs.length;
      else if (e.key === "Home") n = 0;
      else if (e.key === "End") n = tabs.length - 1;
      else return;
      e.preventDefault();
      tabs[n].focus();
      render(tabs[n].dataset.mnWfTab);
    });
  });
  f.run?.addEventListener("click", run);
  render(active);
}

/* ── Operator call switcher ───────────────────────────────── */
function setupOperators() {
  const buttons = Array.from(document.querySelectorAll("[data-mn-call]"));
  if (!buttons.length) return;
  const traces = [
    { heading: "HS-7C40 / RESERVATION", status: "AVAILABILITY CHECKED", scope: "BOOKING HOLD", resolution: "Room held", transcript: "Do you have a room for this weekend?" },
    { heading: "HS-3B18 / GUEST REQUEST", status: "ROOM VERIFIED", scope: "SERVICE REQUEST", resolution: "Team dispatched", transcript: "Can I get a late checkout for 412?" },
    { heading: "HS-9A55 / FOLIO", status: "CHARGE LOCATED", scope: "EXPLAIN ONLY", resolution: "Review queued", transcript: "What is this charge on my bill?" }
  ];
  const f = {
    heading: document.querySelector("[data-mn-call-heading]"),
    status: document.querySelector("[data-mn-call-status]"),
    scope: document.querySelector("[data-mn-call-scope]"),
    resolution: document.querySelector("[data-mn-call-resolution]"),
    transcript: document.querySelector("[data-mn-call-transcript]")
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
