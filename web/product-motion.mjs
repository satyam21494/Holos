import { animate, inView, stagger } from "framer-motion/dom";

const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
const cleanupTasks = [];
const runningAnimations = [];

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

function setupEntrance() {
  const header = document.querySelector(".product-header-inner");
  const revealItems = Array.from(document.querySelectorAll("[data-product-reveal]"));
  if (reducedMotion) {
    return;
  }

  if (header) {
    registerAnimation(animate(header, {
      opacity: [0, 1],
      y: [-14, 0],
      filter: ["blur(7px)", "blur(0px)"]
    }, {duration: 0.58, ease: [0.16, 1, 0.3, 1]}));
  }

  revealItems.forEach((item) => {
    item.style.opacity = "0";
    item.style.transform = "translateY(18px)";
  });

  const aboveFold = revealItems.filter((item) => item.getBoundingClientRect().top < window.innerHeight * 0.92);
  if (aboveFold.length) {
    registerAnimation(animate(aboveFold, {
      opacity: [0, 1],
      y: [18, 0]
    }, {duration: 0.64, delay: stagger(0.07), ease: [0.16, 1, 0.3, 1]}));
  }

  revealItems.filter((item) => !aboveFold.includes(item)).forEach((item) => {
    let played = false;
    registerCleanup(inView(item, () => {
      if (played) {
        return;
      }
      played = true;
      registerAnimation(animate(item, {
        opacity: [0, 1],
        y: [18, 0]
      }, {duration: 0.62, ease: [0.16, 1, 0.3, 1]}));
    }, {amount: 0.08, margin: "0px 0px -8% 0px"}));
  });
}

function setupOperationalSignals() {
  if (reducedMotion) {
    return;
  }

  document.querySelectorAll(".metric-trace").forEach((trace, traceIndex) => {
    const bars = Array.from(trace.children);
    registerAnimation(animate(bars, {
      scaleY: [0.45, 1, 0.62],
      opacity: [0.35, 0.82, 0.5]
    }, {
      duration: 1.8,
      delay: stagger(0.08, {startDelay: traceIndex * 0.05}),
      repeat: Infinity,
      repeatType: "mirror",
      ease: "easeInOut"
    }));
  });

  const intentBars = Array.from(document.querySelectorAll(".intent-pulse i"));
  if (intentBars.length) {
    registerAnimation(animate(intentBars, {
      scaleY: [0.35, 1, 0.55],
      opacity: [0.18, 0.55, 0.28]
    }, {
      duration: 1.6,
      delay: stagger(0.06),
      repeat: Infinity,
      repeatType: "mirror",
      ease: "easeInOut"
    }));
  }

  const sessionRings = Array.from(document.querySelectorAll(".session-signal-rings i"));
  if (sessionRings.length) {
    registerAnimation(animate(sessionRings, {
      rotate: [0, 8, 0],
      scale: [0.96, 1.04, 0.96],
      opacity: [0.22, 0.62, 0.22]
    }, {
      duration: 4.2,
      delay: stagger(0.34),
      repeat: Infinity,
      ease: "easeInOut"
    }));
  }
}

function setupPanelResponse() {
  if (reducedMotion || !window.matchMedia("(pointer: fine)").matches) {
    return;
  }
  document.querySelectorAll(".metric-cell, .prompt-button").forEach((item) => {
    item.addEventListener("pointermove", (event) => {
      const bounds = item.getBoundingClientRect();
      item.style.setProperty("--pointer-x", `${((event.clientX - bounds.left) / bounds.width) * 100}%`);
    });
  });
}

setupEntrance();
setupOperationalSignals();
setupPanelResponse();

window.addEventListener("pagehide", () => {
  cleanupTasks.forEach((cleanup) => cleanup());
  runningAnimations.forEach((animation) => animation?.cancel?.());
}, {once: true});
