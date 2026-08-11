(function () {
  "use strict";

  const page = document.querySelector(".consumer-page");
  const header = document.querySelector("[data-consumer-header]");
  const progress = document.querySelector(".consumer-progress");
  const menuToggle = document.querySelector("[data-consumer-menu-toggle]");
  const links = document.querySelector("[data-consumer-links]");
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  page?.classList.add("is-ready");

  function updateScrollState() {
    const scrollable = document.documentElement.scrollHeight - window.innerHeight;
    const ratio = scrollable > 0 ? Math.min(1, Math.max(0, window.scrollY / scrollable)) : 0;
    progress?.style.setProperty("--cs-page-progress", ratio.toFixed(4));
    header?.classList.toggle("is-scrolled", window.scrollY > 36);
  }

  window.addEventListener("scroll", updateScrollState, { passive: true });
  updateScrollState();

  menuToggle?.addEventListener("click", () => {
    const isOpen = links?.classList.toggle("is-open") || false;
    menuToggle.setAttribute("aria-expanded", String(isOpen));
    menuToggle.setAttribute("aria-label", isOpen ? "Close navigation" : "Open navigation");
  });

  links?.addEventListener("click", (event) => {
    if (!event.target.closest("a")) return;
    links.classList.remove("is-open");
    menuToggle?.setAttribute("aria-expanded", "false");
    menuToggle?.setAttribute("aria-label", "Open navigation");
  });

  const revealItems = Array.from(document.querySelectorAll("[data-reveal]"));
  if (reducedMotion || !("IntersectionObserver" in window)) {
    revealItems.forEach((item) => item.classList.add("is-visible"));
  } else {
    revealItems.forEach((item) => {
      const delay = item.dataset.revealDelay;
      if (delay) item.style.setProperty("--reveal-delay", `${delay}ms`);
    });
    const revealObserver = new IntersectionObserver((entries, observer) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.14, rootMargin: "0px 0px -8% 0px" });
    revealItems.forEach((item) => revealObserver.observe(item));
  }

  const journeys = [
    {
      label: "SCHEDULE / RESCHEDULE",
      title: "Make a new time feel easy.",
      description: "The agent checks the customer's context, reads approved availability, confirms the window, and sends the next step without restarting the conversation.",
      intent: "Reschedule callout",
      tool: "Availability API",
      escalation: "Only if no window fits",
      code: "BOOK",
      complete: "APPOINTMENT_READY",
      icon: "calendar-check-2",
      state: "Workflow ready"
    },
    {
      label: "DISPATCH / FIELD SERVICE",
      title: "Send the right help with the right context.",
      description: "Capture the issue, location, urgency, and access notes, then route the request to the team that can actually move it forward.",
      intent: "Technician dispatch",
      tool: "Dispatch + CRM",
      escalation: "Only for priority exceptions",
      code: "ROUTE",
      complete: "TEAM_ASSIGNED",
      icon: "truck",
      state: "Dispatch ready"
    },
    {
      label: "PAYMENT / CLOSE THE LOOP",
      title: "Make payment part of the conversation.",
      description: "Explain the outstanding service balance, send an approved payment link, and keep sensitive payment data outside ordinary transcript memory.",
      intent: "Payment assistance",
      tool: "Payment-link API",
      escalation: "Only for payment exceptions",
      code: "PAY",
      complete: "LINK_DELIVERED",
      icon: "wallet-cards",
      state: "Payment ready"
    },
    {
      label: "HANDOFF / HUMAN JUDGMENT",
      title: "Bring in a person without starting over.",
      description: "When the path needs judgment, the person receives the intent, context, attempted actions, and reason for the transfer in one clean handoff.",
      intent: "Expert assistance",
      tool: "Agent queue + summary",
      escalation: "Human review required",
      code: "HAND",
      complete: "CONTEXT_ATTACHED",
      icon: "headset",
      state: "Handoff ready"
    }
  ];

  const tabs = Array.from(document.querySelectorAll("[data-journey-step]"));
  const liveLabel = document.querySelector("[data-live-label]");
  const liveTitle = document.querySelector("[data-live-title]");
  const liveDescription = document.querySelector("[data-live-description]");
  const liveIntent = document.querySelector("[data-live-intent]");
  const liveTool = document.querySelector("[data-live-tool]");
  const liveEscalation = document.querySelector("[data-live-escalation]");
  const liveCode = document.querySelector("[data-live-code]");
  const liveComplete = document.querySelector("[data-live-complete]");
  const liveState = document.querySelector("[data-live-state]");
  const liveIcon = document.querySelector("[data-live-icon]");

  function updateJourney(index) {
    const journey = journeys[index];
    if (!journey) return;
    tabs.forEach((tab, tabIndex) => {
      tab.setAttribute("aria-selected", String(tabIndex === index));
    });
    [liveLabel, liveTitle, liveDescription, liveIntent, liveTool, liveEscalation, liveCode, liveComplete, liveState].forEach((element) => {
      element?.classList.remove("is-changing");
      window.setTimeout(() => element?.classList.add("is-changing"), 0);
    });
    if (liveLabel) liveLabel.textContent = journey.label;
    if (liveTitle) liveTitle.textContent = journey.title;
    if (liveDescription) liveDescription.textContent = journey.description;
    if (liveIntent) liveIntent.textContent = journey.intent;
    if (liveTool) liveTool.textContent = journey.tool;
    if (liveEscalation) liveEscalation.textContent = journey.escalation;
    if (liveCode) liveCode.textContent = journey.code;
    if (liveComplete) liveComplete.textContent = journey.complete;
    if (liveState) liveState.innerHTML = `<i class="cs-live-dot"></i> ${journey.state}`;
    if (liveIcon) {
      liveIcon.innerHTML = `<i data-lucide="${journey.icon}"></i>`;
      if (window.lucide) window.lucide.createIcons({ attrs: { "aria-hidden": "true", "stroke-width": 1.7 } });
    }
  }

  tabs.forEach((tab, index) => tab.addEventListener("click", () => updateJourney(index)));
  updateJourney(0);

  const field = document.querySelector("#consumerField");
  if (field && !reducedMotion) {
    const context = field.getContext("2d");
    let frame = 0;
    let raf = 0;
    function resize() {
      const ratio = Math.min(window.devicePixelRatio || 1, 2);
      field.width = Math.floor(field.clientWidth * ratio);
      field.height = Math.floor(field.clientHeight * ratio);
      context.setTransform(ratio, 0, 0, ratio, 0, 0);
    }
    function draw() {
      const width = field.clientWidth;
      const height = field.clientHeight;
      context.clearRect(0, 0, width, height);
      const lines = [
        { color: "rgba(85,221,255,.62)", offset: 0, amp: 34, speed: .012 },
        { color: "rgba(255,179,64,.48)", offset: 42, amp: 25, speed: .009 },
        { color: "rgba(255,117,148,.32)", offset: 88, amp: 54, speed: .007 }
      ];
      lines.forEach((line, lineIndex) => {
        context.beginPath();
        for (let x = -10; x <= width + 10; x += 8) {
          const y = height * (.24 + lineIndex * .1) + Math.sin(x * .008 + frame * line.speed + line.offset) * line.amp + Math.sin(x * .016 - frame * line.speed * .8) * 10;
          if (x === -10) context.moveTo(x, y); else context.lineTo(x, y);
        }
        context.strokeStyle = line.color;
        context.lineWidth = lineIndex === 0 ? 1.5 : 1;
        context.stroke();
      });
      frame += 1;
      raf = window.requestAnimationFrame(draw);
    }
    resize();
    window.addEventListener("resize", resize, { passive: true });
    draw();
    window.addEventListener("pagehide", () => window.cancelAnimationFrame(raf), { once: true });
  }
})();
