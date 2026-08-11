import * as THREE from "three";

const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

setupNavigation();
setupScrollProgress();
setupReveals();
setupJourney();
setupWorkflows();
setupOperatorSurface();

if (!reducedMotion) {
  setupVaultScene();
}

function setupNavigation() {
  const header = document.querySelector("[data-finance-header]");
  const button = document.querySelector("[data-finance-menu-toggle]");
  const links = document.querySelector("[data-finance-nav-links]");

  if (!header) return;

  const updateHeader = () => header.classList.toggle("is-scrolled", window.scrollY > 24);
  updateHeader();
  window.addEventListener("scroll", updateHeader, { passive: true });

  if (!button || !links) return;

  const setOpen = (open) => {
    button.setAttribute("aria-expanded", String(open));
    button.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    links.classList.toggle("is-open", open);
    document.body.classList.toggle("menu-open", open);
  };

  button.addEventListener("click", () => setOpen(button.getAttribute("aria-expanded") !== "true"));
  links.addEventListener("click", (event) => {
    if (event.target.closest("a")) setOpen(false);
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") setOpen(false);
  });
  window.addEventListener("resize", () => {
    if (window.innerWidth > 960) setOpen(false);
  }, { passive: true });
}

function setupScrollProgress() {
  const progress = document.querySelector("[data-scroll-progress]");
  if (!progress) return;

  let scheduled = false;
  const update = () => {
    const available = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    progress.style.transform = `scaleX(${Math.min(1, Math.max(0, window.scrollY / available))})`;
    scheduled = false;
  };
  const requestUpdate = () => {
    if (scheduled) return;
    scheduled = true;
    window.requestAnimationFrame(update);
  };

  update();
  window.addEventListener("scroll", requestUpdate, { passive: true });
  window.addEventListener("resize", requestUpdate, { passive: true });
}

function setupReveals() {
  const elements = Array.from(document.querySelectorAll("[data-finance-reveal]"));
  if (!elements.length) return;

  if (reducedMotion || !("IntersectionObserver" in window)) {
    elements.forEach((element) => element.classList.add("is-visible"));
    return;
  }

  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      const delay = Number(entry.target.dataset.financeRevealDelay || 0);
      window.setTimeout(() => entry.target.classList.add("is-visible"), delay);
      observer.unobserve(entry.target);
    });
  }, { threshold: 0.14, rootMargin: "0px 0px -8%" });

  elements.forEach((element) => observer.observe(element));
}

function setupJourney() {
  const steps = Array.from(document.querySelectorAll("[data-journey-step]"));
  const stage = document.querySelector("[data-finance-journey-stage]");
  if (!steps.length || !stage) return;

  const fields = {
    number: stage.querySelector("[data-stage-number]"),
    label: stage.querySelector("[data-stage-label]"),
    title: stage.querySelector("[data-stage-title]"),
    copy: stage.querySelector("[data-stage-copy]"),
    event: stage.querySelector("[data-stage-event]"),
    input: stage.querySelector("[data-stage-input]"),
    boundary: stage.querySelector("[data-stage-boundary]"),
    result: stage.querySelector("[data-stage-result]"),
    progress: stage.querySelector("[data-stage-progress]")
  };
  let activeIndex = -1;

  const activate = (index) => {
    const next = Math.max(0, Math.min(steps.length - 1, index));
    if (next === activeIndex) return;
    activeIndex = next;
    const step = steps[next];
    steps.forEach((item, itemIndex) => item.classList.toggle("is-active", itemIndex === next));
    fields.number.textContent = String(next + 1).padStart(2, "0");
    fields.label.textContent = step.dataset.stageLabelValue;
    fields.title.textContent = step.dataset.stageTitleValue;
    fields.copy.textContent = step.dataset.stageCopyValue;
    fields.event.textContent = step.dataset.stageEventValue;
    fields.input.textContent = step.dataset.stageInputValue;
    fields.boundary.textContent = step.dataset.stageBoundaryValue;
    fields.result.textContent = step.dataset.stageResultValue;
    fields.progress.style.width = `${((next + 1) / steps.length) * 100}%`;
    stage.dataset.activeStep = String(next);
  };

  activate(0);

  if (!("IntersectionObserver" in window)) return;
  const observer = new IntersectionObserver((entries) => {
    const visible = entries
      .filter((entry) => entry.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
    if (visible) activate(Number(visible.target.dataset.journeyStep));
  }, { threshold: [0.28, 0.5, 0.72], rootMargin: "-22% 0px -30%" });
  steps.forEach((step) => observer.observe(step));
}

function setupWorkflows() {
  const tabs = Array.from(document.querySelectorAll("[data-workflow-tab]"));
  const panel = document.querySelector("#workflow-panel");
  if (!tabs.length || !panel) return;

  const workflows = {
    card: {
      code: "CARD.BLOCK",
      customer: "\"I cannot find my card. Block it now.\"",
      agent: "\"I can help with that. I will verify your identity before I block the card.\"",
      trace: [
        ["Verify identity", "Step-up authentication required"],
        ["Call card adapter", "Scope: block card only"],
        ["Publish audit event", "CardBlocked outcome recorded"]
      ],
      result: "Sample card-block trace completed"
    },
    balance: {
      code: "BALANCE.READ",
      customer: "\"What is the available balance in my savings account?\"",
      agent: "\"After I verify your session, I can read the available balance without exposing other account details.\"",
      trace: [
        ["Check verified session", "Authentication state required"],
        ["Call account adapter", "Scope: available balance only"],
        ["Publish audit event", "BalanceInquiryCompleted recorded"]
      ],
      result: "Sample balance trace completed"
    },
    loan: {
      code: "LOAN.EMI.READ",
      customer: "\"When is my next EMI and how much will it be?\"",
      agent: "\"I will verify the loan account, retrieve the approved EMI fields, and explain the next payment.\"",
      trace: [
        ["Resolve loan account", "Customer-to-loan mapping checked"],
        ["Call loan adapter", "Scope: EMI details only"],
        ["Publish audit event", "LoanEmiInquiryCompleted recorded"]
      ],
      result: "Sample loan / EMI trace completed"
    }
  };

  const fields = {
    code: panel.querySelector("[data-workflow-code]"),
    customer: panel.querySelector("[data-workflow-customer]"),
    agent: panel.querySelector("[data-workflow-agent]"),
    state: panel.querySelector("[data-workflow-state]"),
    result: panel.querySelector("[data-workflow-result]"),
    run: panel.querySelector("[data-run-workflow]"),
    resultBox: panel.querySelector(".finance-workflow-result"),
    traceSteps: Array.from(panel.querySelectorAll("[data-workflow-trace-step]")),
    traceTitles: [panel.querySelector("[data-trace-one-title]"), panel.querySelector("[data-trace-two-title]"), panel.querySelector("[data-trace-three-title]")],
    traceCopies: [panel.querySelector("[data-trace-one-copy]"), panel.querySelector("[data-trace-two-copy]"), panel.querySelector("[data-trace-three-copy]")]
  };
  let activeKey = "card";
  let timers = [];

  const clearRun = () => {
    timers.forEach((timer) => window.clearTimeout(timer));
    timers = [];
    fields.traceSteps.forEach((step) => step.classList.remove("is-running", "is-complete"));
    fields.resultBox.classList.remove("is-complete");
    fields.run.disabled = false;
    fields.state.textContent = "Ready";
    fields.result.textContent = "No operation has run";
  };

  const render = (key, focus = false) => {
    activeKey = key;
    clearRun();
    const workflow = workflows[key];
    fields.code.textContent = workflow.code;
    fields.customer.textContent = workflow.customer;
    fields.agent.textContent = workflow.agent;
    workflow.trace.forEach(([title, copy], index) => {
      fields.traceTitles[index].textContent = title;
      fields.traceCopies[index].textContent = copy;
    });
    tabs.forEach((tab) => {
      const selected = tab.dataset.workflowTab === key;
      tab.setAttribute("aria-selected", String(selected));
      tab.tabIndex = selected ? 0 : -1;
      if (selected) panel.setAttribute("aria-labelledby", tab.id);
    });
    if (focus) panel.focus({ preventScroll: true });
  };

  const run = () => {
    clearRun();
    fields.run.disabled = true;
    fields.state.textContent = "Running sample";
    fields.result.textContent = "Simulating governed execution";
    const stepDelay = reducedMotion ? 20 : 620;

    fields.traceSteps.forEach((step, index) => {
      timers.push(window.setTimeout(() => {
        if (index > 0) {
          fields.traceSteps[index - 1].classList.remove("is-running");
          fields.traceSteps[index - 1].classList.add("is-complete");
        }
        step.classList.add("is-running");
        fields.state.textContent = `Step ${index + 1} of ${fields.traceSteps.length}`;
      }, index * stepDelay));
    });

    timers.push(window.setTimeout(() => {
      const last = fields.traceSteps.at(-1);
      last.classList.remove("is-running");
      last.classList.add("is-complete");
      fields.state.textContent = "Trace complete";
      fields.result.textContent = `${workflows[activeKey].result}. No bank operation executed.`;
      fields.resultBox.classList.add("is-complete");
      fields.run.disabled = false;
    }, fields.traceSteps.length * stepDelay));
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => render(tab.dataset.workflowTab, true));
    tab.addEventListener("keydown", (event) => {
      let nextIndex = index;
      if (event.key === "ArrowRight" || event.key === "ArrowDown") nextIndex = (index + 1) % tabs.length;
      else if (event.key === "ArrowLeft" || event.key === "ArrowUp") nextIndex = (index - 1 + tabs.length) % tabs.length;
      else if (event.key === "Home") nextIndex = 0;
      else if (event.key === "End") nextIndex = tabs.length - 1;
      else return;
      event.preventDefault();
      const next = tabs[nextIndex];
      render(next.dataset.workflowTab);
      next.focus();
    });
  });
  fields.run.addEventListener("click", run);
  render(activeKey);
}

function setupOperatorSurface() {
  const buttons = Array.from(document.querySelectorAll(".finance-call-list button"));
  const detail = document.querySelector(".finance-trace-detail");
  if (!buttons.length || !detail) return;

  const traces = [
    ["FS-8A31 / CARD BLOCK", "CONFIDENCE 0.94", "My card ending in **** is missing. Please block it."],
    ["FS-2C17 / BALANCE", "CONFIDENCE 0.97", "What is the available balance for account ****?"],
    ["FS-9D22 / LOAN EMI", "CONFIDENCE 0.91", "When is my next EMI for loan ****?"],
    ["FS-6A08 / EXCEPTION", "HUMAN REVIEW", "I need an exception that requires an authorized specialist."]
  ];
  const heading = detail.querySelector(".finance-trace-detail-head span");
  const confidence = detail.querySelector(".finance-trace-detail-head strong");
  const transcript = detail.querySelector(".finance-redacted-line p");

  buttons.forEach((button, index) => {
    button.addEventListener("click", () => {
      buttons.forEach((item) => item.classList.remove("is-selected"));
      button.classList.add("is-selected");
      heading.textContent = traces[index][0];
      confidence.textContent = traces[index][1];
      transcript.textContent = traces[index][2];
    });
  });
}

function setupVaultScene() {
  const stage = document.querySelector(".vault-stage");
  const canvas = document.querySelector("#vaultScene");
  if (!stage || !canvas) return;

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({
      canvas,
      alpha: true,
      antialias: true,
      powerPreference: "high-performance"
    });
  } catch (_error) {
    stage.classList.add("is-fallback");
    return;
  }

  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.6));
  renderer.setClearColor(0x000000, 0);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.12;

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(42, 1, 0.1, 80);
  const vault = new THREE.Group();
  const rotatingCore = new THREE.Group();
  const pointer = { x: 0, y: 0, targetX: 0, targetY: 0 };
  const state = { visible: true, disposed: false, frame: 0, scroll: 0 };

  const cyanMetal = new THREE.MeshPhysicalMaterial({ color: 0x3fc8ee, metalness: 0.78, roughness: 0.2, clearcoat: 0.7, clearcoatRoughness: 0.18 });
  const blueMetal = new THREE.MeshPhysicalMaterial({ color: 0x2f6bff, metalness: 0.82, roughness: 0.24, clearcoat: 0.5 });
  const limeMetal = new THREE.MeshPhysicalMaterial({ color: 0xdfff55, metalness: 0.58, roughness: 0.26, clearcoat: 0.72 });
  const graphite = new THREE.MeshPhysicalMaterial({ color: 0x171e27, metalness: 0.9, roughness: 0.2, clearcoat: 0.8 });
  const porcelain = new THREE.MeshPhysicalMaterial({ color: 0xd9e3e4, metalness: 0.2, roughness: 0.3, clearcoat: 0.75 });
  const coral = new THREE.MeshPhysicalMaterial({ color: 0xff7a72, metalness: 0.52, roughness: 0.24, clearcoat: 0.68 });

  const outerRing = new THREE.Mesh(new THREE.TorusGeometry(3.4, 0.115, 18, 150), cyanMetal);
  outerRing.rotation.set(1.16, 0.1, -0.42);
  rotatingCore.add(outerRing);

  const middleRing = new THREE.Mesh(new THREE.TorusGeometry(2.52, 0.09, 16, 140), limeMetal);
  middleRing.rotation.set(0.52, 1.04, 0.34);
  rotatingCore.add(middleRing);

  const innerRing = new THREE.Mesh(new THREE.TorusGeometry(1.72, 0.08, 16, 120), coral);
  innerRing.rotation.set(1.42, 0.24, 0.78);
  rotatingCore.add(innerRing);

  const aperture = new THREE.Mesh(new THREE.CylinderGeometry(1.06, 1.06, 0.28, 72), graphite);
  aperture.rotation.x = Math.PI / 2;
  rotatingCore.add(aperture);

  const apertureFace = new THREE.Mesh(new THREE.CylinderGeometry(0.82, 0.82, 0.31, 72), porcelain);
  apertureFace.rotation.x = Math.PI / 2;
  rotatingCore.add(apertureFace);

  const signal = new THREE.Mesh(new THREE.OctahedronGeometry(0.34, 2), limeMetal);
  signal.position.z = 0.35;
  rotatingCore.add(signal);

  const plateMaterial = [graphite, blueMetal, porcelain];
  for (let index = 0; index < 3; index += 1) {
    const plate = new THREE.Mesh(roundedPanelGeometry(2.4 - index * 0.18, 1.3 - index * 0.08, 0.13, 0.16), plateMaterial[index]);
    plate.position.set(-2.3 + index * 0.22, -1.65 + index * 0.34, -0.75 - index * 0.28);
    plate.rotation.set(-0.25 + index * 0.08, 0.52, -0.22);
    vault.add(plate);
  }

  const beads = new THREE.Group();
  const beadGeometry = new THREE.SphereGeometry(0.09, 18, 12);
  const beadColors = [cyanMetal, limeMetal, coral, porcelain];
  for (let index = 0; index < 14; index += 1) {
    const angle = (index / 14) * Math.PI * 2;
    const bead = new THREE.Mesh(beadGeometry, beadColors[index % beadColors.length]);
    bead.position.set(Math.cos(angle) * 4.05, Math.sin(angle) * 2.1, Math.sin(angle * 2) * 0.8);
    bead.userData.phase = angle;
    beads.add(bead);
  }

  vault.add(rotatingCore, beads);
  scene.add(vault);

  const ambient = new THREE.HemisphereLight(0xdcecff, 0x05070a, 1.35);
  scene.add(ambient);

  const keyLight = new THREE.DirectionalLight(0xffffff, 3.6);
  keyLight.position.set(-3.5, 6.5, 7.5);
  scene.add(keyLight);

  const cyanLight = new THREE.PointLight(0x4ad8ff, 36, 18, 2);
  cyanLight.position.set(4.8, 2.2, 4.4);
  scene.add(cyanLight);

  const limeLight = new THREE.PointLight(0xdfff55, 24, 14, 2);
  limeLight.position.set(-2.6, -2.5, 4.8);
  scene.add(limeLight);

  const blueLight = new THREE.PointLight(0x2f6bff, 32, 18, 2);
  blueLight.position.set(3.2, -1.5, -1.2);
  scene.add(blueLight);

  const resize = () => {
    const bounds = stage.getBoundingClientRect();
    const width = Math.max(1, bounds.width);
    const height = Math.max(1, bounds.height);
    renderer.setSize(width, height, false);
    camera.aspect = width / height;
    camera.fov = width < 720 ? 50 : width < 1080 ? 47 : 42;
    camera.position.set(0, 0, width < 720 ? 10.6 : 9.6);
    vault.position.set(width < 720 ? 1.6 : width < 1080 ? 2.65 : 3.4, width < 720 ? -2.25 : -0.15, 0);
    vault.userData.baseY = vault.position.y;
    vault.scale.setScalar(width < 720 ? 0.7 : width < 1080 ? 0.83 : 1);
    camera.lookAt(width < 720 ? 0.8 : 1.9, width < 720 ? -1.2 : 0, 0);
    camera.updateProjectionMatrix();
  };

  const updatePointer = (clientX, clientY) => {
    const bounds = stage.getBoundingClientRect();
    pointer.targetX = ((clientX - bounds.left) / Math.max(1, bounds.width) - 0.5) * 2;
    pointer.targetY = ((clientY - bounds.top) / Math.max(1, bounds.height) - 0.5) * 2;
  };

  const handlePointer = (event) => updatePointer(event.clientX, event.clientY);
  const resetPointer = () => { pointer.targetX = 0; pointer.targetY = 0; };
  const updateScroll = () => {
    const bounds = stage.getBoundingClientRect();
    state.scroll = Math.min(1, Math.max(0, -bounds.top / Math.max(1, bounds.height)));
  };

  const render = (time) => {
    if (state.disposed) return;
    const seconds = time * 0.001;
    pointer.x += (pointer.targetX - pointer.x) * 0.045;
    pointer.y += (pointer.targetY - pointer.y) * 0.045;

    rotatingCore.rotation.y = seconds * 0.11 + pointer.x * 0.16 + state.scroll * 0.55;
    rotatingCore.rotation.x = -0.08 + pointer.y * 0.1 + Math.sin(seconds * 0.34) * 0.025;
    rotatingCore.rotation.z = Math.sin(seconds * 0.22) * 0.05;
    beads.rotation.z = -seconds * 0.055;
    beads.children.forEach((bead, index) => {
      bead.scale.setScalar(0.8 + (Math.sin(seconds * 1.4 + bead.userData.phase + index * 0.2) + 1) * 0.18);
    });
    vault.rotation.y = -0.18 + pointer.x * 0.08;
    vault.rotation.x = pointer.y * 0.04;
    vault.position.y = (vault.userData.baseY || 0) + Math.sin(seconds * 0.55) * 0.045;

    renderer.render(scene, camera);
    if (!stage.classList.contains("is-ready")) stage.classList.add("is-ready");
    if (state.visible && !document.hidden) state.frame = window.requestAnimationFrame(render);
  };

  const visibilityObserver = new IntersectionObserver((entries) => {
    const visible = entries.some((entry) => entry.isIntersecting);
    if (visible === state.visible) return;
    state.visible = visible;
    window.cancelAnimationFrame(state.frame);
    if (visible && !document.hidden) state.frame = window.requestAnimationFrame(render);
  }, { rootMargin: "15% 0px" });

  const handleVisibility = () => {
    window.cancelAnimationFrame(state.frame);
    if (!document.hidden && state.visible) state.frame = window.requestAnimationFrame(render);
  };

  const handleContextLost = (event) => {
    event.preventDefault();
    stage.classList.remove("is-ready");
    stage.classList.add("is-fallback");
  };

  const cleanup = () => {
    state.disposed = true;
    visibilityObserver.disconnect();
    window.cancelAnimationFrame(state.frame);
    window.removeEventListener("resize", resize);
    window.removeEventListener("scroll", updateScroll);
    document.removeEventListener("visibilitychange", handleVisibility);
    stage.removeEventListener("pointermove", handlePointer);
    stage.removeEventListener("pointerleave", resetPointer);
    canvas.removeEventListener("webglcontextlost", handleContextLost);
    scene.traverse((object) => object.geometry?.dispose?.());
    [cyanMetal, blueMetal, limeMetal, graphite, porcelain, coral].forEach((material) => material.dispose());
    renderer.dispose();
  };

  resize();
  updateScroll();
  visibilityObserver.observe(stage);
  window.addEventListener("resize", resize, { passive: true });
  window.addEventListener("scroll", updateScroll, { passive: true });
  document.addEventListener("visibilitychange", handleVisibility);
  stage.addEventListener("pointermove", handlePointer, { passive: true });
  stage.addEventListener("pointerleave", resetPointer);
  canvas.addEventListener("webglcontextlost", handleContextLost);
  window.addEventListener("pagehide", cleanup, { once: true });
  state.frame = window.requestAnimationFrame(render);
}

function roundedPanelGeometry(width, height, depth, radius) {
  const x = -width / 2;
  const y = -height / 2;
  const shape = new THREE.Shape();
  shape.moveTo(x + radius, y);
  shape.lineTo(x + width - radius, y);
  shape.quadraticCurveTo(x + width, y, x + width, y + radius);
  shape.lineTo(x + width, y + height - radius);
  shape.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  shape.lineTo(x + radius, y + height);
  shape.quadraticCurveTo(x, y + height, x, y + height - radius);
  shape.lineTo(x, y + radius);
  shape.quadraticCurveTo(x, y, x + radius, y);

  const geometry = new THREE.ExtrudeGeometry(shape, {
    depth,
    bevelEnabled: true,
    bevelSegments: 3,
    steps: 1,
    bevelSize: 0.04,
    bevelThickness: 0.035,
    curveSegments: 18
  });
  geometry.center();
  return geometry;
}
