import { animate, inView, stagger } from "motion";

const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
const runtime = {
  reduced: motionPreference.matches,
  workflowTimers: [],
  activeWorkflow: "menu"
};

setupNavigation();
setupScrollProgress();
setupReveals();
setupHeroParallax();
setupServiceLanes();
setupWorkflowExplorer();
setupOperationsConsole();
setupPhoneControls();
setupSignalField();
setupAmbientMotion();

window.lucide?.createIcons();

function setupNavigation() {
  const header = document.querySelector("[data-rs-header]");
  const toggle = document.querySelector("[data-rs-menu-toggle]");
  const links = document.querySelector("[data-rs-nav-links]");
  if (!header) return;

  const updateHeader = () => header.classList.toggle("is-scrolled", window.scrollY > 22);
  updateHeader();
  window.addEventListener("scroll", updateHeader, { passive: true });

  if (!toggle || !links) return;
  const setOpen = (open) => {
    toggle.setAttribute("aria-expanded", String(open));
    toggle.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    links.classList.toggle("is-open", open);
    document.body.classList.toggle("menu-open", open);
    toggle.innerHTML = `<i data-lucide="${open ? "x" : "menu"}"></i>`;
    window.lucide?.createIcons({ nodes: [toggle] });
  };

  toggle.addEventListener("click", () => setOpen(toggle.getAttribute("aria-expanded") !== "true"));
  links.addEventListener("click", (event) => {
    if (event.target.closest("a")) setOpen(false);
  });
  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape" || toggle.getAttribute("aria-expanded") !== "true") return;
    setOpen(false);
    toggle.focus();
  });
}

function setupScrollProgress() {
  const bar = document.querySelector("[data-rs-progress]");
  if (!bar) return;
  let queued = false;
  const update = () => {
    const range = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    bar.style.transform = `scaleX(${Math.min(1, Math.max(0, window.scrollY / range))})`;
    queued = false;
  };
  const request = () => {
    if (queued) return;
    queued = true;
    requestAnimationFrame(update);
  };
  update();
  window.addEventListener("scroll", request, { passive: true });
  window.addEventListener("resize", request, { passive: true });
}

function setupReveals() {
  const revealElements = Array.from(document.querySelectorAll("[data-rs-reveal]"));
  if (!revealElements.length || runtime.reduced) return;
  document.body.classList.add("has-rs-motion");

  revealElements.forEach((element) => {
    inView(element, () => {
      const delay = Number(element.dataset.rsRevealDelay || 0) / 1000;
      animate(
        element,
        {
          opacity: [0, 1],
          transform: ["translateY(28px)", "translateY(0px)"],
          filter: ["blur(6px)", "blur(0px)"]
        },
        { duration: 0.85, delay, ease: [0.16, 1, 0.3, 1] }
      ).finished.then(() => element.classList.add("is-in"));
    }, { amount: 0.13, margin: "0px 0px -8%" });
  });
}

function setupHeroParallax() {
  if (runtime.reduced) return;
  const hero = document.querySelector("[data-rs-hero]");
  const image = document.querySelector("[data-rs-hero-image]");
  const instrument = document.querySelector(".rs-live-line");
  if (!hero || !image) return;

  let queued = false;
  const update = () => {
    const rect = hero.getBoundingClientRect();
    const progress = Math.min(1, Math.max(0, -rect.top / Math.max(1, rect.height)));
    image.style.transform = `translateY(${progress * 24}px) scale(${1.025 + progress * 0.035})`;
    if (instrument && window.innerWidth > 980) instrument.style.transform = `translateY(${progress * 24}px)`;
    queued = false;
  };
  const request = () => {
    if (queued) return;
    queued = true;
    requestAnimationFrame(update);
  };
  update();
  window.addEventListener("scroll", request, { passive: true });
  window.addEventListener("resize", request, { passive: true });
}

function setupServiceLanes() {
  const mosaic = document.querySelector("[data-rs-lane-mosaic]");
  const lanes = Array.from(document.querySelectorAll("[data-rs-lane]"));
  if (!mosaic || !lanes.length) return;

  const selectLane = (selected) => {
    lanes.forEach((lane) => {
      const active = lane === selected;
      lane.classList.toggle("is-active", active);
      lane.setAttribute("aria-expanded", String(active));
    });
    if (!runtime.reduced) {
      const copy = selected.querySelector(".rs-lane-copy");
      if (copy) animate(copy, { opacity: [0, 1], transform: ["translateY(18px)", "translateY(0px)"] }, { duration: 0.55, delay: 0.12, ease: [0.16, 1, 0.3, 1] });
    }
  };

  lanes.forEach((lane) => lane.addEventListener("click", () => selectLane(lane)));
  if (!runtime.reduced) {
    inView(mosaic, () => {
      animate(lanes, { opacity: [0, 1], transform: ["translateY(36px)", "translateY(0px)"] }, { duration: 0.72, delay: stagger(0.07), ease: [0.16, 1, 0.3, 1] });
    }, { amount: 0.18 });
  }
}

function setupWorkflowExplorer() {
  const tabs = Array.from(document.querySelectorAll("[data-rs-workflow-tab]"));
  const panel = document.querySelector("#rs-workflow-panel");
  if (!tabs.length || !panel) return;

  const workflows = {
    menu: {
      code: "menu_faq",
      customer: "“Does the Riverside location have a nut-free dessert tonight?”",
      agent: "“I’ll use the configured Riverside menu source and keep any unavailable detail explicit.”",
      location: "LOC-028 / Riverside",
      trace: [
        ["Understand request", "Question + location captured"],
        ["Resolve location", "Riverside operating context"],
        ["Check tool boundary", "Configured menu source only"],
        ["Record outcome", "Audit event prepared"]
      ],
      result: "Sample menu route completed. No restaurant system was called."
    },
    reservation: {
      code: "reservation_book",
      customer: "“Can I book a patio table for six at the Riverside location tonight?”",
      agent: "“I’ll resolve the location and service window before preparing the approved reservation path.”",
      location: "LOC-028 / Riverside",
      trace: [
        ["Capture party details", "Guests, time, seating preference"],
        ["Resolve location", "Riverside reservation context"],
        ["Check booking scope", "Reservation adapter boundary"],
        ["Record outcome", "Audit event prepared"]
      ],
      result: "Sample reservation route completed. No table was booked."
    },
    order: {
      code: "order_status",
      customer: "“Is my pickup order at the Central location ready yet?”",
      agent: "“I’ll locate the order queue and read only the approved status returned for that location.”",
      location: "LOC-014 / Central",
      trace: [
        ["Capture order reference", "Pickup + location context"],
        ["Resolve location", "Central order queue"],
        ["Check read scope", "Status lookup only"],
        ["Record outcome", "Audit event prepared"]
      ],
      result: "Sample order-status route completed. No order was changed."
    },
    delivery: {
      code: "delivery_issue",
      customer: "“My delivery from the Airport location is missing one item.”",
      agent: "“I’ll attach the order and delivery context, then follow the configured recovery boundary.”",
      location: "LOC-041 / Airport",
      trace: [
        ["Capture delivery issue", "Order + missing item context"],
        ["Resolve location", "Airport delivery path"],
        ["Check recovery scope", "Partner boundary applied"],
        ["Prepare escalation", "Contextual handoff ready"]
      ],
      result: "Sample delivery route completed. No refund or replacement was issued."
    },
    handoff: {
      code: "human_handoff",
      customer: "“I need to speak with the manager about what happened during our visit.”",
      agent: "“I’ll bring in the right location operator with the conversation and visit context attached.”",
      location: "LOC-028 / Riverside",
      trace: [
        ["Recognize judgment need", "Guest recovery intent"],
        ["Resolve location", "Riverside operator queue"],
        ["Redact transcript", "Sensitive context protected"],
        ["Prepare handoff", "Operator context attached"]
      ],
      result: "Sample handoff route completed. No external transfer was placed."
    }
  };

  const fields = {
    code: panel.querySelector("[data-rs-workflow-code]"),
    customer: panel.querySelector("[data-rs-workflow-customer]"),
    agent: panel.querySelector("[data-rs-workflow-agent]"),
    location: panel.querySelector("[data-rs-workflow-location]"),
    state: panel.querySelector("[data-rs-workflow-state]"),
    result: panel.querySelector("[data-rs-workflow-result]"),
    resultBox: panel.querySelector("[data-rs-workflow-result-box]"),
    run: panel.querySelector("[data-rs-run-workflow]"),
    steps: Array.from(panel.querySelectorAll("[data-rs-trace-step]")),
    titles: Array.from(panel.querySelectorAll("[data-rs-trace-title]")),
    copies: Array.from(panel.querySelectorAll("[data-rs-trace-copy]"))
  };

  const clearTimers = () => {
    runtime.workflowTimers.forEach(window.clearTimeout);
    runtime.workflowTimers = [];
  };

  const resetTrace = () => {
    clearTimers();
    fields.steps.forEach((step) => step.classList.remove("is-running", "is-complete"));
    fields.resultBox?.classList.remove("is-complete");
    if (fields.state) fields.state.textContent = "Ready";
    if (fields.result) fields.result.textContent = "No operation has run";
    if (fields.run) fields.run.disabled = false;
  };

  const renderWorkflow = (key, focusPanel = false) => {
    const workflow = workflows[key];
    if (!workflow) return;
    runtime.activeWorkflow = key;
    resetTrace();
    fields.code.textContent = workflow.code;
    fields.customer.textContent = workflow.customer;
    fields.agent.textContent = workflow.agent;
    fields.location.textContent = workflow.location;
    workflow.trace.forEach(([title, copy], index) => {
      if (fields.titles[index]) fields.titles[index].textContent = title;
      if (fields.copies[index]) fields.copies[index].textContent = copy;
    });
    tabs.forEach((tab) => {
      const selected = tab.dataset.rsWorkflowTab === key;
      tab.setAttribute("aria-selected", String(selected));
      tab.tabIndex = selected ? 0 : -1;
      if (selected) panel.setAttribute("aria-labelledby", tab.id);
    });
    if (focusPanel) panel.focus({ preventScroll: true });
  };

  const runTrace = () => {
    resetTrace();
    const workflow = workflows[runtime.activeWorkflow];
    const interval = runtime.reduced ? 45 : 520;
    fields.run.disabled = true;
    fields.state.textContent = "Routing sample";
    fields.result.textContent = "Resolving location and policy boundary";

    fields.steps.forEach((step, index) => {
      runtime.workflowTimers.push(window.setTimeout(() => {
        if (index > 0) {
          fields.steps[index - 1].classList.remove("is-running");
          fields.steps[index - 1].classList.add("is-complete");
        }
        step.classList.add("is-running");
        fields.state.textContent = `Step ${index + 1} of ${fields.steps.length}`;
      }, index * interval));
    });

    runtime.workflowTimers.push(window.setTimeout(() => {
      const finalStep = fields.steps.at(-1);
      finalStep?.classList.remove("is-running");
      finalStep?.classList.add("is-complete");
      fields.state.textContent = "Trace complete";
      fields.result.textContent = workflow.result;
      fields.resultBox?.classList.add("is-complete");
      fields.run.disabled = false;
    }, fields.steps.length * interval));
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => renderWorkflow(tab.dataset.rsWorkflowTab, true));
    tab.addEventListener("keydown", (event) => {
      let targetIndex = index;
      if (event.key === "ArrowRight" || event.key === "ArrowDown") targetIndex = (index + 1) % tabs.length;
      else if (event.key === "ArrowLeft" || event.key === "ArrowUp") targetIndex = (index - 1 + tabs.length) % tabs.length;
      else if (event.key === "Home") targetIndex = 0;
      else if (event.key === "End") targetIndex = tabs.length - 1;
      else return;
      event.preventDefault();
      tabs[targetIndex].focus();
      renderWorkflow(tabs[targetIndex].dataset.rsWorkflowTab);
    });
  });
  fields.run?.addEventListener("click", runTrace);
  renderWorkflow(runtime.activeWorkflow);
}

function setupOperationsConsole() {
  const callButtons = Array.from(document.querySelectorAll("[data-rs-call]"));
  const search = document.querySelector("[data-rs-call-search]");
  const empty = document.querySelector("[data-rs-call-empty]");
  if (!callButtons.length) return;

  const routes = [
    {
      heading: "LOC-028 / RESERVATION",
      status: "POLICY CHECKED",
      transcript: "“Can we move the table to 8:30 tonight?”",
      location: "Riverside",
      locationId: "LOC-028",
      route: "reservation_book",
      resolution: "Change prepared",
      scope: "BOOKING ADAPTER"
    },
    {
      heading: "LOC-014 / ORDER STATUS",
      status: "READ SCOPE READY",
      transcript: "“Is the pickup order under Singh ready yet?”",
      location: "Central",
      locationId: "LOC-014",
      route: "order_status",
      resolution: "Status prepared",
      scope: "ORDER LOOKUP"
    },
    {
      heading: "LOC-041 / DELIVERY ISSUE",
      status: "HANDOFF REQUIRED",
      transcript: "“The order arrived, but one of the meals is missing.”",
      location: "Airport",
      locationId: "LOC-041",
      route: "delivery_issue",
      resolution: "Operator queued",
      scope: "DELIVERY CONTEXT"
    }
  ];

  const fields = {
    heading: document.querySelector("[data-rs-call-heading]"),
    status: document.querySelector("[data-rs-call-status]"),
    transcript: document.querySelector("[data-rs-call-transcript]"),
    location: document.querySelector("[data-rs-call-location]"),
    locationId: document.querySelector("[data-rs-call-location-id]"),
    route: document.querySelector("[data-rs-call-route]"),
    resolution: document.querySelector("[data-rs-call-resolution]"),
    scope: document.querySelector("[data-rs-call-scope]"),
    announcement: document.querySelector("[data-rs-call-announcement]")
  };

  const renderRoute = (index) => {
    const route = routes[index];
    callButtons.forEach((button, buttonIndex) => {
      const selected = buttonIndex === index;
      button.classList.toggle("is-selected", selected);
      button.setAttribute("aria-pressed", String(selected));
    });
    Object.entries(fields).forEach(([key, node]) => {
      if (!node || key === "announcement") return;
      node.textContent = route[key];
    });
    if (fields.announcement) fields.announcement.textContent = `${route.heading}: ${route.route}, ${route.resolution}.`;
    if (!runtime.reduced) animate(document.querySelector(".rs-call-detail"), { opacity: [0.72, 1], transform: ["translateY(8px)", "translateY(0px)"] }, { duration: 0.38, ease: [0.16, 1, 0.3, 1] });
  };

  callButtons.forEach((button, index) => button.addEventListener("click", () => renderRoute(index)));

  search?.addEventListener("input", () => {
    const query = search.value.trim().toLowerCase();
    let visible = 0;
    callButtons.forEach((button) => {
      const matches = !query || button.textContent.toLowerCase().includes(query);
      button.hidden = !matches;
      if (matches) visible += 1;
    });
    empty?.classList.toggle("is-visible", visible === 0);
  });
}

function setupPhoneControls() {
  const phone = document.querySelector(".rs-phone");
  if (!phone) return;
  const buttons = Array.from(phone.querySelectorAll(".rs-phone-actions button"));
  const stateLabel = phone.querySelector(".rs-phone-state");
  const waveform = phone.querySelector(".rs-phone-wave");
  const [muteButton, endButton, transferButton] = buttons;

  muteButton?.setAttribute("aria-pressed", "false");
  muteButton?.addEventListener("click", () => {
    const muted = muteButton.getAttribute("aria-pressed") !== "true";
    muteButton.setAttribute("aria-pressed", String(muted));
    muteButton.setAttribute("aria-label", muted ? "Unmute illustrative call" : "Mute illustrative call");
    waveform?.classList.toggle("is-muted", muted);
    stateLabel.innerHTML = `<i class="rs-live-dot"></i> ${muted ? "Muted / Riverside" : "Listening / Riverside"}`;
  });

  endButton?.addEventListener("click", () => {
    const ended = phone.classList.toggle("is-ended");
    endButton.setAttribute("aria-label", ended ? "Restart illustrative call" : "End illustrative call");
    endButton.innerHTML = `<i data-lucide="${ended ? "rotate-ccw" : "phone-off"}"></i>`;
    stateLabel.innerHTML = `<i class="rs-live-dot"></i> ${ended ? "Call ended / trace retained" : "Listening / Riverside"}`;
    waveform?.classList.toggle("is-muted", ended);
    window.lucide?.createIcons({ nodes: [endButton] });
  });

  transferButton?.addEventListener("click", () => {
    stateLabel.innerHTML = '<i class="rs-live-dot"></i> Operator handoff ready';
    transferButton.setAttribute("aria-pressed", "true");
  });
}

function setupAmbientMotion() {
  if (runtime.reduced) return;
  const bars = Array.from(document.querySelectorAll(".rs-phone-wave i"));
  bars.forEach((bar, index) => {
    animate(bar, { transform: ["scaleY(0.58)", "scaleY(1.12)", "scaleY(0.72)"] }, { duration: 1.15 + (index % 3) * 0.2, delay: index * 0.05, repeat: Infinity, ease: "easeInOut" });
  });
  const orbit = document.querySelector(".rs-location-orbit");
  if (orbit) animate(orbit, { transform: ["rotate(-14deg)", "rotate(346deg)"] }, { duration: 42, repeat: Infinity, ease: "linear" });
}

function setupSignalField() {
  const canvas = document.querySelector("#restaurantSignal");
  const hero = document.querySelector("[data-rs-hero]");
  if (!canvas || !hero) return;
  const context = canvas.getContext("2d");
  if (!context) return;

  const palette = [
    [85, 221, 255],
    [230, 255, 99],
    [255, 179, 64],
    [255, 117, 148],
    [96, 230, 173]
  ];
  let width = 0;
  let height = 0;
  let dpr = 1;
  let nodes = [];
  let frame = 0;

  const resize = () => {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    width = hero.clientWidth;
    height = hero.clientHeight;
    canvas.width = Math.floor(width * dpr);
    canvas.height = Math.floor(height * dpr);
    canvas.style.width = `${width}px`;
    canvas.style.height = `${height}px`;
    context.setTransform(dpr, 0, 0, dpr, 0, 0);
    nodes = [
      { x: width * 0.12, y: height * 0.76, color: palette[0], phase: 0.1 },
      { x: width * 0.31, y: height * 0.72, color: palette[1], phase: 1.2 },
      { x: width * 0.52, y: height * 0.78, color: palette[2], phase: 2.1 },
      { x: width * 0.72, y: height * 0.69, color: palette[3], phase: 3.4 },
      { x: width * 0.9, y: height * 0.74, color: palette[4], phase: 4.2 }
    ];
  };

  const draw = (time = 0) => {
    context.clearRect(0, 0, width, height);
    const amplitude = Math.max(10, Math.min(28, width * 0.018));
    nodes.forEach((node, index) => {
      const [r, g, b] = node.color;
      const drift = runtime.reduced ? 0 : Math.sin(time * 0.0007 + node.phase) * amplitude;
      const y = node.y + drift;
      if (index < nodes.length - 1) {
        const next = nodes[index + 1];
        const nextDrift = runtime.reduced ? 0 : Math.sin(time * 0.0007 + next.phase) * amplitude;
        const nextY = next.y + nextDrift;
        context.beginPath();
        context.moveTo(node.x, y);
        context.bezierCurveTo(node.x + (next.x - node.x) * 0.36, y - 22, node.x + (next.x - node.x) * 0.64, nextY + 22, next.x, nextY);
        context.strokeStyle = `rgba(${r}, ${g}, ${b}, 0.52)`;
        context.lineWidth = 1.2;
        context.stroke();
      }
      context.beginPath();
      context.arc(node.x, y, index === 2 ? 4.2 : 3.2, 0, Math.PI * 2);
      context.fillStyle = `rgba(${r}, ${g}, ${b}, 0.9)`;
      context.fill();
      context.beginPath();
      context.arc(node.x, y, 11, 0, Math.PI * 2);
      context.strokeStyle = `rgba(${r}, ${g}, ${b}, 0.22)`;
      context.stroke();
    });
    if (!runtime.reduced) frame = requestAnimationFrame(draw);
  };

  resize();
  draw();
  window.addEventListener("resize", () => {
    cancelAnimationFrame(frame);
    resize();
    draw();
  }, { passive: true });
}
