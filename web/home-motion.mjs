import { animate, inView, scroll, stagger } from "framer-motion/dom";

const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
const cleanupTasks = [];
const runningAnimations = [];

document.documentElement.classList.add("fm-ready");

function registerCleanup(cleanup) {
  if (typeof cleanup === "function") {
    cleanupTasks.push(cleanup);
  }
}

function registerAnimation(animation) {
  if (animation) {
    runningAnimations.push(animation);
  }
  return animation;
}

function setupPageProgress() {
  registerCleanup(scroll((progress) => {
    document.documentElement.style.setProperty("--page-progress", progress.toFixed(4));
  }));
}

function setupHeader() {
  const header = document.querySelector("[data-experience-header]");
  if (!header) {
    return;
  }
  registerCleanup(scroll((_progress, info) => {
    header.classList.toggle("is-scrolled", info.y.current > 52);
  }));
}

function setupHeroSequence() {
  const hero = document.querySelector(".signal-hero");
  const copy = hero?.querySelector(".hero-copy");
  const consolePanel = hero?.querySelector(".hero-console");
  if (!hero || !copy || !consolePanel || reducedMotion) {
    return;
  }

  registerAnimation(animate([
    [".hero-copy h1 span:first-child", { opacity: [0, 1], y: [52, 0], filter: ["blur(12px)", "blur(0px)"] }, { duration: 0.78 }],
    [".hero-copy h1 span:last-child", { opacity: [0, 1], y: [56, 0], filter: ["blur(14px)", "blur(0px)"] }, { at: 0.1, duration: 0.82 }],
    [".hero-copy > p", { opacity: [0, 1], y: [22, 0] }, { at: 0.31, duration: 0.58 }],
    [".hero-actions .btn", { opacity: [0, 1], y: [18, 0] }, { at: 0.39, duration: 0.5, delay: stagger(0.08) }],
    [consolePanel, {
      opacity: [0, 1],
      y: [112, 0],
      rotateX: [12, 1.4],
      clipPath: ["inset(42% 18% 0% 18% round 80px)", "inset(0% 0% 0% 0% round 8px)"],
      filter: ["blur(10px)", "blur(0px)"]
    }, { at: 0.42, duration: 0.92 }]
  ], { defaultTransition: { ease: [0.16, 1, 0.3, 1] } }));

  const copyExit = animate(copy, { y: [0, -62], opacity: [1, 0.18] }, { ease: "linear" });
  copyExit.pause();
  registerAnimation(copyExit);
  registerCleanup(scroll(copyExit, { target: hero, offset: ["start start", "end start"] }));

  const consoleContinuity = animate(consolePanel, {
    y: [0, 44],
    scale: [1, 1.018],
    rotateX: [1.4, 0]
  }, { ease: "linear" });
  consoleContinuity.pause();
  registerAnimation(consoleContinuity);
  registerCleanup(scroll(consoleContinuity, { target: hero, offset: ["start start", "end start"] }));
}

function setupOperatorStory() {
  const story = document.querySelector("[data-operator-story]");
  const phone = story?.querySelector("[data-operator-phone]");
  if (!story || !phone || reducedMotion || window.innerWidth <= 900) {
    return;
  }

  registerCleanup(scroll((progress) => {
    window.holosOperatorController?.setProgress(progress);
  }, { target: story, offset: ["start start", "end end"] }));

  const phoneTravel = animate(phone, {
    y: [24, -22],
    rotateY: [-5, 4],
    rotateX: [1.5, -1.2]
  }, { ease: "linear" });
  phoneTravel.pause();
  registerAnimation(phoneTravel);
  registerCleanup(scroll(phoneTravel, { target: story, offset: ["start start", "end end"] }));
}

function setupDifferentiators() {
  const grid = document.querySelector(".differentiator-grid");
  if (!grid || reducedMotion) {
    return;
  }
  const cards = Array.from(grid.children);
  cards.forEach((card) => {
    card.style.opacity = "0";
    card.style.clipPath = "inset(18% 0% 0% 0% round 8px)";
  });
  let played = false;
  registerCleanup(inView(grid, () => {
    if (played) {
      return;
    }
    played = true;
    registerAnimation(animate(cards, {
      opacity: [0, 1],
      clipPath: ["inset(18% 0% 0% 0% round 8px)", "inset(0% 0% 0% 0% round 8px)"]
    }, { duration: 0.72, delay: stagger(0.09), ease: [0.16, 1, 0.3, 1] }));
  }, { amount: 0.12, margin: "0px 0px -12% 0px" }));

  registerAnimation(animate(".speed-visual i", {
    x: [-32, 46],
    opacity: [0.18, 1, 0.38]
  }, { duration: 1.2, delay: stagger(0.12), ease: [0.16, 1, 0.3, 1] }));
  registerAnimation(animate(".depth-visual span", {
    scale: [0.92, 1],
    opacity: [0.32, 0.72]
  }, { duration: 1.1, delay: stagger(0.12), ease: [0.16, 1, 0.3, 1] }));
}

function setupConversationStory() {
  const stage = document.querySelector("[data-conversation-stage]");
  const steps = Array.from(document.querySelectorAll("[data-story-step]"));
  const story = stage?.closest(".runtime-story");
  if (!stage || !story || !steps.length) {
    return;
  }

  const transcript = stage.querySelector("[data-stage-transcript]");
  const speaker = stage.querySelector("[data-stage-speaker]");
  const intent = stage.querySelector("[data-stage-intent]");
  const policy = stage.querySelector("[data-stage-policy]");
  const confidence = stage.querySelector("[data-stage-confidence]");
  const clock = stage.querySelector("[data-stage-clock]");
  const event = stage.querySelector("[data-stage-event]");
  const action = stage.querySelector("[data-stage-action]");
  const state = stage.querySelector("[data-stage-state]");
  const nodes = Array.from(stage.querySelectorAll("[data-route-node]"));
  const lines = Array.from(stage.querySelectorAll(".route-line"));
  const order = ["listen", "understand", "act", "resolve"];
  let activeIndex = -1;

  function setActiveStep(index, immediate = false) {
    if (index === activeIndex || !steps[index]) {
      return;
    }
    activeIndex = index;
    const step = steps[index];
    const routeIndex = order.indexOf(step.dataset.step);

    steps.forEach((item, itemIndex) => item.classList.toggle("is-active", itemIndex === index));
    nodes.forEach((node, nodeIndex) => {
      node.classList.toggle("is-active", nodeIndex === routeIndex);
      node.classList.toggle("is-complete", nodeIndex < routeIndex);
    });
    lines.forEach((line, lineIndex) => line.classList.toggle("is-complete", lineIndex < routeIndex));

    [
      [clock, step.dataset.clock],
      [speaker, step.dataset.speaker],
      [transcript, step.dataset.transcript],
      [intent, step.dataset.intent],
      [policy, step.dataset.policy],
      [confidence, step.dataset.confidence],
      [event, step.dataset.event],
      [action, step.dataset.action],
      [state, step.dataset.state]
    ].forEach(([element, value]) => {
      if (element && value) {
        element.textContent = value;
      }
    });

    if (!immediate && !reducedMotion) {
      registerAnimation(animate([
        [transcript, { opacity: [0, 1], y: [16, 0], filter: ["blur(5px)", "blur(0px)"] }, { duration: 0.46 }],
        [".runtime-facts strong", { opacity: [0.4, 1], y: [6, 0] }, { at: 0.05, duration: 0.36, delay: stagger(0.04) }],
        [".runtime-outcome > *", { opacity: [0.38, 1], x: [8, 0] }, { at: 0.08, duration: 0.36, delay: stagger(0.035) }]
      ], { defaultTransition: { ease: [0.16, 1, 0.3, 1] } }));
    }
  }

  setActiveStep(0, true);
  registerCleanup(scroll((progress) => {
    story.style.setProperty("--story-progress", progress.toFixed(4));
    const normalized = Math.min(progress, 0.9999);
    setActiveStep(Math.min(steps.length - 1, Math.floor(normalized * steps.length)));
  }, { target: story, offset: ["start center", "end center"] }));

  if (!reducedMotion) {
    registerAnimation(animate(".runtime-wave i", {
      scaleY: [0.24, 0.94, 0.4, 0.72, 0.28]
    }, {
      duration: 1.65,
      delay: stagger(0.05, { from: "center" }),
      repeat: Infinity,
      repeatType: "mirror",
      ease: "easeInOut"
    }));
  }
}

function setupRowReveals() {
  if (reducedMotion) {
    return;
  }

  [
    [".industry-list", ".industry-row", "inset(0% 100% 0% 0%)"],
    [".connector-matrix", ":scope > span", "inset(18% 0% 0% 0% round 8px)"],
    [".plan-grid", ".plan-card", "inset(14% 0% 0% 0% round 8px)"]
  ].forEach(([groupSelector, itemSelector, initialClip]) => {
    const group = document.querySelector(groupSelector);
    const items = group ? Array.from(group.querySelectorAll(itemSelector)) : [];
    if (!group || !items.length) {
      return;
    }
    items.forEach((item) => {
      item.style.opacity = "0";
      item.style.clipPath = initialClip;
    });
    let played = false;
    registerCleanup(inView(group, () => {
      if (played) {
        return;
      }
      played = true;
      registerAnimation(animate(items, {
        opacity: [0, 1],
        clipPath: [initialClip, "inset(0% 0% 0% 0% round 8px)"]
      }, { duration: 0.65, delay: stagger(0.07), ease: [0.16, 1, 0.3, 1] }));
    }, { amount: 0.1, margin: "0px 0px -10% 0px" }));
  });
}

function setupArchitectureFlow() {
  const experience = document.querySelector("[data-architecture-experience]");
  const stage = experience?.querySelector(".architecture-stage");
  const copy = experience?.querySelector(".architecture-scene-copy");
  if (!experience || !stage || !copy || reducedMotion) {
    return;
  }

  let played = false;
  registerCleanup(inView(stage, () => {
    if (played) {
      return;
    }
    played = true;
    registerAnimation(animate(stage, {
      clipPath: ["inset(8% 0% 8% 0%)", "inset(0% 0% 0% 0%)"],
      filter: ["brightness(0.68)", "brightness(1)"]
    }, { duration: 0.9, ease: [0.16, 1, 0.3, 1] }));
    registerAnimation(animate(copy, {
      opacity: [0, 1],
      x: [-24, 0]
    }, { duration: 0.72, ease: [0.16, 1, 0.3, 1] }));
  }, { amount: 0.18, margin: "0px 0px -8% 0px" }));
}

function setupEvidenceReel() {
  const reel = document.querySelector("[data-evidence-reel]");
  const chapters = reel ? Array.from(reel.querySelectorAll("[data-evidence-chapter]")) : [];
  const buttons = reel ? Array.from(reel.querySelectorAll("[data-evidence-reel-nav]")) : [];
  const count = reel?.querySelector("[data-evidence-count]");
  const stack = reel?.querySelector("[data-evidence-stack]");
  const stacks = [
    "WEBSOCKET / REALTIME / BARGE-IN / TRANSCRIPT",
    "REST / POLICY / TOOL CALLS / AUDIT EVENTS",
    "OCI / KUBERNETES / KAFKA / OBSERVABILITY"
  ];
  if (!reel || chapters.length !== 3) {
    return;
  }

  window.holosEvidenceState = window.holosEvidenceState || { progress: 0, index: 0 };
  let activeIndex = -1;
  let transitionId = 0;

  function setActive(index, immediate = false) {
    if (index === activeIndex || !chapters[index]) {
      return;
    }

    const previousIndex = activeIndex;
    const outgoing = chapters[previousIndex];
    const incoming = chapters[index];
    const direction = previousIndex < 0 || index > previousIndex ? 1 : -1;
    const currentTransition = ++transitionId;
    activeIndex = index;
    window.holosEvidenceState.index = index;
    reel.style.setProperty("--reel-accent", incoming.dataset.accent || "#55ddff");

    chapters.forEach((chapter, chapterIndex) => {
      if (chapterIndex !== index && chapter !== outgoing) {
        chapter.classList.remove("is-active", "is-leaving");
        chapter.setAttribute("aria-hidden", "true");
      }
    });
    incoming.classList.add("is-active");
    incoming.classList.remove("is-leaving");
    incoming.setAttribute("aria-hidden", "false");
    buttons.forEach((button, buttonIndex) => {
      const active = buttonIndex === index;
      button.classList.toggle("is-active", active);
      if (active) {
        button.setAttribute("aria-current", "step");
      } else {
        button.removeAttribute("aria-current");
      }
    });
    if (count) {
      count.textContent = `0${index + 1} / 03`;
    }
    if (stack) {
      stack.textContent = stacks[index];
    }

    if (immediate || reducedMotion) {
      if (outgoing && outgoing !== incoming) {
        outgoing.classList.remove("is-active", "is-leaving");
        outgoing.setAttribute("aria-hidden", "true");
      }
      return;
    }

    const incomingCopy = incoming.querySelector(".evidence-chapter-copy");
    registerAnimation(animate(incoming, { opacity: [0, 1] }, { duration: 0.52, ease: [0.16, 1, 0.3, 1] }));
    registerAnimation(animate(incomingCopy, {
      opacity: [0, 1],
      x: [direction * 44, 0],
      filter: ["blur(9px)", "blur(0px)"],
      clipPath: ["inset(14% 0% 14% 0%)", "inset(0% 0% 0% 0%)"]
    }, { duration: 0.68, ease: [0.16, 1, 0.3, 1] }));

    if (outgoing && outgoing !== incoming) {
      outgoing.classList.add("is-leaving");
      outgoing.setAttribute("aria-hidden", "true");
      const outgoingCopy = outgoing.querySelector(".evidence-chapter-copy");
      registerAnimation(animate(outgoingCopy, {
        opacity: [1, 0],
        x: [0, direction * -34],
        filter: ["blur(0px)", "blur(7px)"]
      }, {
        duration: 0.34,
        ease: [0.4, 0, 1, 1],
        onComplete: () => {
          if (currentTransition <= transitionId && outgoing !== chapters[activeIndex]) {
            outgoing.classList.remove("is-active", "is-leaving");
          }
        }
      }));
    }
  }

  setActive(0, true);
  if (reducedMotion) {
    chapters.forEach((chapter) => chapter.setAttribute("aria-hidden", "false"));
    return;
  }

  registerCleanup(scroll((progress) => {
    const normalized = Math.min(Math.max(progress, 0), 1);
    reel.style.setProperty("--reel-progress", normalized.toFixed(4));
    window.holosEvidenceState.progress = normalized;
    setActive(Math.min(chapters.length - 1, Math.floor(Math.min(normalized, 0.9999) * chapters.length)));
  }, { target: reel, offset: ["start start", "end end"] }));
}

function setupCounters() {
  const operations = document.querySelector(".operations-window");
  if (!operations || reducedMotion) {
    return;
  }
  let played = false;
  registerCleanup(inView(operations, () => {
    if (played) {
      return;
    }
    played = true;
    operations.querySelectorAll("[data-count]").forEach((element) => {
      const target = Number(element.dataset.count);
      const counter = { value: 0 };
      registerAnimation(animate(counter, { value: target }, {
        duration: 1.1,
        ease: [0.16, 1, 0.3, 1],
        onUpdate: () => {
          element.textContent = String(Math.round(counter.value));
        }
      }));
    });
  }, { amount: 0.28 }));
}

function setupPolicyStream() {
  const consolePanel = document.querySelector(".policy-console");
  const rows = Array.from(document.querySelectorAll(".policy-row"));
  if (!consolePanel || !rows.length || reducedMotion) {
    return;
  }
  let intervalId = 0;
  registerCleanup(inView(consolePanel, () => {
    let index = 0;
    rows.forEach((row) => row.classList.remove("is-current"));
    rows[0].classList.add("is-current");
    intervalId = window.setInterval(() => {
      rows[index].classList.remove("is-current");
      index = (index + 1) % rows.length;
      rows[index].classList.add("is-current");
    }, 1300);
    return () => {
      window.clearInterval(intervalId);
      intervalId = 0;
    };
  }, { amount: 0.34 }));
  registerCleanup(() => window.clearInterval(intervalId));
}

function setupInteractiveMaterials() {
  if (reducedMotion || !window.matchMedia("(hover: hover) and (pointer: fine)").matches) {
    return;
  }

  document.querySelectorAll(".differentiator-card, .connector-matrix > span").forEach((surface) => {
    const move = (event) => {
      const bounds = surface.getBoundingClientRect();
      const x = (event.clientX - bounds.left) / bounds.width - 0.5;
      const y = (event.clientY - bounds.top) / bounds.height - 0.5;
      registerAnimation(animate(surface, {
        rotateX: y * -2.4,
        rotateY: x * 3.2,
        y: -3
      }, { duration: 0.2, ease: "easeOut" }));
    };
    const reset = () => {
      registerAnimation(animate(surface, { rotateX: 0, rotateY: 0, y: 0 }, { duration: 0.42, ease: [0.16, 1, 0.3, 1] }));
    };
    surface.addEventListener("pointermove", move, { passive: true });
    surface.addEventListener("pointerleave", reset);
    registerCleanup(() => {
      surface.removeEventListener("pointermove", move);
      surface.removeEventListener("pointerleave", reset);
    });
  });

  document.querySelectorAll(".btn").forEach((button) => {
    const move = (event) => {
      const bounds = button.getBoundingClientRect();
      const x = event.clientX - (bounds.left + bounds.width / 2);
      const y = event.clientY - (bounds.top + bounds.height / 2);
      registerAnimation(animate(button, { x: x * 0.09, y: y * 0.1 }, { duration: 0.18 }));
    };
    const reset = () => registerAnimation(animate(button, { x: 0, y: 0 }, { duration: 0.4, ease: [0.16, 1, 0.3, 1] }));
    button.addEventListener("pointermove", move, { passive: true });
    button.addEventListener("pointerleave", reset);
    registerCleanup(() => {
      button.removeEventListener("pointermove", move);
      button.removeEventListener("pointerleave", reset);
    });
  });
}

function setupFooterReveal() {
  const word = document.querySelector(".footer-word");
  if (!word || reducedMotion) {
    return;
  }
  let played = false;
  registerCleanup(inView(word, () => {
    if (played) {
      return;
    }
    played = true;
    registerAnimation(animate(word, {
      opacity: [0, 1],
      clipPath: ["inset(0% 50% 0% 50%)", "inset(0% 0% 0% 0%)"],
      filter: ["blur(14px)", "blur(0px)"]
    }, { duration: 0.9, ease: [0.16, 1, 0.3, 1] }));
  }, { amount: 0.35 }));
}

setupPageProgress();
setupHeader();
setupHeroSequence();
setupOperatorStory();
setupDifferentiators();
setupConversationStory();
setupRowReveals();
setupArchitectureFlow();
setupEvidenceReel();
setupCounters();
setupPolicyStream();
setupInteractiveMaterials();
setupFooterReveal();

window.addEventListener("pagehide", () => {
  cleanupTasks.forEach((cleanup) => cleanup());
  runningAnimations.forEach((animation) => animation.stop?.());
});
