(function () {
  "use strict";

  const statusEl = document.querySelector("#status");
  const statusDot = document.querySelector("#voiceStatusDot");
  const transcriptEl = document.querySelector("#transcript");
  const emptyState = document.querySelector("#transcriptEmpty");
  const waveEl = document.querySelector("#voiceWave");
  const connectButton = document.querySelector("#connect");
  const listenButton = document.querySelector("#listen");
  const stopButton = document.querySelector("#stop");
  const sendButton = document.querySelector("#send");
  const clearButton = document.querySelector("#clear");
  const textEl = document.querySelector("#text");
  const sessionIdEl = document.querySelector("#sessionId");
  const callerEl = document.querySelector("#caller");
  const otpEl = document.querySelector("#otp");
  const verifyOtpButton = document.querySelector("#verifyOtp");
  const watchExampleButton = document.querySelector("#watchExample");
  const copyTranscriptButton = document.querySelector("#copyTranscript");
  const downloadTranscriptButton = document.querySelector("#downloadTranscript");
  const convertCta = document.querySelector("#voiceConvertCta");
  const dismissConvertCtaButton = document.querySelector("#dismissConvertCta");
  const toastEl = document.querySelector("#voiceToast");
  const tourOverlay = document.querySelector("#voiceTourOverlay");
  const tourCloseButton = document.querySelector("#voiceTourClose");
  const tourSkipButton = document.querySelector("#voiceTourSkip");
  const tourNextButton = document.querySelector("#voiceTourNext");
  const replayTourLink = document.querySelector("#replayTour");
  const industrySelect = document.querySelector("#industrySelect");
  const industryHint = document.querySelector("#industryHint");
  const industryPillLabel = document.querySelector("#industryPillLabel");
  const promptsHeading = document.querySelector("#promptsHeading");
  const quickPromptsEl = document.querySelector("#quickPrompts");
  const languageSelect = document.querySelector("#languageSelect");
  const micPreflight = document.querySelector("#micPreflight");
  const micPreflightContinueButton = document.querySelector("#micPreflightContinue");
  const micPreflightDismissButton = document.querySelector("#micPreflightDismiss");
  const micUnsupportedNote = document.querySelector("#micUnsupportedNote");
  const mobileVoiceNote = document.querySelector("#mobileVoiceNote");
  const stageDetail = document.querySelector("#stageDetail");
  const stageDetailTitle = document.querySelector("#stageDetailTitle");
  const stageDetailBody = document.querySelector("#stageDetailBody");
  const stageDetailCloseButton = document.querySelector("#stageDetailClose");
  const voiceRouteEl = document.querySelector(".voice-route");
  const callLibraryRowsEl = document.querySelector("#callLibraryRows");
  const mediaEndpoint = document.body.dataset.mediaEndpoint || "/media-stream";
  const routeStages = ["listen", "understand", "verify", "act"];
  const TOUR_SEEN_KEY = "holos-voice-tour-seen";
  const TOUR_STEP_COUNT = 3;
  const INDUSTRY_KEY = "holos-voice-industry";
  const MIC_EXPLAINED_KEY = "holos-voice-mic-explained";
  const LANGUAGE_KEY = "holos-voice-language";
  const SESSION_KEY = "holos-voice-session";
  const SESSION_MAX_AGE_MS = 6 * 60 * 60 * 1000;

  // Same eight industries and accent colors as the marketing site's own per-industry pages
  // (assets/industry-solution.js) -- kept as separate, demo-flavored copy here rather than a
  // shared import, since that script's job is driving a whole different page's DOM (scroll
  // progress, tabs, hero copy) and pulling it in would run all of that against elements this
  // page doesn't have.
  const INDUSTRIES = {
    "financial-services": {
      policy: "Policy / banking-v1", label: "Financial services", accent: "#ffb340", icon: "landmark",
      hint: "Verified account support, card actions, and loan servicing -- every sensitive action gated by OTP.",
      placeholder: "Ask about a balance, lost card, loan EMI, or human banker...",
      promptsHeading: "Test banking intents",
      supportFallback: "I can help with account balances, lost cards, loan EMI details, or a human handoff.",
      prompts: [
        {label: "Check savings balance", subtitle: "BALANCE_INQUIRY", icon: "landmark", text: "What is my savings account balance?", sensitive: true, keywords: ["balance", "account"], outcome: "Verified. Your illustrative available balance is 128,450.75 INR for account ****6789."},
        {label: "Block a lost card", subtitle: "CARD_BLOCK", icon: "credit-card", text: "Please block my lost card.", sensitive: true, keywords: ["block", "lost card"], outcome: "Your card has been blocked. Illustrative case CB-2048 is ready for review."},
        {label: "Ask about loan EMI", subtitle: "LOAN_EMI_INQUIRY", icon: "calendar-clock", text: "What is my home loan EMI amount and due date?", sensitive: true, keywords: ["loan", "emi"], outcome: "Your illustrative next EMI is 42,150 INR, due on the fifth business day of next month."}
      ],
      escalation: {label: "Trigger human handoff", subtitle: "HUMAN_ESCALATION", icon: "headphones", text: "There is fraud on my account. I need a human banker.", keywords: ["human", "fraud", "specialist"], outcome: "I am transferring you to a customer care specialist with the conversation context attached."}
    },
    healthcare: {
      policy: "Policy / patient-access-v1", label: "Healthcare", accent: "#55ddff", icon: "heart-pulse",
      hint: "Appointment access and billing questions, with clinical judgment routed to a care coordinator.",
      placeholder: "Ask about an appointment, reschedule a visit, a bill, or a care coordinator...",
      promptsHeading: "Test patient-access intents",
      supportFallback: "I can help with appointments, rescheduling, billing questions, or connecting you with a care coordinator.",
      prompts: [
        {label: "Check my appointment", subtitle: "APPOINTMENT_LOOKUP", icon: "calendar-check", text: "When is my next appointment with Dr. Rao?", sensitive: true, keywords: ["appointment", "dr.", "doctor"], outcome: "Verified. Your illustrative appointment is confirmed for Thursday, 10:30 AM with Dr. Rao, Cardiology, Room 4B."},
        {label: "Reschedule a visit", subtitle: "APPOINTMENT_RESCHEDULE", icon: "calendar-clock", text: "I need to reschedule my visit to next week.", sensitive: true, keywords: ["reschedule", "move my visit"], outcome: "Your visit has been moved to next Tuesday, 11:00 AM. A confirmation SMS has been sent."},
        {label: "Ask about a bill", subtitle: "BILLING_INQUIRY", icon: "receipt", text: "Can you explain a charge on my last bill?", sensitive: true, keywords: ["bill", "charge"], outcome: "Your illustrative last bill shows a 1,200 INR consultation fee and a 300 INR lab charge, both settled."}
      ],
      escalation: {label: "Talk to a care coordinator", subtitle: "CARE_ESCALATION", icon: "stethoscope", text: "This is urgent, I need to speak to someone about my symptoms.", keywords: ["urgent", "symptom", "coordinator"], outcome: "I am connecting you to a care coordinator with your details attached. Please stay on the line."}
    },
    hotels: {
      policy: "Policy / guest-experience-v1", label: "Hotels", accent: "#ff9e6d", icon: "hotel",
      hint: "Reservations, in-stay requests, and folio questions, handed to the front desk when it needs a person.",
      placeholder: "Ask about a reservation, a room request, your folio, or the front desk...",
      promptsHeading: "Test guest-experience intents",
      supportFallback: "I can help with reservations, in-stay requests, folio questions, or the front desk.",
      prompts: [
        {label: "Check my reservation", subtitle: "RESERVATION_LOOKUP", icon: "calendar-check", text: "Can you confirm my reservation for this weekend?", sensitive: true, keywords: ["reservation", "booking"], outcome: "Verified. Your illustrative reservation is confirmed: Deluxe Room, 2 nights, check-in Friday 2 PM, confirmation HGR-4821."},
        {label: "Request extra towels", subtitle: "GUEST_SERVICE_REQUEST", icon: "bell", text: "Can I get extra towels sent to my room?", sensitive: false, keywords: ["towel", "housekeeping", "extra"], outcome: "Housekeeping has been notified. Extra towels will be delivered to your room within 15 minutes."},
        {label: "Ask about my bill", subtitle: "FOLIO_QUESTION", icon: "receipt", text: "What charges are on my room folio so far?", sensitive: true, keywords: ["folio", "bill", "charge"], outcome: "Verified. Your illustrative folio shows 8,400 INR for the room and 650 INR for minibar, nothing outstanding."}
      ],
      escalation: {label: "Speak to the front desk", subtitle: "GUEST_ESCALATION", icon: "concierge-bell", text: "I have a complaint about my room, I need to speak to someone.", keywords: ["complaint", "front desk", "manager"], outcome: "I am transferring you to the front desk manager with your stay details attached."}
    },
    insurance: {
      policy: "Policy / claims-v1", label: "Insurance", accent: "#ff7594", icon: "shield-check",
      hint: "Claim status, first notice of loss, and coverage questions, kept separate from coverage adjudication.",
      placeholder: "Ask about a claim, report an incident, your coverage, or an adjuster...",
      promptsHeading: "Test claims intents",
      supportFallback: "I can help with claim status, reporting an incident, coverage questions, or an adjuster handoff.",
      prompts: [
        {label: "Check claim status", subtitle: "CLAIM_STATUS_INQUIRY", icon: "file-search", text: "What is the status of my claim?", sensitive: true, keywords: ["claim status", "my claim"], outcome: "Verified. Your illustrative claim CLM-3390 is under review, expected decision within 3 business days."},
        {label: "Report an incident", subtitle: "FIRST_NOTICE_OF_LOSS", icon: "car-front", text: "I need to report a car accident.", sensitive: true, keywords: ["accident", "report", "incident"], outcome: "Your incident has been logged as claim CLM-3391. A specialist will contact you within 24 hours."},
        {label: "Ask about my coverage", subtitle: "POLICY_QUESTION", icon: "file-text", text: "Does my policy cover water damage?", sensitive: false, keywords: ["cover", "coverage", "policy"], outcome: "Your illustrative policy covers water damage up to 2,00,000 INR, subject to a 5,000 INR deductible."}
      ],
      escalation: {label: "Talk to an adjuster", subtitle: "ADJUSTER_ESCALATION", icon: "headphones", text: "I disagree with my claim decision, I need to talk to someone.", keywords: ["disagree", "adjuster", "decision"], outcome: "I am transferring you to a claims adjuster with your case history attached."}
    },
    restaurants: {
      policy: "Policy / guest-service-v1", label: "Restaurants", accent: "#ffcf57", icon: "utensils-crossed",
      hint: "Reservations and order status, with service recoveries routed to the floor manager.",
      placeholder: "Book a table, check an order, cancel a reservation, or ask for a manager...",
      promptsHeading: "Test guest-service intents",
      supportFallback: "I can help with reservations, order status, cancellations, or reaching a manager.",
      prompts: [
        {label: "Book a table", subtitle: "RESERVATION_REQUEST", icon: "calendar-check", text: "I would like to reserve a table for four tonight.", sensitive: false, keywords: ["reserve", "table", "booking"], outcome: "Your illustrative table for four is reserved for 8:00 PM tonight, confirmation RST-2207."},
        {label: "Check my order", subtitle: "ORDER_STATUS", icon: "truck", text: "Where is my delivery order?", sensitive: true, keywords: ["delivery", "my order"], outcome: "Verified. Your illustrative order is out for delivery, expected in 12 minutes."},
        {label: "Cancel my reservation", subtitle: "RESERVATION_CANCEL", icon: "calendar-x", text: "I need to cancel my reservation for tonight.", sensitive: true, keywords: ["cancel"], outcome: "Your reservation has been cancelled, no charges were applied."}
      ],
      escalation: {label: "Speak to the manager", subtitle: "GUEST_RECOVERY", icon: "headphones", text: "My order was wrong and I want to speak to a manager.", keywords: ["manager", "wrong order", "complaint"], outcome: "I am notifying the floor manager with your order details attached."}
    },
    retail: {
      policy: "Policy / commerce-v1", label: "Retail", accent: "#a98cff", icon: "shopping-bag",
      hint: "Order status, returns, and product questions, with judgment calls routed to a specialist.",
      placeholder: "Ask about an order, start a return, a product, or a support specialist...",
      promptsHeading: "Test post-purchase intents",
      supportFallback: "I can help with order status, returns, product questions, or a support specialist.",
      prompts: [
        {label: "Check order status", subtitle: "ORDER_STATUS", icon: "package", text: "Where is my order?", sensitive: true, keywords: ["where is my order", "order status"], outcome: "Verified. Your illustrative order is out for delivery and expected by 6 PM today."},
        {label: "Start a return", subtitle: "RETURN_REQUEST", icon: "undo-2", text: "I want to return an item I bought last week.", sensitive: true, keywords: ["return"], outcome: "Your return has been started. A prepaid label has been sent to your email."},
        {label: "Ask a product question", subtitle: "PRODUCT_SUPPORT", icon: "shopping-bag", text: "Does this jacket come in a larger size?", sensitive: false, keywords: ["size", "product", "jacket"], outcome: "Yes, this style is illustratively available in sizes S through XXL."}
      ],
      escalation: {label: "Talk to support", subtitle: "EXPERT_HANDOFF", icon: "headphones", text: "I need to speak to someone about a damaged item.", keywords: ["damaged", "speak to someone", "specialist"], outcome: "I am connecting you to a support specialist with your order history attached."}
    },
    telecom: {
      policy: "Policy / telecom-v1", label: "Telecom", accent: "#55ddff", icon: "radio-tower",
      hint: "Outage checks, billing, and plan changes, with repeat failures queued to an engineer.",
      placeholder: "Ask about an outage, your bill, a plan change, or a technician...",
      promptsHeading: "Test service-support intents",
      supportFallback: "I can help with outages, billing questions, plan changes, or a technician handoff.",
      prompts: [
        {label: "Check for outages", subtitle: "OUTAGE_SUPPORT", icon: "radio-tower", text: "Is there an outage in my area?", sensitive: false, keywords: ["outage", "down"], outcome: "No illustrative outage is reported in your area right now. Signal strength looks normal."},
        {label: "Ask about my bill", subtitle: "BILLING_SUPPORT", icon: "receipt", text: "Why is my bill higher this month?", sensitive: true, keywords: ["bill"], outcome: "Verified. Your illustrative bill increased due to a one-time device installment of 999 INR."},
        {label: "Change my plan", subtitle: "PLAN_CHANGE", icon: "arrow-up-circle", text: "I want to upgrade to a bigger data plan.", sensitive: true, keywords: ["upgrade", "plan", "data"], outcome: "Verified. You have been illustratively upgraded to the 2GB/day plan, effective your next billing cycle."}
      ],
      escalation: {label: "Talk to a technician", subtitle: "TECHNICAL_ESCALATION", icon: "wrench", text: "My internet keeps dropping, I need a technician.", keywords: ["technician", "dropping", "engineer"], outcome: "I am queuing a field engineer visit and attaching your diagnostic history."}
    },
    utilities: {
      policy: "Policy / service-operations-v1", label: "Utilities", accent: "#8fe06b", icon: "zap",
      hint: "Outage status, move requests, and billing, with safety issues escalated immediately.",
      placeholder: "Ask about an outage, moving service, your bill, or an emergency...",
      promptsHeading: "Test service-operations intents",
      supportFallback: "I can help with outage status, moving service, billing questions, or an emergency report.",
      prompts: [
        {label: "Check for outages", subtitle: "OUTAGE_STATUS", icon: "zap", text: "Is there a power outage in my area?", sensitive: false, keywords: ["power outage", "outage"], outcome: "An illustrative outage in your area is already being worked on, expected restoration in 45 minutes."},
        {label: "Start or stop service", subtitle: "MOVE_SERVICE", icon: "truck", text: "I am moving next month and need to transfer my service.", sensitive: true, keywords: ["moving", "transfer my service"], outcome: "Verified. Your service transfer has been scheduled for the 1st, work order WO-5521 created."},
        {label: "Ask about my bill", subtitle: "BILLING_SUPPORT", icon: "receipt", text: "My bill seems higher than usual.", sensitive: true, keywords: ["bill"], outcome: "Verified. Your illustrative bill increased due to higher usage during the last billing cycle, no errors found."}
      ],
      escalation: {label: "Report an emergency", subtitle: "SAFETY_ESCALATION", icon: "siren", text: "I smell gas near my meter, this is urgent.", keywords: ["gas", "emergency", "urgent"], outcome: "I am dispatching an emergency crew immediately and flagging this as safety-critical."}
    }
  };
  const INDUSTRY_ORDER = ["financial-services", "healthcare", "hotels", "insurance", "restaurants", "retail", "telecom", "utilities"];

  // Short, full-shaped sample calls (greeting through close) for the "hear it in action" call
  // library -- deliberately separate from the quick-prompt intents above, which are single-turn
  // and built for the interactive demo rather than a played-back recording.
  const CALL_SCRIPTS = {
    "financial-services": {
      caption: "Card block + verification",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Bank, this is your virtual banking assistant. How can I help you today?"},
        {speaker: "Customer", text: "Hi, I think I lost my debit card. I need to block it right away."},
        {speaker: "Agent", text: "I'm sorry to hear that. For your safety, I'll send a one-time verification code to your registered number before I block the card."},
        {speaker: "System", text: "One-time code sent and verified through the secure channel."},
        {speaker: "Agent", text: "Thank you, you're verified. I've blocked your card ending in 4242, and opened illustrative case CB-2048 for a replacement."},
        {speaker: "Customer", text: "Thank you, that's all I needed."},
        {speaker: "Agent", text: "You're welcome. Have a great day."}
      ]
    },
    healthcare: {
      caption: "Appointment lookup + verification",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Health, how can I help you today?"},
        {speaker: "Customer", text: "Hi, can you tell me when my next appointment with Dr. Rao is?"},
        {speaker: "Agent", text: "Of course, let me verify your identity first with a quick one-time code."},
        {speaker: "System", text: "Identity verified through the secure channel."},
        {speaker: "Agent", text: "You're all set. Your appointment is confirmed for Thursday at 10:30 AM with Dr. Rao in Cardiology, Room 4B."},
        {speaker: "Customer", text: "Great, thank you."},
        {speaker: "Agent", text: "You're welcome. Take care."}
      ]
    },
    hotels: {
      caption: "Reservation confirmation",
      lines: [
        {speaker: "Agent", text: "Thank you for calling the Holos Grand front desk assistant. How may I help?"},
        {speaker: "Customer", text: "Hi, can you confirm my reservation for this weekend?"},
        {speaker: "Agent", text: "Happy to help, let me verify your booking details."},
        {speaker: "System", text: "Reservation identity confirmed."},
        {speaker: "Agent", text: "You're confirmed for a Deluxe Room, two nights, checking in Friday at 2 PM. Confirmation number HGR-4821."},
        {speaker: "Customer", text: "Perfect, thanks."},
        {speaker: "Agent", text: "You're welcome, we look forward to hosting you."}
      ]
    },
    insurance: {
      caption: "Claim status + verification",
      lines: [
        {speaker: "Agent", text: "Thank you for calling Holos Insurance claims assistant. How can I help you today?"},
        {speaker: "Customer", text: "I need to check the status of a claim I filed."},
        {speaker: "Agent", text: "Sure, let me verify your policy identity first."},
        {speaker: "System", text: "Policy identity verified."},
        {speaker: "Agent", text: "Your claim CLM-3390 is currently under review, and you should expect a decision within three business days."},
        {speaker: "Customer", text: "Okay, thank you."},
        {speaker: "Agent", text: "You're welcome. Take care."}
      ]
    },
    restaurants: {
      caption: "Table reservation",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Bistro. How can I help you today?"},
        {speaker: "Customer", text: "I'd like to reserve a table for four tonight."},
        {speaker: "Agent", text: "Let me check availability for you."},
        {speaker: "Agent", text: "You're all set. A table for four is reserved for eight PM tonight, confirmation RST-2207."},
        {speaker: "Customer", text: "Great, see you then."},
        {speaker: "Agent", text: "Looking forward to it, have a great day."}
      ]
    },
    retail: {
      caption: "Order status + verification",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Retail support. How can I help you today?"},
        {speaker: "Customer", text: "Hi, I want to know where my order is."},
        {speaker: "Agent", text: "Let me verify your account first."},
        {speaker: "System", text: "Account identity verified."},
        {speaker: "Agent", text: "Your order is out for delivery and expected by six PM today."},
        {speaker: "Customer", text: "Perfect, thank you."},
        {speaker: "Agent", text: "You're welcome, have a great day."}
      ]
    },
    telecom: {
      caption: "Outage check",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Telecom support. How can I help you today?"},
        {speaker: "Customer", text: "Is there an outage in my area? My internet has been down."},
        {speaker: "Agent", text: "Let me check that for you right now."},
        {speaker: "Agent", text: "Good news, no outage is reported in your area. Signal strength looks normal on our end."},
        {speaker: "Customer", text: "Okay, I'll restart my router then."},
        {speaker: "Agent", text: "Sounds good. Call back if it's still down after that."}
      ]
    },
    utilities: {
      caption: "Safety escalation",
      lines: [
        {speaker: "Agent", text: "Thanks for calling Holos Utilities. How can I help you today?"},
        {speaker: "Customer", text: "I smell gas near my meter, this feels urgent."},
        {speaker: "Agent", text: "Understood, treating this as a safety emergency right now."},
        {speaker: "Agent", text: "I'm dispatching an emergency crew to your address immediately. Please move to a safe distance in the meantime."},
        {speaker: "Customer", text: "Okay, thank you."},
        {speaker: "Agent", text: "Stay safe, help is on the way."}
      ]
    }
  };

  let socket;
  let recognition;
  let messageCount = 0;
  let socketOpened = false;
  let stopRequested = false;
  let demoMode = false;
  let demoVerified = false;
  let demoPendingIntent = null;
  let watchingExample = false;
  let ctaDismissed = false;
  let toastTimer = null;
  let tourStep = 0;
  let currentIndustryKey = "financial-services";
  let lastMatchedPrompt = null;
  let lastEscalated = false;
  let selectedStageForDetail = null;
  let callPlayback = null;

  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

  function isMobileViewport() {
    return window.matchMedia("(max-width: 700px)").matches;
  }

  if (!SpeechRecognition) {
    const note = isMobileViewport()
      ? "Voice input isn't available in this mobile browser. Try typing instead, or open this page in Chrome on Android."
      : "Voice input isn't available in this browser. Try Chrome, Edge, or Safari on desktop, or type instead.";
    listenButton.title = note;
    micUnsupportedNote.hidden = false;
    micUnsupportedNote.innerHTML = `<i data-lucide="mic-off"></i><span>${note}</span>`;
    if (window.lucide) {
      window.lucide.createIcons();
    }
    addMessage("System", "Speech recognition is unavailable in this browser. The text channel remains ready.");
  }

  function browserDeviceId() {
    const storageKey = "bankVoiceAgentDeviceId";
    try {
      let deviceId = localStorage.getItem(storageKey);
      if (!deviceId) {
        deviceId = crypto.randomUUID ? crypto.randomUUID() : `browser-${Date.now()}`;
        localStorage.setItem(storageKey, deviceId);
      }
      return deviceId;
    } catch {
      return `browser-session-${sessionIdEl.value || "demo"}`;
    }
  }

  function connect() {
    if (socket && [WebSocket.CONNECTING, WebSocket.OPEN].includes(socket.readyState)) {
      return;
    }

    socketOpened = false;
    stopRequested = false;
    demoMode = false;
    setStatus("Connecting", "listening");
    connectButton.disabled = true;
    const protocol = location.protocol === "https:" ? "wss" : "ws";
    const params = new URLSearchParams({
      sessionId: sessionIdEl.value || "browser-demo-call",
      caller: callerEl.value || "unknown",
      deviceId: browserDeviceId(),
      provider: "BROWSER"
    });

    socket = new WebSocket(`${protocol}://${location.host}${mediaEndpoint}?${params}`);
    socket.onopen = () => {
      socketOpened = true;
      setStatus("Connected", "connected");
      setVoiceStage("listen");
      listenButton.disabled = !SpeechRecognition;
      sendButton.disabled = false;
      verifyOtpButton.disabled = false;
      stopButton.disabled = false;
      connectButton.disabled = true;
      connectButton.firstChild.textContent = "Connected ";
    };
    socket.onclose = () => {
      if (stopRequested) {
        setDisconnectedControls();
        return;
      }
      if (!socketOpened) {
        activateDemoMode();
        return;
      }
      setStatus("Disconnected");
      waveEl.classList.remove("is-active");
      listenButton.disabled = true;
      sendButton.disabled = true;
      verifyOtpButton.disabled = true;
      stopButton.disabled = true;
      connectButton.disabled = false;
    };
    socket.onerror = () => {
      if (stopRequested) {
        return;
      }
      if (!socketOpened) {
        activateDemoMode();
        return;
      }
      setStatus("Connection error", "error");
    };
    socket.onmessage = (event) => {
      try {
        handleMessage(JSON.parse(event.data));
      } catch {
        addMessage("System", "The voice stream returned an unreadable event.");
      }
    };
  }

  function startVoice() {
    if (!SpeechRecognition || (!demoMode && (!socket || socket.readyState !== WebSocket.OPEN))) {
      return;
    }

    recognition = new SpeechRecognition();
    recognition.lang = languageSelect.value || "en-IN";
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;
    recognition.onresult = (event) => {
      const text = event.results[0][0].transcript;
      sendUtterance(text);
    };
    recognition.onerror = () => {
      waveEl.classList.remove("is-active");
      setStatus("Microphone error", "error");
    };
    recognition.onend = () => {
      waveEl.classList.remove("is-active");
      const connected = demoMode || socket?.readyState === WebSocket.OPEN;
      setStatus(connected ? (demoMode ? "Interactive demo" : "Connected") : "Disconnected", connected ? "connected" : "");
    };
    setStatus("Listening", "listening");
    setVoiceStage("listen");
    waveEl.classList.add("is-active");
    recognition.start();
  }

  function stop() {
    recognition?.stop();
    stopRequested = true;
    if (demoMode) {
      demoMode = false;
      demoVerified = false;
      demoPendingIntent = null;
      clearPersistedSession();
      setDisconnectedControls();
      return;
    }
    if (socket?.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({event: "stop"}));
    }
    socket?.close();
  }

  function sendText() {
    const text = textEl.value.trim();
    if (!text) {
      return;
    }
    sendUtterance(text);
    textEl.value = "";
  }

  function sendUtterance(text) {
    setVoiceStage("understand");
    if (demoMode) {
      addMessage("Customer", text);
      handleDemoUtterance(text);
      return;
    }
    if (!socket || socket.readyState !== WebSocket.OPEN) {
      textEl.value = text;
      setStatus("Connect before sending", "error");
      return;
    }
    addMessage("Customer", text);
    socket.send(JSON.stringify({event: "utterance", text}));
  }

  function sendSecureOtp() {
    const otpCode = otpEl.value.trim();
    if (!/^\d{6}$/.test(otpCode)) {
      setStatus("Enter a six-digit OTP", "error");
      return;
    }
    if (demoMode) {
      setVoiceStage("verify");
      otpEl.value = "";
      addMessage("System", "OTP submitted through the secure, non-transcript channel.");
      if (otpCode !== "654321" || !demoPendingIntent) {
        setStatus("Enter the demo OTP 654321", "error");
        return;
      }
      demoVerified = true;
      const pending = demoPendingIntent;
      demoPendingIntent = null;
      setStatus("Interactive demo", "connected");
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", pending.outcome);
        maybeShowConvertCta();
      }, 220);
      return;
    }
    if (!socket || socket.readyState !== WebSocket.OPEN) {
      setStatus("Connect before verifying", "error");
      return;
    }
    socket.send(JSON.stringify({event: "secure.otp", otpCode}));
    otpEl.value = "";
    addMessage("System", "OTP submitted through the secure, non-transcript channel.");
  }

  function enableDemoControls(statusLabel, connectLabel) {
    setStatus(statusLabel, "connected");
    listenButton.disabled = !SpeechRecognition;
    sendButton.disabled = false;
    verifyOtpButton.disabled = false;
    stopButton.disabled = false;
    connectButton.disabled = true;
    connectButton.firstChild.textContent = connectLabel;
  }

  function activateDemoMode() {
    if (demoMode || socketOpened) {
      return;
    }
    demoMode = true;
    enableDemoControls("Interactive demo", "Demo ready ");
    setVoiceStage("listen");
    addMessage("System", "Interactive browser mode is ready. Outcomes use safe illustrative data.");
  }

  function setDisconnectedControls() {
    setStatus("Disconnected");
    waveEl.classList.remove("is-active");
    listenButton.disabled = true;
    sendButton.disabled = true;
    verifyOtpButton.disabled = true;
    stopButton.disabled = true;
    connectButton.disabled = false;
    connectButton.firstChild.textContent = "Connect ";
    setVoiceStage("listen");
  }

  function handleDemoUtterance(text) {
    const normalized = text.toLowerCase();
    const industry = INDUSTRIES[currentIndustryKey];

    if (industry.escalation.keywords.some((keyword) => normalized.includes(keyword))) {
      lastEscalated = true;
      lastMatchedPrompt = null;
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", industry.escalation.outcome);
        maybeShowConvertCta();
      }, 220);
      return;
    }

    const matched = industry.prompts.find((prompt) => prompt.keywords.some((keyword) => normalized.includes(keyword)));

    if (!matched) {
      window.setTimeout(() => {
        setVoiceStage("understand");
        addMessage("Agent", industry.supportFallback);
      }, 220);
      return;
    }
    lastMatchedPrompt = matched;
    lastEscalated = false;
    if (!matched.sensitive || demoVerified) {
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", matched.outcome);
        maybeShowConvertCta();
      }, 220);
      return;
    }
    demoPendingIntent = matched;
    window.setTimeout(() => {
      setVoiceStage("verify");
      addMessage("Agent", "I sent a one-time code to ******4567. Enter 654321 using the secure keypad. Do not say the code aloud.");
    }, 220);
  }

  function handleMessage(message) {
    if (message.event === "agent") {
      setVoiceStage("act");
      addMessage("Agent", message.text);
      speak(message.text);
      maybeShowConvertCta();
      return;
    }
    if (message.event === "session.started") {
      setVoiceStage("listen");
      addMessage("System", `Session ${message.sessionId} is ready.`);
      return;
    }
    if (message.event === "ignored") {
      addMessage("System", message.reason || "The event was ignored.");
      return;
    }
    if (message.event === "error") {
      addMessage("System", message.message || "The voice stream reported an error.");
      return;
    }
    addMessage("System", `Runtime event: ${message.event || "unknown"}`);
  }

  function speak(text) {
    if (!("speechSynthesis" in window)) {
      return;
    }
    stopCallPlayback();
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = languageSelect.value || "en-IN";
    utterance.rate = 1;
    utterance.pitch = 1;
    window.speechSynthesis.speak(utterance);
  }

  function addMessage(speaker, text) {
    messageCount += 1;
    emptyState.hidden = true;

    const message = document.createElement("article");
    message.className = `message ${speaker.toLowerCase()}`;

    const meta = document.createElement("div");
    meta.className = "message-meta";
    const who = document.createElement("strong");
    who.textContent = speaker;
    const sequence = document.createElement("span");
    sequence.textContent = String(messageCount).padStart(2, "0");
    meta.append(who, sequence);

    const body = document.createElement("div");
    body.className = "message-body";
    body.textContent = text;

    message.append(meta, body);
    transcriptEl.appendChild(message);
    requestAnimationFrame(() => message.classList.add("is-visible"));
    transcriptEl.scrollTop = transcriptEl.scrollHeight;

    if (demoMode) {
      persistSession();
    }
  }

  function clearTranscript() {
    transcriptEl.querySelectorAll(".message").forEach((element) => element.remove());
    messageCount = 0;
    emptyState.hidden = false;
    setVoiceStage("listen");
    lastMatchedPrompt = null;
    lastEscalated = false;
    hideStageDetail();
    clearPersistedSession();
  }

  function setStatus(value, state = "") {
    statusEl.textContent = value;
    document.body.dataset.voiceState = state || "disconnected";
    const wrapper = statusEl.closest(".connection-state");
    wrapper.classList.remove("connected", "listening", "error");
    if (state) {
      wrapper.classList.add(state);
    }
    statusDot.style.background = state === "error" ? "var(--product-danger)" : state === "listening" ? "var(--product-cyan)" : state === "connected" ? "var(--product-green)" : "#69747c";
  }

  function setVoiceStage(stage) {
    const activeIndex = Math.max(0, routeStages.indexOf(stage));
    document.querySelectorAll("[data-voice-stage]").forEach((item) => {
      const index = routeStages.indexOf(item.dataset.voiceStage);
      item.classList.toggle("is-active", index === activeIndex);
      item.classList.toggle("is-complete", index < activeIndex);
    });
    document.querySelectorAll("[data-mobile-voice-stage]").forEach((item) => {
      const index = routeStages.indexOf(item.dataset.mobileVoiceStage);
      item.classList.toggle("is-active", index === activeIndex);
      item.classList.toggle("is-complete", index < activeIndex);
    });
  }

  // ---------- industry switching ----------

  function populateIndustrySelect() {
    industrySelect.innerHTML = "";
    INDUSTRY_ORDER.forEach((key) => {
      const option = document.createElement("option");
      option.value = key;
      option.textContent = INDUSTRIES[key].label;
      industrySelect.appendChild(option);
    });
  }

  function renderQuickPrompts(industry) {
    quickPromptsEl.innerHTML = "";
    const buttons = [...industry.prompts, industry.escalation];
    buttons.forEach((prompt) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "prompt-button";
      button.dataset.prompt = prompt.text;
      button.innerHTML = `<i data-lucide="${prompt.icon}"></i><span><strong>${prompt.label}</strong><small>${prompt.subtitle}</small></span><i data-lucide="arrow-up-right"></i>`;
      quickPromptsEl.appendChild(button);
    });
    if (window.lucide) {
      window.lucide.createIcons();
    }
  }

  function switchIndustry(key, options = {}) {
    const industry = INDUSTRIES[key] ? key : "financial-services";
    currentIndustryKey = industry;
    const config = INDUSTRIES[industry];

    industrySelect.value = industry;
    industryHint.textContent = config.hint;
    promptsHeading.textContent = config.promptsHeading;
    textEl.placeholder = config.placeholder;
    industryPillLabel.textContent = config.label;
    // Re-queried fresh rather than using the cached industryPillIcon const -- lucide.createIcons()
    // replaces the matched DOM node on every call site across this file (tour steps, quick-prompt
    // renders, the call library...), so any icon element captured once at script-init time goes
    // stale the moment any other icon on the page refreshes.
    const pillIcon = document.getElementById("industryPillIcon");
    if (pillIcon) {
      pillIcon.setAttribute("data-lucide", config.icon);
      if (window.lucide) {
        window.lucide.createIcons();
      }
    }
    document.documentElement.style.setProperty("--industry-accent", config.accent);
    renderQuickPrompts(config);

    try {
      localStorage.setItem(INDUSTRY_KEY, industry);
    } catch {
      /* private-mode storage can throw; the choice just resets next visit, which is fine */
    }

    if (!options.isInitial) {
      demoVerified = false;
      demoPendingIntent = null;
      ctaDismissed = false;
      convertCta.hidden = true;
      clearTranscript();
      showToast(`Switched to ${config.label}`);
    }
  }

  function resolveInitialIndustry() {
    const fromQuery = new URLSearchParams(window.location.search).get("industry");
    if (fromQuery && INDUSTRIES[fromQuery]) {
      return fromQuery;
    }
    try {
      const stored = localStorage.getItem(INDUSTRY_KEY);
      if (stored && INDUSTRIES[stored]) {
        return stored;
      }
    } catch {
      /* ignore, fall through to the default */
    }
    return "financial-services";
  }

  // ---------- session persistence (demo mode only -- a real socket session is server-side and
  // reconnecting a stale sessionId wouldn't reflect real state anyway) ----------

  function persistSession() {
    try {
      const messages = [...transcriptEl.querySelectorAll(".message")].map((message) => ({
        speaker: message.querySelector(".message-meta strong")?.textContent || "System",
        text: message.querySelector(".message-body")?.textContent || ""
      }));
      localStorage.setItem(SESSION_KEY, JSON.stringify({
        industry: currentIndustryKey,
        verified: demoVerified,
        escalated: lastEscalated,
        matchedSubtitle: lastEscalated ? null : lastMatchedPrompt?.subtitle || null,
        ts: Date.now(),
        messages
      }));
    } catch {
      /* private-mode storage can throw; the session just won't survive a reload, which is fine */
    }
  }

  function clearPersistedSession() {
    try {
      localStorage.removeItem(SESSION_KEY);
    } catch {
      /* ignore */
    }
  }

  function restoreSession() {
    let stored;
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      if (!raw) {
        return false;
      }
      stored = JSON.parse(raw);
    } catch {
      return false;
    }
    if (!stored || !Array.isArray(stored.messages) || !stored.messages.length || !INDUSTRIES[stored.industry]) {
      return false;
    }
    if (typeof stored.ts !== "number" || Date.now() - stored.ts > SESSION_MAX_AGE_MS) {
      clearPersistedSession();
      return false;
    }

    switchIndustry(stored.industry, {isInitial: true});
    demoMode = true;
    demoVerified = Boolean(stored.verified);
    lastEscalated = Boolean(stored.escalated);
    lastMatchedPrompt = !lastEscalated && stored.matchedSubtitle
      ? INDUSTRIES[stored.industry].prompts.find((prompt) => prompt.subtitle === stored.matchedSubtitle) || null
      : null;
    enableDemoControls("Interactive demo", "Demo ready ");
    addMessage("System", "Restored your previous conversation.");
    stored.messages.forEach((message) => addMessage(message.speaker, message.text));
    setVoiceStage(demoVerified ? "act" : "listen");
    return true;
  }

  // ---------- stage explainability drill-down ----------

  function stageExplanation(stage) {
    const industry = INDUSTRIES[currentIndustryKey];
    if (stage === "listen") {
      return {icon: "audio-lines", body: "Audio streams from the browser mic or typed text straight into this session -- nothing is recorded or stored beyond it."};
    }
    if (stage === "understand") {
      const label = lastEscalated ? industry.escalation.subtitle : lastMatchedPrompt?.subtitle;
      return {
        icon: "scan-text",
        body: label
          ? `Detected intent: ${label} (illustrative match against ${industry.label}'s configured workflow keywords).`
          : "No intent has been matched yet in this session."
      };
    }
    if (stage === "verify") {
      return {
        icon: "shield-check",
        body: demoVerified
          ? "Identity verified via a one-time password. The code itself is never written to transcript memory."
          : "No verification has happened yet in this session -- sensitive intents in this industry will request one."
      };
    }
    const toolLabel = lastEscalated ? industry.escalation.subtitle : lastMatchedPrompt?.subtitle;
    return {
      icon: "waypoints",
      body: toolLabel
        ? `Scoped tool: ${toolLabel}. Policy: ${industry.policy}. Every action is written to an append-only audit event.`
        : "No tool has been scoped yet in this session."
    };
  }

  function hideStageDetail() {
    stageDetail.hidden = true;
    selectedStageForDetail = null;
    voiceRouteEl.querySelectorAll("[data-voice-stage]").forEach((li) => {
      li.classList.remove("is-selected");
      li.setAttribute("aria-expanded", "false");
    });
  }

  function toggleStageDetail(stage, li) {
    if (selectedStageForDetail === stage && !stageDetail.hidden) {
      hideStageDetail();
      return;
    }
    hideStageDetail();
    const info = stageExplanation(stage);
    // Fresh lookup, not the cached stageDetailIcon const -- see the identical note in
    // switchIndustry() above.
    document.getElementById("stageDetailIcon")?.setAttribute("data-lucide", info.icon);
    stageDetailTitle.textContent = li.querySelector("strong")?.textContent || stage;
    stageDetailBody.textContent = info.body;
    stageDetail.hidden = false;
    selectedStageForDetail = stage;
    li.classList.add("is-selected");
    li.setAttribute("aria-expanded", "true");
    if (window.lucide) {
      window.lucide.createIcons();
    }
  }

  // ---------- mic permission pre-flight ----------

  function micAlreadyExplained() {
    try {
      return localStorage.getItem(MIC_EXPLAINED_KEY) === "1";
    } catch {
      return false;
    }
  }

  function markMicExplained() {
    try {
      localStorage.setItem(MIC_EXPLAINED_KEY, "1");
    } catch {
      /* ignore */
    }
  }

  function onListenButtonClick() {
    if (!SpeechRecognition) {
      return;
    }
    if (micAlreadyExplained()) {
      startVoice();
      return;
    }
    micPreflight.hidden = false;
  }

  // ---------- sample call library (Plivo-style "hear it in action" widgets) ----------
  // Real speech, not a recording: each card queues the industry's CALL_SCRIPTS lines through
  // the browser's own speechSynthesis, alternating a couple of voices/pitches for Agent vs.
  // Customer/System where the browser offers more than one. No audio files, no server cost.

  const speechSupported = "speechSynthesis" in window;
  let cachedVoices = [];

  function refreshVoiceCache() {
    if (speechSupported) {
      cachedVoices = window.speechSynthesis.getVoices();
    }
  }

  if (speechSupported) {
    refreshVoiceCache();
    window.speechSynthesis.addEventListener("voiceschanged", refreshVoiceCache);
  }

  function voiceForSpeaker(speaker) {
    if (!cachedVoices.length) {
      return null;
    }
    const english = cachedVoices.filter((voice) => /^en/i.test(voice.lang));
    const pool = english.length ? english : cachedVoices;
    if (pool.length === 1) {
      return pool[0];
    }
    // Deliberately not gendered by name -- just two distinct voices from whatever the browser
    // offers, so Agent and Customer/System are at least audibly different.
    return speaker === "Agent" ? pool[0] : pool[Math.min(1, pool.length - 1)];
  }

  function estimateSeconds(lines) {
    const words = lines.reduce((sum, line) => sum + line.text.split(/\s+/).length, 0);
    return Math.max(6, Math.round(words / 2.5));
  }

  function formatTime(seconds) {
    const m = Math.floor(seconds / 60);
    const s = Math.round(seconds % 60);
    return `${m}:${String(s).padStart(2, "0")}`;
  }

  function renderCallLibrary() {
    if (!callLibraryRowsEl) return;
    if (!speechSupported) {
      callLibraryRowsEl.innerHTML = "";
      const note = document.createElement("p");
      note.className = "mic-unsupported-note";
      note.style.borderBottom = "0";
      note.textContent = "Speech playback isn't supported in this browser -- try Chrome, Edge, or Safari to hear the sample calls.";
      callLibraryRowsEl.appendChild(note);
      return;
    }
    callLibraryRowsEl.innerHTML = "";
    INDUSTRY_ORDER.forEach((key) => {
      const industry = INDUSTRIES[key];
      const script = CALL_SCRIPTS[key];
      const totalSeconds = estimateSeconds(script.lines);

      const card = document.createElement("article");
      card.className = "call-card";
      card.dataset.callIndustry = key;
      card.style.setProperty("--call-accent", industry.accent);

      const wave = document.createElement("div");
      wave.className = "voice-wave call-card-wave";
      for (let index = 0; index < 24; index += 1) {
        wave.appendChild(document.createElement("span"));
      }

      card.innerHTML = `
        <div class="call-card-head">
          <span class="call-card-icon"><i data-lucide="${industry.icon}"></i></span>
          <div>
            <strong>${industry.label}</strong>
            <small>${script.caption}</small>
          </div>
        </div>
      `;
      card.querySelector(".call-card-head").insertAdjacentElement("afterend", wave);

      const controls = document.createElement("div");
      controls.className = "call-card-controls";
      controls.innerHTML = `
        <button class="call-card-play" type="button" aria-label="Play ${industry.label} sample call">
          <i data-lucide="play"></i>
        </button>
        <div class="call-card-progress"><div class="call-card-progress-fill"></div></div>
        <span class="call-card-time">0:00 / ${formatTime(totalSeconds)}</span>
      `;
      wave.insertAdjacentElement("afterend", controls);

      const transcript = document.createElement("div");
      transcript.className = "call-card-transcript";
      script.lines.forEach((line, index) => {
        const p = document.createElement("p");
        p.dataset.line = String(index);
        p.innerHTML = `<strong>${line.speaker}</strong><span>${line.text}</span>`;
        transcript.appendChild(p);
      });
      controls.insertAdjacentElement("afterend", transcript);

      callLibraryRowsEl.appendChild(card);
    });

    if (window.lucide) {
      window.lucide.createIcons();
    }
  }

  function resetCallCard(playback) {
    if (!playback) {
      return;
    }
    playback.card.querySelector(".call-card-play").classList.remove("is-playing");
    playback.card.querySelector(".call-card-play svg")?.setAttribute("data-lucide", "play");
    playback.card.querySelector(".call-card-wave").classList.remove("is-active");
    playback.card.querySelectorAll(".call-card-transcript p").forEach((p) => {
      p.classList.remove("is-current", "is-done");
    });
    playback.card.querySelector(".call-card-progress-fill").style.width = "0%";
    if (window.lucide) {
      window.lucide.createIcons();
    }
  }

  function stopCallPlayback() {
    if (!callPlayback) {
      return;
    }
    window.speechSynthesis.cancel();
    resetCallCard(callPlayback);
    callPlayback = null;
  }

  function speakCallLine(playback) {
    if (playback !== callPlayback) {
      return;
    }
    const {card, lines} = playback;
    if (playback.index >= lines.length) {
      stopCallPlayback();
      return;
    }
    const line = lines[playback.index];
    const total = lines.length;
    const timeEl = card.querySelector(".call-card-time");
    const totalSeconds = estimateSeconds(lines);

    card.querySelectorAll(".call-card-transcript p").forEach((p, index) => {
      p.classList.toggle("is-current", index === playback.index);
      p.classList.toggle("is-done", index < playback.index);
    });
    const currentP = card.querySelector(`.call-card-transcript p[data-line="${playback.index}"]`);
    currentP?.scrollIntoView({block: "nearest"});
    card.querySelector(".call-card-progress-fill").style.width = `${Math.round((playback.index / total) * 100)}%`;
    if (timeEl) {
      timeEl.textContent = `${formatTime(Math.round((playback.index / total) * totalSeconds))} / ${formatTime(totalSeconds)}`;
    }

    const utterance = new SpeechSynthesisUtterance(line.text);
    const voice = voiceForSpeaker(line.speaker);
    if (voice) {
      utterance.voice = voice;
    }
    utterance.pitch = line.speaker === "Agent" ? 1 : line.speaker === "System" ? 1.15 : 0.92;
    utterance.rate = line.speaker === "System" ? 0.95 : 1;
    utterance.onend = () => {
      if (playback !== callPlayback) {
        return;
      }
      playback.index += 1;
      speakCallLine(playback);
    };
    utterance.onerror = () => {
      if (playback === callPlayback) {
        stopCallPlayback();
      }
    };
    window.speechSynthesis.speak(utterance);
  }

  function playCallCard(card, key) {
    const script = CALL_SCRIPTS[key];
    if (!script) {
      return;
    }

    if (callPlayback && callPlayback.card === card) {
      // Same card clicked again -- pause/resume rather than restart.
      if (window.speechSynthesis.speaking && !window.speechSynthesis.paused) {
        window.speechSynthesis.pause();
        card.querySelector(".call-card-play svg")?.setAttribute("data-lucide", "play");
        card.querySelector(".call-card-wave").classList.remove("is-active");
      } else {
        window.speechSynthesis.resume();
        card.querySelector(".call-card-play svg")?.setAttribute("data-lucide", "pause");
        card.querySelector(".call-card-wave").classList.add("is-active");
      }
      if (window.lucide) {
        window.lucide.createIcons();
      }
      return;
    }

    stopCallPlayback();
    callPlayback = {card, lines: script.lines, index: 0};
    card.querySelector(".call-card-play").classList.add("is-playing");
    card.querySelector(".call-card-play svg")?.setAttribute("data-lucide", "pause");
    card.querySelector(".call-card-wave").classList.add("is-active");
    if (window.lucide) {
      window.lucide.createIcons();
    }
    speakCallLine(callPlayback);
  }

  // ---------- watch a scripted example (no connection, no mic needed) ----------

  function watchExample() {
    if (watchingExample) {
      return;
    }
    watchingExample = true;
    clearTranscript();
    watchExampleButton.disabled = true;
    watchExampleButton.textContent = "Playing example...";

    const industry = INDUSTRIES[currentIndustryKey];
    const sample = industry.prompts[0];
    lastMatchedPrompt = sample;
    lastEscalated = false;
    const finish = () => {
      watchingExample = false;
      watchExampleButton.disabled = false;
      watchExampleButton.innerHTML = '<i data-lucide="play-circle"></i> Watch a 20-second example';
      if (window.lucide) {
        window.lucide.createIcons();
      }
      maybeShowConvertCta();
    };

    const script = sample.sensitive
      ? [
          {delay: 300, run: () => setVoiceStage("listen")},
          {delay: 900, run: () => addMessage("Customer", sample.text)},
          {delay: 1500, run: () => setVoiceStage("understand")},
          {delay: 2400, run: () => addMessage("Agent", "I can help with that. First I need to verify it's really you -- sending a one-time code now.")},
          {delay: 3200, run: () => setVoiceStage("verify")},
          {delay: 4000, run: () => {
            demoVerified = true;
            addMessage("System", "One-time code sent to ******4567. Entered through the secure keypad -- never added to this transcript.");
          }},
          {delay: 5400, run: () => setVoiceStage("act")},
          {delay: 6200, run: () => addMessage("Agent", sample.outcome)},
          {delay: 6900, run: finish}
        ]
      : [
          {delay: 300, run: () => setVoiceStage("listen")},
          {delay: 900, run: () => addMessage("Customer", sample.text)},
          {delay: 1500, run: () => setVoiceStage("understand")},
          {delay: 2200, run: () => setVoiceStage("act")},
          {delay: 3000, run: () => addMessage("Agent", sample.outcome)},
          {delay: 3700, run: finish}
        ];

    script.forEach((step) => window.setTimeout(step.run, step.delay));
  }

  // ---------- convert CTA ----------

  function maybeShowConvertCta() {
    if (ctaDismissed || !convertCta.hidden) {
      return;
    }
    convertCta.hidden = false;
  }

  function dismissConvertCta() {
    ctaDismissed = true;
    convertCta.hidden = true;
  }

  // ---------- toast ----------

  function showToast(text) {
    if (toastTimer) {
      window.clearTimeout(toastTimer);
    }
    toastEl.textContent = text;
    toastEl.hidden = false;
    requestAnimationFrame(() => toastEl.classList.add("is-visible"));
    toastTimer = window.setTimeout(() => {
      toastEl.classList.remove("is-visible");
      window.setTimeout(() => {
        toastEl.hidden = true;
      }, 220);
    }, 2600);
  }

  // ---------- transcript copy / download ----------

  function transcriptAsText() {
    const lines = [];
    transcriptEl.querySelectorAll(".message").forEach((message) => {
      const speaker = message.querySelector(".message-meta strong")?.textContent || "Unknown";
      const body = message.querySelector(".message-body")?.textContent || "";
      lines.push(`${speaker}: ${body}`);
    });
    return lines.join("\n");
  }

  async function copyTranscript() {
    const text = transcriptAsText();
    if (!text) {
      showToast("Nothing to copy yet");
      return;
    }
    try {
      await navigator.clipboard.writeText(text);
      showToast("Transcript copied");
    } catch {
      showToast("Couldn't copy -- select and copy manually");
    }
  }

  function downloadTranscript() {
    const text = transcriptAsText();
    if (!text) {
      showToast("Nothing to download yet");
      return;
    }
    const blob = new Blob([text], {type: "text/plain"});
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `holos-voice-demo-${sessionIdEl.value || "session"}.txt`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    showToast("Transcript downloaded");
  }

  // ---------- guided tour ----------

  function goToTourStep(index) {
    tourStep = Math.max(0, Math.min(TOUR_STEP_COUNT - 1, index));
    tourOverlay.querySelectorAll("[data-tour-step]").forEach((step) => {
      step.classList.toggle("is-active", Number(step.dataset.tourStep) === tourStep);
    });
    tourOverlay.querySelectorAll(".voice-tour-dots i").forEach((dot, dotIndex) => {
      dot.classList.toggle("is-active", dotIndex === tourStep);
    });
    tourNextButton.textContent = "";
    if (tourStep === TOUR_STEP_COUNT - 1) {
      tourNextButton.innerHTML = 'Got it <i data-lucide="check"></i>';
    } else {
      tourNextButton.innerHTML = 'Next <i data-lucide="arrow-right"></i>';
    }
    if (window.lucide) {
      window.lucide.createIcons();
    }
  }

  function openTour() {
    goToTourStep(0);
    tourOverlay.hidden = false;
  }

  function closeTour(markSeen) {
    tourOverlay.hidden = true;
    if (markSeen) {
      try {
        localStorage.setItem(TOUR_SEEN_KEY, "1");
      } catch {
        /* private-mode storage can throw; the tour just replays next visit, which is fine */
      }
    }
  }

  function tourSeenBefore() {
    try {
      return localStorage.getItem(TOUR_SEEN_KEY) === "1";
    } catch {
      return false;
    }
  }

  connectButton.addEventListener("click", connect);
  listenButton.addEventListener("click", onListenButtonClick);
  stopButton.addEventListener("click", stop);
  sendButton.addEventListener("click", sendText);
  verifyOtpButton.addEventListener("click", sendSecureOtp);
  clearButton.addEventListener("click", clearTranscript);
  watchExampleButton.addEventListener("click", watchExample);
  copyTranscriptButton.addEventListener("click", copyTranscript);
  downloadTranscriptButton.addEventListener("click", downloadTranscript);
  dismissConvertCtaButton.addEventListener("click", dismissConvertCta);

  tourCloseButton.addEventListener("click", () => closeTour(true));
  tourSkipButton.addEventListener("click", () => closeTour(true));
  tourNextButton.addEventListener("click", () => {
    if (tourStep === TOUR_STEP_COUNT - 1) {
      closeTour(true);
      return;
    }
    goToTourStep(tourStep + 1);
  });
  tourOverlay.addEventListener("click", (event) => {
    if (event.target === tourOverlay) {
      closeTour(true);
    }
  });
  replayTourLink.addEventListener("click", (event) => {
    event.preventDefault();
    openTour();
  });

  if (!tourSeenBefore()) {
    window.setTimeout(openTour, 900);
  }

  textEl.addEventListener("keydown", (event) => {
    if ((event.metaKey || event.ctrlKey) && event.key === "Enter") {
      sendText();
    }
  });

  otpEl.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      sendSecureOtp();
    }
  });

  quickPromptsEl.addEventListener("click", (event) => {
    const button = event.target.closest("[data-prompt]");
    if (!button) {
      return;
    }
    textEl.value = button.dataset.prompt;
    textEl.focus();
  });

  industrySelect.addEventListener("change", () => switchIndustry(industrySelect.value));

  languageSelect.addEventListener("change", () => {
    try {
      localStorage.setItem(LANGUAGE_KEY, languageSelect.value);
    } catch {
      /* ignore */
    }
  });

  micPreflightContinueButton.addEventListener("click", () => {
    markMicExplained();
    micPreflight.hidden = true;
    startVoice();
  });
  micPreflightDismissButton.addEventListener("click", () => {
    markMicExplained();
    micPreflight.hidden = true;
  });

  voiceRouteEl.addEventListener("click", (event) => {
    const li = event.target.closest("[data-voice-stage]");
    if (li) {
      toggleStageDetail(li.dataset.voiceStage, li);
    }
  });
  voiceRouteEl.addEventListener("keydown", (event) => {
    if (event.key !== "Enter" && event.key !== " ") {
      return;
    }
    const li = event.target.closest("[data-voice-stage]");
    if (!li) {
      return;
    }
    event.preventDefault();
    toggleStageDetail(li.dataset.voiceStage, li);
  });
  stageDetailCloseButton.addEventListener("click", hideStageDetail);

  callLibraryRowsEl?.addEventListener("click", (event) => {
    const button = event.target.closest(".call-card-play");
    if (!button) {
      return;
    }
    const card = button.closest(".call-card");
    if (card) {
      playCallCard(card, card.dataset.callIndustry);
    }
  });
  window.addEventListener("beforeunload", () => {
    if (speechSupported) {
      window.speechSynthesis.cancel();
    }
  });
  renderCallLibrary();

  populateIndustrySelect();

  try {
    const storedLanguage = localStorage.getItem(LANGUAGE_KEY);
    if (storedLanguage) {
      languageSelect.value = storedLanguage;
    }
  } catch {
    /* ignore */
  }

  if (isMobileViewport()) {
    mobileVoiceNote.hidden = false;
  }

  const queryIndustry = new URLSearchParams(window.location.search).get("industry");
  if (!queryIndustry && restoreSession()) {
    // restoreSession already switched industry and replayed the transcript
  } else {
    switchIndustry(resolveInitialIndustry(), {isInitial: true});
  }

  for (let index = 0; index < 56; index += 1) {
    const bar = document.createElement("span");
    waveEl.appendChild(bar);
  }
})();
