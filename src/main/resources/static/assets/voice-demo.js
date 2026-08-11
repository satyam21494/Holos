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
  const mediaEndpoint = document.body.dataset.mediaEndpoint || "/media-stream";
  const routeStages = ["listen", "understand", "verify", "act"];

  let socket;
  let recognition;
  let messageCount = 0;
  let socketOpened = false;
  let stopRequested = false;
  let demoMode = false;
  let demoVerified = false;
  let demoPendingIntent = null;

  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SpeechRecognition) {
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
    recognition.lang = "en-US";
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
      const intent = demoPendingIntent;
      demoPendingIntent = null;
      setStatus("Interactive demo", "connected");
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", demoOutcome(intent));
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

  function activateDemoMode() {
    if (demoMode || socketOpened) {
      return;
    }
    demoMode = true;
    setStatus("Interactive demo", "connected");
    setVoiceStage("listen");
    listenButton.disabled = !SpeechRecognition;
    sendButton.disabled = false;
    verifyOtpButton.disabled = false;
    stopButton.disabled = false;
    connectButton.disabled = true;
    connectButton.firstChild.textContent = "Demo ready ";
    addMessage("System", "Interactive browser mode is ready. Banking outcomes use safe illustrative data.");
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
    if (normalized.includes("human") || normalized.includes("fraud") || normalized.includes("specialist")) {
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", "I am transferring you to a customer care specialist with the conversation context attached.");
      }, 220);
      return;
    }

    let intent = "support";
    if (normalized.includes("block") || normalized.includes("lost card")) intent = "card";
    else if (normalized.includes("balance") || normalized.includes("account")) intent = "balance";
    else if (normalized.includes("loan") || normalized.includes("emi")) intent = "loan";

    if (intent === "support") {
      window.setTimeout(() => {
        setVoiceStage("understand");
        addMessage("Agent", "I can help with account balances, lost cards, loan EMI details, or a human handoff.");
      }, 220);
      return;
    }
    if (demoVerified) {
      window.setTimeout(() => {
        setVoiceStage("act");
        addMessage("Agent", demoOutcome(intent));
      }, 220);
      return;
    }
    demoPendingIntent = intent;
    window.setTimeout(() => {
      setVoiceStage("verify");
      addMessage("Agent", "I sent a one-time code to ******4567. Enter 654321 using the secure keypad. Do not say the code aloud.");
    }, 220);
  }

  function demoOutcome(intent) {
    if (intent === "card") {
      return "Your card has been blocked. Illustrative case CB-2048 is ready for review.";
    }
    if (intent === "loan") {
      return "Your illustrative next EMI is 42,150 INR, due on the fifth business day of next month.";
    }
    return "Your illustrative available balance is 128,450.75 INR for account ****6789.";
  }

  function handleMessage(message) {
    if (message.event === "agent") {
      setVoiceStage("act");
      addMessage("Agent", message.text);
      speak(message.text);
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
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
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
  }

  function clearTranscript() {
    transcriptEl.querySelectorAll(".message").forEach((element) => element.remove());
    messageCount = 0;
    emptyState.hidden = false;
    setVoiceStage("listen");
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

  connectButton.addEventListener("click", connect);
  listenButton.addEventListener("click", startVoice);
  stopButton.addEventListener("click", stop);
  sendButton.addEventListener("click", sendText);
  verifyOtpButton.addEventListener("click", sendSecureOtp);
  clearButton.addEventListener("click", clearTranscript);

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

  document.querySelectorAll("[data-prompt]").forEach((button) => {
    button.addEventListener("click", () => {
      textEl.value = button.dataset.prompt;
      textEl.focus();
    });
  });

  for (let index = 0; index < 56; index += 1) {
    const bar = document.createElement("span");
    waveEl.appendChild(bar);
  }
})();
