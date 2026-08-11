(function () {
  "use strict";

  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  window.holosEvidenceState = window.holosEvidenceState || { progress: 0, index: 0 };

  function setupPlatformTabs() {
    const tabs = Array.from(document.querySelectorAll("[data-platform-tab]"));
    const panels = Array.from(document.querySelectorAll("[data-platform-panel]"));

    function activateTab(tab) {
      const target = tab.getAttribute("aria-controls");
      tabs.forEach((item) => {
        const active = item === tab;
        item.setAttribute("aria-selected", String(active));
        item.tabIndex = active ? 0 : -1;
      });
      panels.forEach((panel) => {
        panel.hidden = panel.id !== target;
      });
    }

    tabs.forEach((tab, index) => {
      tab.addEventListener("click", () => activateTab(tab));
      tab.addEventListener("keydown", (event) => {
        if (!["ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown"].includes(event.key)) {
          return;
        }
        event.preventDefault();
        const step = ["ArrowRight", "ArrowDown"].includes(event.key) ? 1 : -1;
        const next = tabs[(index + step + tabs.length) % tabs.length];
        activateTab(next);
        next.focus();
      });
    });
  }

  function setupJourneyTabs() {
    const tabs = Array.from(document.querySelectorAll("[data-journey-tab]"));
    const panels = Array.from(document.querySelectorAll("[data-journey-panel]"));

    function activate(index, focus) {
      tabs.forEach((tab, tabIndex) => {
        const active = tabIndex === index;
        tab.setAttribute("aria-selected", String(active));
        tab.tabIndex = active ? 0 : -1;
        if (active && focus) {
          tab.focus();
        }
      });
      panels.forEach((panel, panelIndex) => {
        const active = panelIndex === index;
        panel.classList.toggle("is-active", active);
        panel.setAttribute("aria-hidden", String(!active));
      });
    }

    tabs.forEach((tab, index) => {
      tab.addEventListener("click", () => activate(index, false));
      tab.addEventListener("keydown", (event) => {
        if (!["ArrowLeft", "ArrowRight"].includes(event.key)) {
          return;
        }
        event.preventDefault();
        const step = event.key === "ArrowRight" ? 1 : -1;
        activate((index + step + tabs.length) % tabs.length, true);
      });
    });
  }

  function setupOperatorStoryControls() {
    const story = document.querySelector("[data-operator-story]");
    const steps = story ? Array.from(story.querySelectorAll("[data-operator-step]")) : [];
    const screens = story ? Array.from(story.querySelectorAll("[data-operator-screen]")) : [];
    const count = story?.querySelector("[data-operator-count]");
    const accents = ["85, 221, 255", "230, 255, 99", "255, 117, 148", "255, 179, 64"];
    if (!story || steps.length !== 4 || screens.length !== 4) {
      return;
    }

    window.holosOperatorState = window.holosOperatorState || { index: 0, progress: 0 };

    function activate(index, focus) {
      const nextIndex = Math.min(steps.length - 1, Math.max(0, index));
      story.style.setProperty("--operator-accent", accents[nextIndex]);
      steps.forEach((step, stepIndex) => {
        const active = stepIndex === nextIndex;
        step.classList.toggle("is-active", active);
        step.classList.toggle("is-complete", stepIndex < nextIndex);
        step.setAttribute("aria-selected", String(active));
        step.tabIndex = active ? 0 : -1;
        if (active && focus) {
          step.focus();
        }
      });
      screens.forEach((screen, screenIndex) => {
        const active = screenIndex === nextIndex;
        screen.classList.toggle("is-active", active);
        screen.setAttribute("aria-hidden", String(!active));
      });
      if (count) {
        count.textContent = `${String(nextIndex + 1).padStart(2, "0")} / 04`;
      }
      if (window.holosOperatorState.index !== nextIndex) {
        window.holosOperatorState.index = nextIndex;
        window.dispatchEvent(new CustomEvent("holos:operator-step", { detail: { index: nextIndex } }));
      }
    }

    function setProgress(progress) {
      const bounded = Math.min(1, Math.max(0, progress));
      const phase = bounded * steps.length;
      const index = Math.min(steps.length - 1, Math.floor(phase));
      const localProgress = index === steps.length - 1 && bounded === 1 ? 1 : phase - index;
      window.holosOperatorState.progress = bounded;
      story.style.setProperty("--operator-progress", bounded.toFixed(4));
      steps.forEach((step, stepIndex) => {
        step.style.setProperty("--operator-step-progress", stepIndex === index ? localProgress.toFixed(4) : stepIndex < index ? "1" : "0");
      });
      activate(index, false);
    }

    function moveTo(index) {
      if (window.innerWidth <= 900 || reducedMotion) {
        activate(index, false);
        return;
      }
      const bounds = story.getBoundingClientRect();
      const storyTop = window.scrollY + bounds.top;
      const range = Math.max(0, story.offsetHeight - window.innerHeight);
      const progress = (index + 0.08) / steps.length;
      window.scrollTo({ top: storyTop + range * progress, behavior: "smooth" });
    }

    steps.forEach((step, index) => {
      step.addEventListener("click", () => moveTo(index));
      step.addEventListener("keydown", (event) => {
        if (!["ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key)) {
          return;
        }
        event.preventDefault();
        let nextIndex = index;
        if (["ArrowDown", "ArrowRight"].includes(event.key)) nextIndex = Math.min(steps.length - 1, index + 1);
        if (["ArrowUp", "ArrowLeft"].includes(event.key)) nextIndex = Math.max(0, index - 1);
        if (event.key === "Home") nextIndex = 0;
        if (event.key === "End") nextIndex = steps.length - 1;
        activate(nextIndex, true);
        moveTo(nextIndex);
      });
    });

    window.holosOperatorController = { activate, setProgress };
    activate(0, false);
  }

  function setupArchitectureControls() {
    const experience = document.querySelector("[data-architecture-experience]");
    const controls = experience ? Array.from(experience.querySelectorAll("[data-architecture-control]")) : [];
    const panels = experience ? Array.from(experience.querySelectorAll("[data-architecture-copy]")) : [];
    const count = experience?.querySelector("[data-architecture-count]");
    const accents = ["85, 221, 255", "85, 221, 255", "230, 255, 99", "255, 117, 148", "255, 179, 64"];
    if (!experience || controls.length !== 5 || panels.length !== 5) {
      return;
    }

    window.holosArchitectureState = window.holosArchitectureState || { index: 0 };

    function activate(index, focus) {
      const nextIndex = (index + controls.length) % controls.length;
      experience.querySelector(".architecture-stage")?.style.setProperty("--architecture-accent", accents[nextIndex]);
      controls.forEach((control, controlIndex) => {
        const active = controlIndex === nextIndex;
        control.classList.toggle("is-active", active);
        control.setAttribute("aria-selected", String(active));
        control.tabIndex = active ? 0 : -1;
        if (active && focus) {
          control.focus();
        }
      });
      panels.forEach((panel, panelIndex) => {
        const active = panelIndex === nextIndex;
        panel.classList.toggle("is-active", active);
        panel.setAttribute("aria-hidden", String(!active));
      });
      if (count) {
        count.textContent = `${String(nextIndex + 1).padStart(2, "0")} / 05`;
      }
      window.holosArchitectureState.index = nextIndex;
      window.dispatchEvent(new CustomEvent("holos:architecture-stage", { detail: { index: nextIndex } }));
    }

    controls.forEach((control, index) => {
      control.addEventListener("click", () => activate(index, false));
      control.addEventListener("keydown", (event) => {
        if (!["ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key)) {
          return;
        }
        event.preventDefault();
        let nextIndex = index;
        if (["ArrowDown", "ArrowRight"].includes(event.key)) nextIndex = index + 1;
        if (["ArrowUp", "ArrowLeft"].includes(event.key)) nextIndex = index - 1;
        if (event.key === "Home") nextIndex = 0;
        if (event.key === "End") nextIndex = controls.length - 1;
        activate(nextIndex, true);
      });
    });

    window.holosArchitectureController = { activate };
    activate(0, false);
  }

  function setupEvidenceReelNavigation() {
    const reel = document.querySelector("[data-evidence-reel]");
    const buttons = reel ? Array.from(reel.querySelectorAll("[data-evidence-reel-nav]")) : [];
    if (!reel || !buttons.length) {
      return;
    }

    function moveTo(index) {
      const bounds = reel.getBoundingClientRect();
      const reelTop = window.scrollY + bounds.top;
      const scrollRange = Math.max(0, reel.offsetHeight - window.innerHeight);
      const progress = buttons.length === 1 ? 0 : index / (buttons.length - 1);
      window.scrollTo({ top: reelTop + scrollRange * progress, behavior: reducedMotion ? "auto" : "smooth" });
    }

    buttons.forEach((button, index) => {
      button.addEventListener("click", () => moveTo(index));
      button.addEventListener("keydown", (event) => {
        if (!['ArrowUp', 'ArrowDown', 'Home', 'End'].includes(event.key)) {
          return;
        }
        event.preventDefault();
        let nextIndex = index;
        if (event.key === 'ArrowUp') nextIndex = Math.max(0, index - 1);
        if (event.key === 'ArrowDown') nextIndex = Math.min(buttons.length - 1, index + 1);
        if (event.key === 'Home') nextIndex = 0;
        if (event.key === 'End') nextIndex = buttons.length - 1;
        buttons[nextIndex].focus();
        moveTo(nextIndex);
      });
    });
  }

  function setupPlanMode() {
    const buttons = Array.from(document.querySelectorAll("[data-plan-mode]"));
    const note = document.querySelector("[data-plan-mode-note]");
    const details = Array.from(document.querySelectorAll("[data-plan-detail]"));
    const copy = {
      build: {
        note: "From first journey to live pilot",
        details: ["Best for product discovery", "Best for a controlled UAT", "Best for platform teams"]
      },
      operate: {
        note: "From monitored rollout to governed scale",
        details: ["Add review and support cadence", "Add production operations", "Add multi-team governance"]
      }
    };

    buttons.forEach((button) => {
      button.addEventListener("click", () => {
        const mode = button.dataset.planMode;
        const state = copy[mode];
        buttons.forEach((item) => item.classList.toggle("is-active", item === button));
        if (note && state) {
          note.textContent = state.note;
        }
        details.forEach((detail, index) => {
          if (state?.details[index]) {
            detail.textContent = state.details[index];
          }
        });
      });
    });
  }

  function setupFaqFallback() {
    const groups = Array.from(document.querySelectorAll(".faq-grid > div"));
    groups.forEach((group) => {
      const details = Array.from(group.querySelectorAll("details"));
      details.forEach((item) => {
        item.addEventListener("toggle", () => {
          if (!item.open) {
            return;
          }
          details.forEach((sibling) => {
            if (sibling !== item) {
              sibling.open = false;
            }
          });
        });
      });
    });
  }

  function createCanvasScene(canvas, drawScene, pointerEnabled) {
    if (!canvas) {
      return null;
    }

    const context = canvas.getContext("2d");
    const pointer = { x: 0.5, y: 0.5, active: false };
    const pointerSurface = pointerEnabled ? canvas.parentElement || canvas : canvas;
    let width = 0;
    let height = 0;
    let frameId = 0;
    let visible = true;

    function resize() {
      const ratio = Math.min(window.devicePixelRatio || 1, 2);
      width = Math.max(1, canvas.clientWidth);
      height = Math.max(1, canvas.clientHeight);
      canvas.width = Math.round(width * ratio);
      canvas.height = Math.round(height * ratio);
      context.setTransform(ratio, 0, 0, ratio, 0, 0);
    }

    function render(timestamp) {
      context.clearRect(0, 0, width, height);
      drawScene(context, width, height, timestamp / 1000, pointer);
      if (!reducedMotion && visible && !document.hidden) {
        frameId = window.requestAnimationFrame(render);
      }
    }

    function handlePointerMove(event) {
      const bounds = canvas.getBoundingClientRect();
      pointer.x = (event.clientX - bounds.left) / Math.max(1, bounds.width);
      pointer.y = (event.clientY - bounds.top) / Math.max(1, bounds.height);
      pointer.active = true;
    }

    function handlePointerLeave() {
      pointer.active = false;
    }

    if (pointerEnabled) {
      pointerSurface.addEventListener("pointermove", handlePointerMove, { passive: true });
      pointerSurface.addEventListener("pointerleave", handlePointerLeave);
    }

    const observer = new IntersectionObserver((entries) => {
      const nowVisible = entries.some((entry) => entry.isIntersecting);
      if (nowVisible === visible) {
        return;
      }
      visible = nowVisible;
      if (visible && !reducedMotion) {
        window.cancelAnimationFrame(frameId);
        frameId = window.requestAnimationFrame(render);
      } else {
        window.cancelAnimationFrame(frameId);
      }
    }, { rootMargin: "12% 0px" });

    observer.observe(canvas);
    window.addEventListener("resize", resize);
    function handleVisibilityChange() {
      if (!document.hidden && visible && !reducedMotion) {
        window.cancelAnimationFrame(frameId);
        frameId = window.requestAnimationFrame(render);
      }
    }
    document.addEventListener("visibilitychange", handleVisibilityChange);

    resize();
    render(0);

    return () => {
      observer.disconnect();
      window.cancelAnimationFrame(frameId);
      window.removeEventListener("resize", resize);
      document.removeEventListener("visibilitychange", handleVisibilityChange);
      if (pointerEnabled) {
        pointerSurface.removeEventListener("pointermove", handlePointerMove);
        pointerSurface.removeEventListener("pointerleave", handlePointerLeave);
      }
    };
  }

  function drawVoiceField(context, width, height, time, pointer) {
    context.fillStyle = "#050608";
    context.fillRect(0, 0, width, height);

    const horizon = height * 0.58;
    const pointerShift = (pointer.y - 0.5) * 40;
    const bands = [
      { color: "rgba(255, 179, 64, 0.52)", offset: -0.13, speed: 0.2, phase: 0 },
      { color: "rgba(255, 117, 148, 0.27)", offset: 0.02, speed: 0.17, phase: 1.4 },
      { color: "rgba(85, 221, 255, 0.48)", offset: 0.16, speed: 0.23, phase: 2.8 }
    ];

    bands.forEach((band, bandIndex) => {
      const gradient = context.createLinearGradient(0, height * 0.15, width, horizon);
      gradient.addColorStop(0, "rgba(0,0,0,0)");
      gradient.addColorStop(0.26 + bandIndex * 0.08, band.color);
      gradient.addColorStop(0.72, band.color);
      gradient.addColorStop(1, "rgba(0,0,0,0)");
      context.fillStyle = gradient;
      context.beginPath();
      context.moveTo(0, horizon + height * 0.14);
      for (let x = 0; x <= width; x += 8) {
        const normalized = x / Math.max(1, width);
        const envelope = Math.sin(Math.PI * normalized);
        const wave = Math.sin(normalized * 7.4 + time * band.speed + band.phase) * height * 0.11;
        const detail = Math.sin(normalized * 18 - time * 0.13 + band.phase) * height * 0.035;
        const y = horizon + pointerShift * envelope + wave + detail + band.offset * height;
        context.lineTo(x, y);
      }
      context.lineTo(width, height);
      context.lineTo(0, height);
      context.closePath();
      context.fill();
    });

    const glow = context.createRadialGradient(width * pointer.x, horizon, 0, width * pointer.x, horizon, Math.max(width, height) * 0.52);
    glow.addColorStop(0, "rgba(255,255,255,0.2)");
    glow.addColorStop(0.16, "rgba(85,221,255,0.12)");
    glow.addColorStop(0.52, "rgba(255,117,148,0.04)");
    glow.addColorStop(1, "rgba(0,0,0,0)");
    context.fillStyle = glow;
    context.fillRect(0, 0, width, height);

    context.lineWidth = 1.5;
    ["rgba(255,179,64,0.78)", "rgba(255,255,255,0.72)", "rgba(85,221,255,0.88)"].forEach((color, index) => {
      context.strokeStyle = color;
      context.beginPath();
      for (let x = 0; x <= width; x += 4) {
        const normalized = x / Math.max(1, width);
        const envelope = Math.sin(Math.PI * normalized);
        const frequency = 18 + index * 7;
        const y = horizon + Math.sin(normalized * frequency - time * (0.55 + index * 0.12)) * (8 + index * 5) * envelope + (index - 1) * 10;
        if (x === 0) {
          context.moveTo(x, y);
        } else {
          context.lineTo(x, y);
        }
      }
      context.stroke();
    });
  }

  function drawOperatorField(context, width, height, time, pointer) {
    const state = window.holosOperatorState || { index: 0, progress: 0 };
    const colors = [[85, 221, 255], [230, 255, 99], [255, 117, 148], [255, 179, 64]];
    const color = colors[Math.min(colors.length - 1, Math.max(0, state.index || 0))];
    const mobile = width < 900;
    const centerX = width * (mobile ? 0.5 : 0.72);
    const centerY = height * (mobile ? 0.68 : 0.62);
    const baseRadius = Math.min(width, height) * (mobile ? 0.16 : 0.12);
    const pointerX = (pointer.x - 0.5) * 22;
    const pointerY = (pointer.y - 0.5) * 18;

    context.clearRect(0, 0, width, height);
    context.save();
    context.translate(centerX + pointerX, centerY + pointerY);
    context.rotate(-0.18 + (state.progress || 0) * 0.26);
    context.globalCompositeOperation = "lighter";

    for (let ring = 0; ring < 15; ring += 1) {
      const radius = baseRadius + ring * (mobile ? 10 : 14);
      const alpha = 0.035 + (15 - ring) * 0.0035;
      context.strokeStyle = `rgba(${color[0]}, ${color[1]}, ${color[2]}, ${alpha})`;
      context.lineWidth = ring % 5 === 0 ? 1.1 : 0.65;
      context.beginPath();
      for (let step = 0; step <= 128; step += 1) {
        const angle = (step / 128) * Math.PI * 2;
        const pulse = Math.sin(angle * (3 + state.index) + time * 0.16 + ring * 0.24) * (7 + ring * 0.36);
        const x = Math.cos(angle) * (radius + pulse) * (1.05 + state.index * 0.025);
        const y = Math.sin(angle) * (radius * 0.68 + pulse * 0.72);
        if (step === 0) context.moveTo(x, y);
        else context.lineTo(x, y);
      }
      context.closePath();
      context.stroke();
    }

    context.restore();

    const route = context.createLinearGradient(width * 0.08, 0, width * 0.9, 0);
    route.addColorStop(0, "rgba(255,179,64,0)");
    route.addColorStop(0.28, "rgba(255,179,64,0.24)");
    route.addColorStop(0.55, `rgba(${color[0]}, ${color[1]}, ${color[2]}, 0.34)`);
    route.addColorStop(1, `rgba(${color[0]}, ${color[1]}, ${color[2]}, 0)`);
    context.strokeStyle = route;
    context.lineWidth = 1;
    for (let line = 0; line < 4; line += 1) {
      context.beginPath();
      for (let x = width * 0.04; x <= width * 0.96; x += 8) {
        const normalized = x / Math.max(1, width);
        const y = height * (0.22 + line * 0.07) + Math.sin(normalized * (10 + line * 2) - time * 0.18 + line) * (8 + line * 2);
        if (x === width * 0.04) context.moveTo(x, y);
        else context.lineTo(x, y);
      }
      context.stroke();
    }
  }

  function drawIntegrationField(context, width, height, time) {
    context.clearRect(0, 0, width, height);
    const centerX = width * 0.55;
    const centerY = height * 0.54;
    const gradient = context.createLinearGradient(0, centerY, width, centerY);
    gradient.addColorStop(0, "rgba(255,179,64,0)");
    gradient.addColorStop(0.48, "rgba(255,179,64,0.4)");
    gradient.addColorStop(0.52, "rgba(85,221,255,0.44)");
    gradient.addColorStop(1, "rgba(85,221,255,0)");
    context.strokeStyle = gradient;
    context.lineWidth = 1;

    for (let index = 0; index < 8; index += 1) {
      const radius = 60 + index * 42;
      context.beginPath();
      context.arc(centerX, centerY, radius, Math.PI * 1.08, Math.PI * 1.92);
      context.stroke();
    }

    const pulse = 7 + Math.sin(time * 1.3) * 2;
    const glow = context.createRadialGradient(centerX, centerY, 0, centerX, centerY, 110);
    glow.addColorStop(0, "rgba(255,255,255,0.76)");
    glow.addColorStop(0.08, "rgba(230,255,99,0.5)");
    glow.addColorStop(0.28, "rgba(255,179,64,0.16)");
    glow.addColorStop(1, "rgba(255,179,64,0)");
    context.fillStyle = glow;
    context.beginPath();
    context.arc(centerX, centerY, 110 + pulse, 0, Math.PI * 2);
    context.fill();
  }

  function drawContactField(context, width, height, time) {
    context.fillStyle = "#050608";
    context.fillRect(0, 0, width, height);
    const centerY = height * 0.55;
    const gradient = context.createLinearGradient(0, centerY, width, centerY);
    gradient.addColorStop(0, "rgba(255,179,64,0.7)");
    gradient.addColorStop(0.34, "rgba(255,117,148,0.52)");
    gradient.addColorStop(0.72, "rgba(85,221,255,0.58)");
    gradient.addColorStop(1, "rgba(85,221,255,0)");
    context.strokeStyle = gradient;
    context.lineWidth = 2;
    context.beginPath();
    for (let x = 0; x <= width; x += 5) {
      const normalized = x / Math.max(1, width);
      const envelope = Math.sin(Math.PI * normalized);
      const y = centerY + Math.sin(normalized * 12 - time * 0.38) * height * 0.08 * envelope;
      if (x === 0) {
        context.moveTo(x, y);
      } else {
        context.lineTo(x, y);
      }
    }
    context.stroke();

    const light = context.createLinearGradient(0, 0, width, height);
    light.addColorStop(0, "rgba(255,179,64,0.12)");
    light.addColorStop(0.46, "rgba(255,117,148,0.05)");
    light.addColorStop(1, "rgba(85,221,255,0.14)");
    context.fillStyle = light;
    context.fillRect(0, 0, width, height);
  }

  function seeded(index, salt) {
    const value = Math.sin(index * 12.9898 + salt * 78.233) * 43758.5453;
    return value - Math.floor(value);
  }

  function smoothstep(value) {
    const clamped = Math.min(1, Math.max(0, value));
    return clamped * clamped * (3 - 2 * clamped);
  }

  function mix(from, to, amount) {
    return from + (to - from) * amount;
  }

  function mixColor(from, to, amount) {
    return [
      Math.round(mix(from[0], to[0], amount)),
      Math.round(mix(from[1], to[1], amount)),
      Math.round(mix(from[2], to[2], amount))
    ];
  }

  function drawEvidenceField(context, width, height, time, pointer) {
    const state = window.holosEvidenceState || { progress: 0, index: 0 };
    const progress = Math.min(1, Math.max(0, state.progress || 0));
    const mobile = width < 720;
    const count = mobile ? 280 : 432;
    const strands = mobile ? 14 : 18;
    const pointsPerStrand = Math.ceil(count / strands);
    const colors = [[85, 221, 255], [255, 117, 148], [255, 179, 64]];
    const phase = progress * 2;
    const fromIndex = Math.min(1, Math.floor(phase));
    const toIndex = Math.min(2, fromIndex + 1);
    const blend = smoothstep(phase - fromIndex);
    const color = mixColor(colors[fromIndex], colors[toIndex], blend);
    const fieldSize = Math.min(width * (mobile ? 0.82 : 0.54), mobile ? 560 : 820);
    const centers = mobile
      ? [[width * 0.5, height * 0.34], [width * 0.5, height * 0.34], [width * 0.5, height * 0.34]]
      : [[width * 0.42, height * 0.5], [width * 0.59, height * 0.5], [width * 0.42, height * 0.5]];
    const pointerX = pointer.x * width;
    const pointerY = pointer.y * height;
    const influenceRadius = Math.min(180, Math.max(110, Math.min(width, height) * 0.2));
    const points = [];

    context.fillStyle = "#050608";
    context.fillRect(0, 0, width, height);

    const glowCenterX = mix(centers[fromIndex][0], centers[toIndex][0], blend);
    const glowCenterY = mix(centers[fromIndex][1], centers[toIndex][1], blend);
    const glow = context.createRadialGradient(glowCenterX, glowCenterY, 0, glowCenterX, glowCenterY, fieldSize * 0.72);
    glow.addColorStop(0, `rgba(${color[0]}, ${color[1]}, ${color[2]}, 0.13)`);
    glow.addColorStop(0.42, `rgba(${color[0]}, ${color[1]}, ${color[2]}, 0.045)`);
    glow.addColorStop(1, "rgba(5, 6, 8, 0)");
    context.fillStyle = glow;
    context.fillRect(0, 0, width, height);

    function shapeVoice(index) {
      const strand = index % strands;
      const point = Math.floor(index / strands);
      const u = point / Math.max(1, pointsPerStrand - 1);
      const v = strand / Math.max(1, strands - 1) - 0.5;
      const envelope = Math.sin(Math.PI * u);
      const x = centers[0][0] + (u - 0.5) * fieldSize + (seeded(index, 1) - 0.5) * 4;
      const y = centers[0][1] + v * (mobile ? 102 : 138) + Math.sin(u * 10.5 + strand * 0.44 - time * 0.42) * (18 + Math.abs(v) * 24) * envelope;
      return [x, y];
    }

    function shapeWorkflow(index) {
      const group = index % 3;
      const local = Math.floor(index / 3);
      const groupCount = Math.ceil(count / 3);
      const angle = (local / Math.max(1, groupCount - 1)) * Math.PI * 5 + group * 0.7 + time * 0.12;
      const ring = local % 4;
      const spread = mobile ? fieldSize * 0.23 : fieldSize * 0.27;
      const groupX = centers[1][0] + (group - 1) * spread;
      const groupY = centers[1][1] + (group === 1 ? 38 : -24);
      const radius = 26 + ring * (mobile ? 8 : 11);
      return [groupX + Math.cos(angle) * radius, groupY + Math.sin(angle) * radius * 0.7];
    }

    function shapeProduction(index) {
      const columns = mobile ? 20 : 24;
      const rows = Math.ceil(count / columns);
      const column = index % columns;
      const row = Math.floor(index / columns);
      const x = centers[2][0] + (column / Math.max(1, columns - 1) - 0.5) * fieldSize;
      const y = centers[2][1] + (row / Math.max(1, rows - 1) - 0.5) * (mobile ? 220 : 310)
        + Math.sin(column * 0.58 + row * 0.34 - time * 0.28) * 8;
      return [x, y];
    }

    const shapes = [shapeVoice, shapeWorkflow, shapeProduction];
    for (let index = 0; index < count; index += 1) {
      const from = shapes[fromIndex](index);
      const to = shapes[toIndex](index);
      let x = mix(from[0], to[0], blend);
      let y = mix(from[1], to[1], blend);

      if (pointer.active) {
        const dx = x - pointerX;
        const dy = y - pointerY;
        const distance = Math.sqrt(dx * dx + dy * dy) || 1;
        if (distance < influenceRadius) {
          const force = smoothstep(1 - distance / influenceRadius);
          x += (dx / distance) * force * 72 - (dy / distance) * force * 26;
          y += (dy / distance) * force * 72 + (dx / distance) * force * 26;
        }
      }
      points.push([x, y]);
    }

    context.save();
    context.globalCompositeOperation = "lighter";
    context.lineWidth = 0.65;
    for (let index = strands; index < points.length; index += 1) {
      const current = points[index];
      const previous = points[index - strands];
      const dx = current[0] - previous[0];
      const dy = current[1] - previous[1];
      if (dx * dx + dy * dy > 9000) {
        continue;
      }
      context.strokeStyle = `rgba(${color[0]}, ${color[1]}, ${color[2]}, ${0.08 + seeded(index, 4) * 0.12})`;
      context.beginPath();
      context.moveTo(previous[0], previous[1]);
      context.lineTo(current[0], current[1]);
      context.stroke();
    }

    points.forEach((point, index) => {
      const alpha = 0.42 + seeded(index, 2) * 0.5;
      const radius = 0.65 + seeded(index, 3) * 1.45;
      const whiteMix = seeded(index, 5) > 0.86 ? 0.7 : 0;
      const particleColor = mixColor(color, [244, 247, 246], whiteMix);
      context.fillStyle = `rgba(${particleColor[0]}, ${particleColor[1]}, ${particleColor[2]}, ${alpha})`;
      context.beginPath();
      context.arc(point[0], point[1], radius, 0, Math.PI * 2);
      context.fill();
    });
    context.restore();

    const workflowPresence = Math.max(0, 1 - Math.abs(progress - 0.5) * 5);
    if (workflowPresence > 0) {
      context.strokeStyle = `rgba(255, 117, 148, ${0.12 * workflowPresence})`;
      context.lineWidth = 1;
      context.setLineDash([4, 8]);
      context.beginPath();
      context.moveTo(centers[1][0] - fieldSize * 0.28, centers[1][1] - 24);
      context.bezierCurveTo(centers[1][0] - fieldSize * 0.12, centers[1][1] - 90, centers[1][0] + fieldSize * 0.12, centers[1][1] + 90, centers[1][0] + fieldSize * 0.28, centers[1][1] - 24);
      context.stroke();
      context.setLineDash([]);
    }
  }

  setupPlatformTabs();
  setupJourneyTabs();
  setupOperatorStoryControls();
  setupArchitectureControls();
  setupEvidenceReelNavigation();
  setupPlanMode();
  setupFaqFallback();

  const cleanups = [
    createCanvasScene(document.querySelector("#voiceField"), drawVoiceField, true),
    createCanvasScene(document.querySelector("#operatorSignalField"), drawOperatorField, true),
    createCanvasScene(document.querySelector("#evidenceField"), drawEvidenceField, true),
    createCanvasScene(document.querySelector("#integrationField"), drawIntegrationField, false),
    createCanvasScene(document.querySelector("#contactField"), drawContactField, false)
  ].filter(Boolean);

  window.addEventListener("pagehide", () => {
    cleanups.forEach((cleanup) => cleanup());
  });
})();
