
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
    outage: {
      code: "OUTAGE.STATUS",
      customer: "\"The service at my address is out. Do you know what is happening?\"",
      agent: "\"I can check known service signals, share what is confirmed, and request the next approved step when a crew or safety review is needed.\"",
      trace: [
        ["Check service signal", "Outage management lookup"],
        ["Verify location context", "Scope: read status and approved next update"],
        ["Publish audit event", "OutageStatusCommunicated outcome logged"]
      ],
      result: "Sample outage-status trace completed"
    },
    move: {
      code: "MOVE.SERVICE",
      customer: "\"I am moving next week. Can you help me start service at my new address?\"",
      agent: "\"I can capture the approved move details, identify the service window, and route an address exception with the full context attached.\"",
      trace: [
        ["Read move-service requirements", "Service-address lookup"],
        ["Check work-order eligibility", "Scope: approved move request only"],
        ["Publish audit event", "MoveServiceRequested outcome logged"]
      ],
      result: "Sample move-service trace completed"
    },
    billing: {
      code: "BILLING.SUPPORT",
      customer: "\"My bill is higher than I expected. What are my approved next steps?\"",
      agent: "\"I can explain the available account context, offer approved payment paths, and route a dispute to the right team when judgment is needed.\"",
      trace: [
        ["Read account context", "Billing-service lookup"],
        ["Check approved support path", "Scope: explain and route only"],
        ["Publish audit event", "BillingSupportLogged outcome recorded"]
      ],
      result: "Sample billing-support trace completed"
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
      f.result.textContent = `${data[active].result}. No utility account, outage, billing, or work-order action executed.`;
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
    { heading: "UT-4C18 / OUTAGE STATUS", status: "KNOWN EVENT", scope: "OUTAGE STATUS", resolution: "Update path shared", transcript: "Is there an outage at my address?" },
    { heading: "UT-9A72 / MOVE SERVICE", status: "ADDRESS VERIFIED", scope: "MOVE REQUEST", resolution: "Work order prepared", transcript: "Can you start service at my new address?" },
    { heading: "UT-2D30 / BILLING SUPPORT", status: "ACCOUNT CONTEXT READY", scope: "BILLING SUPPORT", resolution: "Payment path explained", transcript: "Can you help me understand my bill?" }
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
