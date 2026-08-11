import * as THREE from "three";
import { EffectComposer } from "three/examples/jsm/postprocessing/EffectComposer.js";
import { RenderPass } from "three/examples/jsm/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/examples/jsm/postprocessing/UnrealBloomPass.js";

const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
const visualState = {
  reduced: motionPreference.matches,
  activeChapter: 0,
  scroll: 0,
  pointerX: 0,
  pointerY: 0,
  pointerTargetX: 0,
  pointerTargetY: 0
};

setupNavigation();
setupScrollProgress();
setupReveals();
setupCarePath();
setupWorkflows();
setupOperatorSurface();
setupClinicalHelix();

window.lucide?.createIcons();

function setupNavigation() {
  const header = document.querySelector("[data-care-header]");
  const toggle = document.querySelector("[data-care-menu-toggle]");
  const links = document.querySelector("[data-care-nav-links]");
  if (!header) return;

  const updateHeader = () => header.classList.toggle("is-scrolled", window.scrollY > 24);
  updateHeader();
  window.addEventListener("scroll", updateHeader, { passive: true });

  if (!toggle || !links) return;
  let mobileLayout = window.innerWidth <= 960;
  const setOpen = (open) => {
    const collapsed = window.innerWidth <= 960 && !open;
    toggle.setAttribute("aria-expanded", String(open));
    toggle.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    links.classList.toggle("is-open", open);
    links.toggleAttribute("inert", collapsed);
    if (collapsed) links.setAttribute("aria-hidden", "true");
    else links.removeAttribute("aria-hidden");
    document.body.classList.toggle("menu-open", open);
    const icon = toggle.querySelector("svg");
    if (icon) icon.setAttribute("data-lucide", open ? "x" : "menu");
    window.lucide?.createIcons({ nodes: [toggle] });
  };

  toggle.addEventListener("click", () => setOpen(toggle.getAttribute("aria-expanded") !== "true"));
  links.addEventListener("click", (event) => {
    if (event.target.closest("a")) setOpen(false);
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && toggle.getAttribute("aria-expanded") === "true") {
      setOpen(false);
      toggle.focus();
    }
  });
  window.addEventListener("resize", () => {
    const nextMobileLayout = window.innerWidth <= 960;
    if (nextMobileLayout !== mobileLayout) {
      mobileLayout = nextMobileLayout;
      setOpen(false);
    }
  }, { passive: true });
  setOpen(false);
}

function setupScrollProgress() {
  const progress = document.querySelector("[data-care-progress]");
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
  const elements = Array.from(document.querySelectorAll("[data-care-reveal]"));
  if (!elements.length) return;

  elements.forEach((element) => {
    const delay = Number(element.dataset.careRevealDelay || 0);
    element.style.setProperty("--care-reveal-delay", `${delay}ms`);
  });

  document.body.classList.add("care-motion-ready");
  if (visualState.reduced || !("IntersectionObserver" in window)) {
    elements.forEach((element) => element.classList.add("is-visible"));
    return;
  }

  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      entry.target.classList.add("is-visible");
      observer.unobserve(entry.target);
    });
  }, { threshold: 0.14, rootMargin: "0px 0px -8%" });

  elements.forEach((element) => observer.observe(element));
}

function setupCarePath() {
  const chapters = Array.from(document.querySelectorAll("[data-care-chapter]"));
  const railItems = Array.from(document.querySelectorAll("[data-care-sequence-rail] span"));
  if (!chapters.length) return;

  let activeIndex = -1;
  const activate = (index) => {
    const next = Math.max(0, Math.min(chapters.length - 1, index));
    if (next === activeIndex) return;
    activeIndex = next;
    visualState.activeChapter = next;
    chapters.forEach((chapter, chapterIndex) => chapter.classList.toggle("is-active", chapterIndex === next));
    railItems.forEach((item, itemIndex) => item.classList.toggle("is-active", itemIndex === next));
  };

  activate(0);
  if (!("IntersectionObserver" in window)) return;
  const observer = new IntersectionObserver((entries) => {
    const visible = entries
      .filter((entry) => entry.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
    if (visible) activate(Number(visible.target.dataset.careChapter));
  }, { threshold: [0.25, 0.45, 0.68], rootMargin: "-20% 0px -30%" });
  chapters.forEach((chapter) => observer.observe(chapter));
}

function setupWorkflows() {
  const tabs = Array.from(document.querySelectorAll("[data-care-workflow-tab]"));
  const panel = document.querySelector("#care-workflow-panel");
  if (!tabs.length || !panel) return;

  const workflows = {
    book: {
      code: "appointment_book",
      customer: "“I need a dermatology appointment next Tuesday afternoon.”",
      agent: "“I can help find an appointment window. I’ll keep the request inside the approved scheduling path.”",
      trace: [
        ["Understand request", "Specialty and preferred window"],
        ["Check policy boundary", "Administrative workflow only"],
        ["Prepare scheduling request", "No external system called"],
        ["Record outcome", "Audit event prepared"]
      ],
      result: "Sample appointment-booking trace completed"
    },
    reschedule: {
      code: "appointment_reschedule",
      customer: "“Please move my Thursday visit to sometime next week.”",
      agent: "“I’ll use the existing visit reference and prepare a bounded rescheduling request.”",
      trace: [
        ["Resolve visit reference", "Patient reference remains redacted"],
        ["Check change boundary", "Scheduling workflow only"],
        ["Prepare reschedule request", "No calendar update executed"],
        ["Record outcome", "Request event prepared"]
      ],
      result: "Sample rescheduling trace completed"
    },
    faq: {
      code: "clinic_faq",
      customer: "“Where is the imaging department and when does it open?”",
      agent: "“I can answer from configured clinic information and hand off if the request becomes clinical.”",
      trace: [
        ["Ground the question", "Clinic location and hours intent"],
        ["Check answer scope", "Configured information only"],
        ["Prepare grounded response", "No clinical guidance included"],
        ["Record outcome", "FAQ request event prepared"]
      ],
      result: "Sample clinic-FAQ trace completed"
    },
    navigation: {
      code: "care_navigation",
      customer: "“I’m not sure which department can help with my referral.”",
      agent: "“I’ll route the administrative request without interpreting the clinical need.”",
      trace: [
        ["Understand access need", "Referral support intent"],
        ["Exclude clinical judgment", "No diagnosis or treatment advice"],
        ["Prepare service route", "Directory boundary only"],
        ["Record outcome", "Navigation event prepared"]
      ],
      result: "Sample care-navigation trace completed"
    },
    handoff: {
      code: "human_handoff",
      customer: "“I have a care question that needs someone from the clinical team.”",
      agent: "“I’ll connect you with an authorized person and carry the conversation context forward.”",
      trace: [
        ["Detect judgment boundary", "Clinical context recognized"],
        ["Redact transcript", "Sensitive details minimized"],
        ["Prepare handoff context", "Intent and attempted route attached"],
        ["Record outcome", "Human handoff requested"]
      ],
      result: "Sample human-handoff trace completed"
    }
  };

  const fields = {
    code: panel.querySelector("[data-care-workflow-code]"),
    customer: panel.querySelector("[data-care-workflow-customer]"),
    agent: panel.querySelector("[data-care-workflow-agent]"),
    state: panel.querySelector("[data-care-workflow-state]"),
    result: panel.querySelector("[data-care-workflow-result]"),
    resultBox: panel.querySelector(".care-workflow-result"),
    run: panel.querySelector("[data-run-care-workflow]"),
    traceSteps: Array.from(panel.querySelectorAll("[data-care-trace-step]")),
    traceTitles: Array.from(panel.querySelectorAll("[data-care-trace-title]")),
    traceCopies: Array.from(panel.querySelectorAll("[data-care-trace-copy]"))
  };
  let activeKey = "book";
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
      const selected = tab.dataset.careWorkflowTab === key;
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
    fields.result.textContent = "Simulating governed access flow";
    const delay = visualState.reduced ? 20 : 520;

    fields.traceSteps.forEach((step, index) => {
      timers.push(window.setTimeout(() => {
        if (index > 0) {
          fields.traceSteps[index - 1].classList.remove("is-running");
          fields.traceSteps[index - 1].classList.add("is-complete");
        }
        step.classList.add("is-running");
        fields.state.textContent = `Step ${index + 1} of ${fields.traceSteps.length}`;
      }, index * delay));
    });

    timers.push(window.setTimeout(() => {
      const last = fields.traceSteps.at(-1);
      last.classList.remove("is-running");
      last.classList.add("is-complete");
      fields.state.textContent = "Trace complete";
      fields.result.textContent = `${workflows[activeKey].result}. No healthcare system operation executed.`;
      fields.resultBox.classList.add("is-complete");
      fields.run.disabled = false;
    }, fields.traceSteps.length * delay));
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => render(tab.dataset.careWorkflowTab, true));
    tab.addEventListener("keydown", (event) => {
      let nextIndex = index;
      if (event.key === "ArrowRight" || event.key === "ArrowDown") nextIndex = (index + 1) % tabs.length;
      else if (event.key === "ArrowLeft" || event.key === "ArrowUp") nextIndex = (index - 1 + tabs.length) % tabs.length;
      else if (event.key === "Home") nextIndex = 0;
      else if (event.key === "End") nextIndex = tabs.length - 1;
      else return;
      event.preventDefault();
      tabs[nextIndex].focus();
      render(tabs[nextIndex].dataset.careWorkflowTab);
    });
  });
  fields.run.addEventListener("click", run);
  render(activeKey);
}

function setupOperatorSurface() {
  const buttons = Array.from(document.querySelectorAll("[data-care-call]"));
  if (!buttons.length) return;

  const traces = [
    {
      heading: "HC-7B14 / APPOINTMENT",
      status: "ADMINISTRATIVE PATH",
      transcript: "“Could I book a cardiology visit next week?”",
      route: "appointment_book",
      resolution: "Request prepared",
      scope: "SCHEDULING REQUEST"
    },
    {
      heading: "HC-3E09 / VISIT CHANGE",
      status: "REFERENCE CHECKED",
      transcript: "“I need to move my existing visit to Friday.”",
      route: "appointment_reschedule",
      resolution: "Change prepared",
      scope: "RESCHEDULE REQUEST"
    },
    {
      heading: "HC-9C22 / CARE QUESTION",
      status: "HUMAN JUDGMENT",
      transcript: "“I need someone from my care team to answer this.”",
      route: "human_handoff",
      resolution: "Context attached",
      scope: "HANDOFF ONLY"
    }
  ];

  const fields = {
    heading: document.querySelector("[data-care-call-heading]"),
    status: document.querySelector("[data-care-call-status]"),
    transcript: document.querySelector("[data-care-call-transcript]"),
    route: document.querySelector("[data-care-call-route]"),
    resolution: document.querySelector("[data-care-call-resolution]"),
    scope: document.querySelector("[data-care-call-scope]"),
    announcement: document.querySelector("[data-care-call-announcement]")
  };

  buttons.forEach((button, index) => {
    button.addEventListener("click", () => {
      const trace = traces[index];
      buttons.forEach((item) => {
        item.classList.remove("is-selected");
        item.setAttribute("aria-pressed", "false");
      });
      button.classList.add("is-selected");
      button.setAttribute("aria-pressed", "true");
      Object.entries(fields).forEach(([key, field]) => {
        if (field && key !== "announcement") field.textContent = trace[key];
      });
      if (fields.announcement) {
        fields.announcement.textContent = `${trace.heading}. ${trace.status}. Route ${trace.route}. ${trace.resolution}.`;
      }
    });
  });
}

function setupClinicalHelix() {
  const stage = document.querySelector("[data-care-canvas-stage]");
  const canvas = document.querySelector("#careHelix");
  const universe = document.querySelector("[data-care-universe]");
  if (!stage || !canvas || !universe) return;

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: "high-performance" });
  } catch {
    stage.classList.add("is-fallback");
    return;
  }

  renderer.setClearColor(0x070a10, 0);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));

  const scene = new THREE.Scene();
  scene.fog = new THREE.FogExp2(0x070a10, 0.026);
  const camera = new THREE.PerspectiveCamera(43, 1, 0.1, 80);
  const helix = new THREE.Group();
  scene.add(helix);

  const composer = new EffectComposer(renderer);
  composer.addPass(new RenderPass(scene, camera));
  const bloomPass = new UnrealBloomPass(new THREE.Vector2(1, 1), 0.55, 0.4, 0.18);
  composer.addPass(bloomPass);

  const palette = [
    new THREE.Color(0x55ddff),
    new THREE.Color(0xff7594),
    new THREE.Color(0xffb340),
    new THREE.Color(0xe6ff63)
  ];
  const colorAlongHelix = (ratio) => {
    const colorPosition = ratio * palette.length * 2;
    const colorIndex = Math.floor(colorPosition) % palette.length;
    const nextIndex = (colorIndex + 1) % palette.length;
    return palette[colorIndex].clone().lerp(palette[nextIndex], colorPosition - Math.floor(colorPosition));
  };
  const strandEdgeFalloff = (ratio) => Math.max(0.22, 1 - Math.pow(Math.abs(ratio - 0.5) * 2, 2.4));
  const fieldEdgeFalloff = (edge) => Math.max(0.06, 1 - Math.pow(Math.min(1, edge), 1.6));

  const createPointTexture = () => {
    const textureCanvas = document.createElement("canvas");
    textureCanvas.width = 64;
    textureCanvas.height = 64;
    const context = textureCanvas.getContext("2d");
    const glow = context.createRadialGradient(32, 32, 0, 32, 32, 32);
    glow.addColorStop(0, "rgba(255,255,255,1)");
    glow.addColorStop(0.2, "rgba(255,255,255,.9)");
    glow.addColorStop(0.55, "rgba(255,255,255,.26)");
    glow.addColorStop(1, "rgba(255,255,255,0)");
    context.fillStyle = glow;
    context.fillRect(0, 0, 64, 64);
    return new THREE.CanvasTexture(textureCanvas);
  };

  const pointTexture = createPointTexture();
  const strandCount = 1100;
  const strandPositions = new Float32Array(strandCount * 2 * 3);
  const strandColors = new Float32Array(strandCount * 2 * 3);
  const pointOnStrand = (phase, offset = 0) => {
    const radius = 2.32 + Math.sin(phase * 0.32) * 0.14;
    return new THREE.Vector3(
      Math.cos(phase + offset) * radius,
      phase * 0.31,
      Math.sin(phase + offset) * radius * 0.72
    );
  };

  for (let strand = 0; strand < 2; strand += 1) {
    for (let index = 0; index < strandCount; index += 1) {
      const ratio = index / (strandCount - 1);
      const phase = THREE.MathUtils.lerp(-Math.PI * 5.2, Math.PI * 5.2, ratio);
      const point = pointOnStrand(phase, strand * Math.PI);
      const jitter = (Math.sin(index * 13.17 + strand * 5.4) * 0.5 + 0.5) * 0.034;
      point.x += Math.cos(index * 1.91) * jitter;
      point.y += Math.sin(index * 2.37) * jitter;
      point.z += Math.cos(index * 1.17) * jitter;
      const target = strand * strandCount * 3 + index * 3;
      strandPositions[target] = point.x;
      strandPositions[target + 1] = point.y;
      strandPositions[target + 2] = point.z;
      const color = colorAlongHelix(ratio);
      const falloff = strandEdgeFalloff(ratio);
      strandColors[target] = color.r * falloff;
      strandColors[target + 1] = color.g * falloff;
      strandColors[target + 2] = color.b * falloff;
    }
  }

  const strandGeometry = new THREE.BufferGeometry();
  strandGeometry.setAttribute("position", new THREE.BufferAttribute(strandPositions, 3));
  strandGeometry.setAttribute("color", new THREE.BufferAttribute(strandColors, 3));
  const strandMaterial = new THREE.PointsMaterial({
    size: 0.105,
    map: pointTexture,
    transparent: true,
    opacity: 0.86,
    vertexColors: true,
    depthWrite: false,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: true
  });
  helix.add(new THREE.Points(strandGeometry, strandMaterial));

  const pairCount = 118;
  const pairPositions = new Float32Array(pairCount * 2 * 3);
  const pairColors = new Float32Array(pairCount * 2 * 3);
  for (let index = 0; index < pairCount; index += 1) {
    const ratio = index / (pairCount - 1);
    const phase = THREE.MathUtils.lerp(-Math.PI * 5.05, Math.PI * 5.05, ratio);
    const left = pointOnStrand(phase, 0);
    const right = pointOnStrand(phase, Math.PI);
    const color = colorAlongHelix(ratio);
    const falloff = strandEdgeFalloff(ratio);
    const cr = color.r * falloff;
    const cg = color.g * falloff;
    const cb = color.b * falloff;
    const target = index * 6;
    pairPositions.set([left.x, left.y, left.z, right.x, right.y, right.z], target);
    pairColors.set([cr, cg, cb, cr, cg, cb], target);
  }
  const pairGeometry = new THREE.BufferGeometry();
  pairGeometry.setAttribute("position", new THREE.BufferAttribute(pairPositions, 3));
  pairGeometry.setAttribute("color", new THREE.BufferAttribute(pairColors, 3));
  const pairMaterial = new THREE.LineBasicMaterial({ transparent: true, opacity: 0.24, vertexColors: true, blending: THREE.AdditiveBlending });
  helix.add(new THREE.LineSegments(pairGeometry, pairMaterial));

  const signalCount = 34;
  const signalPositions = new Float32Array(signalCount * 3);
  const signalColors = new Float32Array(signalCount * 3);
  for (let index = 0; index < signalCount; index += 1) {
    const color = palette[index % palette.length];
    signalColors.set([color.r, color.g, color.b], index * 3);
  }
  const signalGeometry = new THREE.BufferGeometry();
  signalGeometry.setAttribute("position", new THREE.BufferAttribute(signalPositions, 3));
  signalGeometry.setAttribute("color", new THREE.BufferAttribute(signalColors, 3));
  const signalMaterial = new THREE.PointsMaterial({ size: 0.24, map: pointTexture, transparent: true, opacity: 0.95, vertexColors: true, depthWrite: false, blending: THREE.AdditiveBlending });
  const signals = new THREE.Points(signalGeometry, signalMaterial);
  helix.add(signals);

  const fieldCount = 520;
  const fieldPositions = new Float32Array(fieldCount * 3);
  const fieldColors = new Float32Array(fieldCount * 3);
  for (let index = 0; index < fieldCount; index += 1) {
    const target = index * 3;
    const angle = index * 2.399;
    const radius = 5.5 + (index % 23) * 0.22;
    const height = ((index * 1.73) % 18) - 9;
    fieldPositions[target] = Math.cos(angle) * radius;
    fieldPositions[target + 1] = height;
    fieldPositions[target + 2] = Math.sin(angle) * radius * 0.45 - 1.5;
    const color = palette[index % palette.length];
    const edge = Math.max((radius - 5.5) / 4.8, Math.abs(height) / 9);
    const falloff = fieldEdgeFalloff(edge);
    fieldColors.set([color.r * falloff, color.g * falloff, color.b * falloff], target);
  }
  const fieldGeometry = new THREE.BufferGeometry();
  fieldGeometry.setAttribute("position", new THREE.BufferAttribute(fieldPositions, 3));
  fieldGeometry.setAttribute("color", new THREE.BufferAttribute(fieldColors, 3));
  const fieldMaterial = new THREE.PointsMaterial({ size: 0.065, map: pointTexture, transparent: true, opacity: 0.28, vertexColors: true, depthWrite: false, blending: THREE.AdditiveBlending });
  const field = new THREE.Points(fieldGeometry, fieldMaterial);
  scene.add(field);

  let baseScale = 1;
  let baseX = 3.35;
  let baseY = 0;
  let frame = 0;
  let visible = true;

  const updateSignals = (time) => {
    const position = signalGeometry.getAttribute("position");
    for (let index = 0; index < signalCount; index += 1) {
      const ratio = ((index / signalCount) + time * 0.018) % 1;
      const phase = THREE.MathUtils.lerp(-Math.PI * 5, Math.PI * 5, ratio);
      const point = pointOnStrand(phase, (index % 2) * Math.PI);
      position.setXYZ(index, point.x, point.y, point.z);
    }
    position.needsUpdate = true;
  };

  const resize = () => {
    const width = Math.max(1, window.innerWidth);
    const height = Math.max(1, window.innerHeight);
    const pixelRatio = Math.min(window.devicePixelRatio || 1, width < 720 ? 1.25 : 1.5);
    renderer.setPixelRatio(pixelRatio);
    renderer.setSize(width, height, false);
    composer.setPixelRatio(pixelRatio);
    composer.setSize(width, height);
    bloomPass.resolution.set(width, height);
    camera.aspect = width / height;
    camera.fov = width < 720 ? 51 : width < 1080 ? 47 : 43;
    camera.position.set(0, 0, width < 720 ? 11.7 : 11.2);
    baseScale = width < 720 ? 0.58 : width < 1080 ? 0.77 : 1.06;
    baseX = width < 720 ? 0 : width < 1080 ? 2.55 : 3.7;
    baseY = width < 720 ? -2.7 : -0.2;
    helix.scale.setScalar(baseScale);
    helix.position.set(baseX, baseY, 0);
    helix.rotation.set(-0.06, -0.22, 0.31);
    camera.updateProjectionMatrix();
  };

  const updateScroll = () => {
    const top = universe.offsetTop;
    const available = Math.max(1, universe.offsetHeight - window.innerHeight);
    visualState.scroll = Math.min(1, Math.max(0, (window.scrollY - top) / available));
    const bounds = universe.getBoundingClientRect();
    visible = bounds.bottom > 0 && bounds.top < window.innerHeight;
    stage.classList.toggle("is-muted", !visible);
    if (visualState.reduced) renderFrame(0);
    else if (visible && !frame) frame = window.requestAnimationFrame(renderFrame);
  };

  const updatePointer = (event) => {
    visualState.pointerTargetX = (event.clientX / Math.max(1, window.innerWidth) - 0.5) * 2;
    visualState.pointerTargetY = (event.clientY / Math.max(1, window.innerHeight) - 0.5) * 2;
  };

  const renderFrame = (time) => {
    frame = 0;
    const seconds = time * 0.001;
    const progress = visualState.reduced ? 0 : visualState.scroll;
    visualState.pointerX += (visualState.pointerTargetX - visualState.pointerX) * 0.04;
    visualState.pointerY += (visualState.pointerTargetY - visualState.pointerY) * 0.04;
    const chapterBias = visualState.activeChapter * 0.18;

    helix.rotation.y = -0.22 + (visualState.reduced ? 0 : seconds * 0.009) + progress * Math.PI * 2.15 + visualState.pointerX * 0.08;
    helix.rotation.x = -0.06 + Math.sin(progress * Math.PI * 2) * 0.11 + visualState.pointerY * 0.04;
    helix.rotation.z = 0.31 + Math.sin(progress * Math.PI * 3) * 0.08;
    const scale = baseScale * (1 + Math.sin(progress * Math.PI * 2.5) * 0.1 + chapterBias * 0.025);
    helix.scale.setScalar(scale);
    helix.position.x = baseX + Math.sin(progress * Math.PI * 2) * (window.innerWidth < 720 ? 0.35 : 0.62);
    helix.position.y = baseY + Math.cos(progress * Math.PI * 3) * (window.innerWidth < 720 ? 0.18 : 0.48);
    field.rotation.y = seconds * 0.012 + progress * 0.4;
    field.rotation.z = -seconds * 0.006;
    strandMaterial.opacity = 0.78 + Math.sin(seconds * 0.75) * 0.08;
    pairMaterial.opacity = 0.19 + visualState.activeChapter * 0.025;
    updateSignals(visualState.reduced ? 0 : seconds);
    composer.render();

    if (!visualState.reduced && visible && !document.hidden) frame = window.requestAnimationFrame(renderFrame);
  };

  const handlePreference = (event) => {
    visualState.reduced = event.matches;
    if (frame) window.cancelAnimationFrame(frame);
    frame = 0;
    renderFrame(0);
  };

  resize();
  updateScroll();
  renderFrame(0);
  window.addEventListener("resize", () => {
    resize();
    updateScroll();
  }, { passive: true });
  window.addEventListener("scroll", updateScroll, { passive: true });
  window.addEventListener("pointermove", updatePointer, { passive: true });
  window.addEventListener("pointerleave", () => {
    visualState.pointerTargetX = 0;
    visualState.pointerTargetY = 0;
  }, { passive: true });
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden && visible && !frame) frame = window.requestAnimationFrame(renderFrame);
  });
  motionPreference.addEventListener("change", handlePreference);
}
