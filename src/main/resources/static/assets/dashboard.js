(function () {
  "use strict";

  const endpoint = document.body.dataset.dashboardEndpoint || "/api/v1/admin/dashboard";
  const demoCallEndpoint = "/api/v1/voice/twilio/demo-call";
  const formatter = new Intl.DateTimeFormat(undefined, {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    day: "2-digit",
    month: "short"
  });
  const intentPalette = ["#55ddff", "#60e6ad", "#ffb340", "#ff7594", "#e6ff63", "#91a7ff"];

  const refreshButton = document.querySelector("#refreshButton");
  const demoCallButton = document.querySelector("#demoCallButton");
  const callsSearch = document.querySelector("#callsSearch");
  const auditSearch = document.querySelector("#auditSearch");
  const sidebarCollapse = document.querySelector("#sidebarCollapse");
  const callFilterButtons = Array.from(document.querySelectorAll("[data-call-filter]"));

  let currentSummary = null;
  let activeCallFilter = "all";

  refreshButton.addEventListener("click", loadDashboard);
  demoCallButton.addEventListener("click", startDemoCall);
  callsSearch.addEventListener("input", () => renderCalls(currentSummary?.calls || []));
  auditSearch.addEventListener("input", () => renderAuditLogs(currentSummary?.auditLogs || []));
  sidebarCollapse.addEventListener("click", toggleSidebar);

  callFilterButtons.forEach((button) => {
    button.addEventListener("click", () => {
      activeCallFilter = button.dataset.callFilter;
      callFilterButtons.forEach((item) => {
        const selected = item === button;
        item.classList.toggle("is-active", selected);
        item.setAttribute("aria-selected", String(selected));
      });
      renderCalls(currentSummary?.calls || []);
    });
  });

  setupSectionNavigation();
  restoreSidebarState();
  loadDashboard();
  window.setInterval(loadDashboard, 10000);

  async function startDemoCall() {
    const status = document.querySelector("#demoCallStatus");
    const toNumber = document.querySelector("#demoCallToNumber").value.trim();
    status.classList.remove("error");
    if (document.body.classList.contains("is-demo-data")) {
      status.classList.add("error");
      status.textContent = "Telephony requires a connected provider.";
      return;
    }
    status.textContent = "Starting outbound call";
    demoCallButton.disabled = true;

    try {
      const payload = toNumber ? {toNumber} : {};
      const response = await fetch(demoCallEndpoint, {
        method: "POST",
        headers: {
          "Accept": "application/json",
          "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
      });
      const body = await response.json().catch(() => ({}));
      if (!response.ok || !body.callSid) {
        const fallbackMessage = response.ok
          ? "Telephony requires a connected provider."
          : `Demo call failed with HTTP ${response.status}`;
        throw new Error(body.detail || body.message || fallbackMessage);
      }
      status.textContent = `Call queued / ${body.callSid || "pending"}`;
      await loadDashboard();
    } catch (error) {
      status.classList.add("error");
      status.textContent = error.message;
    } finally {
      demoCallButton.disabled = false;
    }
  }

  async function loadDashboard() {
    refreshButton.disabled = true;
    refreshButton.classList.add("is-refreshing");
    try {
      const response = await fetch(endpoint, {headers: {"Accept": "application/json"}});
      if (!response.ok) {
        throw new Error(`Dashboard API returned ${response.status}`);
      }
      render(await response.json());
      document.body.classList.remove("is-demo-data");
      document.body.dataset.dashboardMode = "live";
    } catch (error) {
      render(demoSummary());
      const updatedAt = document.querySelector("#updatedAt");
      updatedAt.classList.remove("error");
      updatedAt.textContent = "Illustrative demo data / backend connection pending";
      document.body.classList.add("is-demo-data");
      document.body.dataset.dashboardMode = "illustrative";
    } finally {
      refreshButton.disabled = false;
      window.setTimeout(() => refreshButton.classList.remove("is-refreshing"), 180);
    }
  }

  function demoSummary() {
    const now = new Date();
    const minutesAgo = (minutes) => new Date(now.getTime() - minutes * 60000).toISOString();
    return {
      generatedAt: now.toISOString(),
      activeCalls: 3,
      completedCalls: 125,
      totalCalls: 128,
      escalations: 7,
      blockedCardCases: 4,
      averageHandlingTimeSeconds: 96,
      intents: {TRAVEL_REBOOK: 44, BALANCE_INQUIRY: 31, ORDER_STATUS: 28, HUMAN_ESCALATION: 7},
      calls: [
        {sessionId: "call-8F31", callerPhoneNumber: "+91*******210", customerId: "cust-3210", intent: "TRAVEL_REBOOK", status: "ACTIVE", handlingTimeSeconds: 42, startedAt: minutesAgo(1), lastToolName: "route_search", lastToolReference: "route-882", escalationRequired: false},
        {sessionId: "call-2C17", callerPhoneNumber: "+91*******877", customerId: "cust-9877", intent: "BALANCE_INQUIRY", status: "VERIFYING", handlingTimeSeconds: 68, startedAt: minutesAgo(3), lastToolName: "otp_challenge", lastToolReference: "otp-214", escalationRequired: false},
        {sessionId: "call-9D22", callerPhoneNumber: "+91*******441", customerId: "cust-1441", intent: "HUMAN_ESCALATION", status: "HANDOFF", handlingTimeSeconds: 117, startedAt: minutesAgo(5), lastToolName: "human_handoff", lastToolReference: "queue-17", escalationRequired: true, escalationReason: "CUSTOMER_REQUESTED_AGENT"}
      ],
      blockedCardCaseRows: [
        {caseId: "case-CB42", callSessionId: "call-4A08", customerId: "cust-5582", status: "BLOCKED", maskedCardReference: "**** 4242", reason: "Card reported lost", createdAt: minutesAgo(18)}
      ],
      auditLogs: [
        {eventId: "evt-1048", type: "OutcomePresented", aggregateId: "call-8F31", status: "PUBLISHED", occurredAt: minutesAgo(1), payloadJson: "{\"intent\":\"TRAVEL_REBOOK\",\"confidence\":0.98}"},
        {eventId: "evt-1047", type: "OtpChallengeCreated", aggregateId: "call-2C17", status: "PUBLISHED", occurredAt: minutesAgo(3), payloadJson: "{\"channel\":\"VOICE\",\"redacted\":true}"},
        {eventId: "evt-1046", type: "AgentTransferred", aggregateId: "call-9D22", status: "PUBLISHED", occurredAt: minutesAgo(5), payloadJson: "{\"queue\":\"customer-care\",\"contextAttached\":true}"}
      ]
    };
  }

  function render(summary) {
    currentSummary = summary;
    setText("activeCalls", summary.activeCalls);
    setText("completedCalls", summary.completedCalls);
    setText("totalCalls", summary.totalCalls);
    setText("escalations", summary.escalations);
    setText("blockedCards", summary.blockedCardCases);
    setText("averageHandlingTime", formatDuration(summary.averageHandlingTimeSeconds));
    setText("updatedAt", `Synced ${formatTime(summary.generatedAt)}`);
    document.querySelector("#updatedAt").classList.remove("error");

    renderCalls(summary.calls || []);
    renderIntents(summary.intents || {});
    renderBlockedCards(summary.blockedCardCaseRows || []);
    renderAuditLogs(summary.auditLogs || []);
  }

  function renderCalls(calls) {
    const query = callsSearch.value.trim().toLowerCase();
    const filtered = calls.filter((call) => {
      const status = String(call.status || "").toLowerCase();
      const isHandoff = call.escalationRequired || status === "handoff" || status === "escalated";
      const matchesFilter = activeCallFilter === "all"
        || (activeCallFilter === "active" && ["active", "verifying", "listening"].includes(status))
        || (activeCallFilter === "handoff" && isHandoff);
      const searchable = [call.sessionId, call.callerPhoneNumber, call.customerId, call.intent, call.status, call.lastToolName]
        .join(" ")
        .toLowerCase();
      return matchesFilter && (!query || searchable.includes(query));
    });

    setText("callCount", `${filtered.length} of ${calls.length} records`);
    toggleEmpty("callsEmpty", filtered.length === 0);
    document.querySelector("#callsBody").innerHTML = filtered.map((call) => `
      <tr>
        <td data-label="Session"><code>${escapeHtml(call.sessionId)}</code></td>
        <td data-label="Caller">${escapeHtml(call.callerPhoneNumber || "unknown")}<br><code>${escapeHtml(call.customerId || "")}</code></td>
        <td data-label="Intent">${badge(call.intent)}</td>
        <td data-label="Status">${badge(call.status, call.status)}</td>
        <td data-label="Handling">${formatDuration(call.handlingTimeSeconds)}<br><code>${formatTime(call.startedAt)}</code></td>
        <td data-label="Last tool">${escapeHtml(call.lastToolName || "-")}<br><code>${escapeHtml(call.lastToolReference || "")}</code></td>
        <td data-label="Handoff">${call.escalationRequired ? badge(call.escalationReason || "HANDOFF", "handoff") : "-"}</td>
      </tr>
    `).join("");
  }

  function renderIntents(intents) {
    const entries = Object.entries(intents).sort((left, right) => right[1] - left[1]);
    const max = Math.max(1, ...entries.map(([, count]) => count));
    const total = entries.reduce((sum, [, count]) => sum + Number(count || 0), 0);
    setText("intentCount", `${entries.length} detected`);
    setText("intentTotal", total);
    toggleEmpty("intentsEmpty", entries.length === 0);

    document.querySelector("#intentList").innerHTML = entries.map(([intent, count]) => `
      <div class="intent-row">
        <strong title="${escapeHtml(intent)}">${escapeHtml(intent)}</strong>
        <div class="intent-bar" aria-label="${escapeHtml(intent)} ${count}"><span style="width:${Math.max(4, (count / max) * 100)}%"></span></div>
        <span>${count}</span>
      </div>
    `).join("");

    const donut = document.querySelector("#intentDonut");
    if (!entries.length || total <= 0) {
      donut.style.setProperty("--intent-chart", "conic-gradient(rgba(255,255,255,.08) 0 100%)");
      donut.setAttribute("aria-label", "No intents routed");
      return;
    }

    let cursor = 0;
    const segments = entries.map(([, count], index) => {
      const start = cursor;
      cursor += (Number(count) / total) * 100;
      return `${intentPalette[index % intentPalette.length]} ${start.toFixed(2)}% ${cursor.toFixed(2)}%`;
    });
    donut.style.setProperty("--intent-chart", `conic-gradient(${segments.join(",")})`);
    donut.setAttribute("aria-label", `${total} routed intents across ${entries.length} types`);
  }

  function renderBlockedCards(cases) {
    setText("blockedCardCount", `${cases.length} records`);
    toggleEmpty("blockedCardsEmpty", cases.length === 0);
    document.querySelector("#blockedCardsBody").innerHTML = cases.map((row) => `
      <tr>
        <td data-label="Case"><code>${escapeHtml(row.caseId)}</code><br><code>${escapeHtml(row.callSessionId || "")}</code></td>
        <td data-label="Customer"><code>${escapeHtml(row.customerId)}</code></td>
        <td data-label="Status">${badge(row.status, row.status)}</td>
        <td data-label="Card">${escapeHtml(row.maskedCardReference || "-")}</td>
        <td data-label="Reason">${escapeHtml(row.reason)}</td>
        <td data-label="Created">${formatTime(row.createdAt)}</td>
      </tr>
    `).join("");
  }

  function renderAuditLogs(events) {
    const query = auditSearch.value.trim().toLowerCase();
    const filtered = events.filter((event) => !query || [event.eventId, event.type, event.aggregateId, event.status, event.payloadJson]
      .join(" ")
      .toLowerCase()
      .includes(query));

    setText("auditCount", `${filtered.length} of ${events.length} records`);
    toggleEmpty("auditEmpty", filtered.length === 0);
    document.querySelector("#auditBody").innerHTML = filtered.map((event) => `
      <tr>
        <td data-label="Event"><code>${escapeHtml(event.eventId)}</code></td>
        <td data-label="Type">${escapeHtml(event.type)}</td>
        <td data-label="Aggregate"><code>${escapeHtml(event.aggregateId)}</code></td>
        <td data-label="Status">${badge(event.status, event.status)}</td>
        <td data-label="Occurred">${formatTime(event.occurredAt)}</td>
        <td class="payload" data-label="Payload" title="${escapeHtml(event.payloadJson || "")}"><code>${escapeHtml(event.payloadJson || "")}</code></td>
      </tr>
    `).join("");
  }

  function toggleSidebar() {
    document.body.classList.toggle("sidebar-collapsed");
    const collapsed = document.body.classList.contains("sidebar-collapsed");
    sidebarCollapse.setAttribute("aria-label", collapsed ? "Expand operations navigation" : "Collapse operations navigation");
    sidebarCollapse.title = collapsed ? "Expand navigation" : "Collapse navigation";
    try {
      localStorage.setItem("holosOpsSidebar", collapsed ? "collapsed" : "expanded");
    } catch {
      // Storage is optional for the operations view.
    }
  }

  function restoreSidebarState() {
    try {
      if (localStorage.getItem("holosOpsSidebar") === "collapsed") {
        document.body.classList.add("sidebar-collapsed");
        sidebarCollapse.setAttribute("aria-label", "Expand operations navigation");
        sidebarCollapse.title = "Expand navigation";
      }
    } catch {
      // Keep the expanded default when storage is unavailable.
    }
  }

  function setupSectionNavigation() {
    const links = Array.from(document.querySelectorAll(".ops-nav a[href^='#']"));
    const sections = links.map((link) => document.querySelector(link.getAttribute("href"))).filter(Boolean);
    if (!("IntersectionObserver" in window) || !sections.length) {
      return;
    }
    const observer = new IntersectionObserver((entries) => {
      const visible = entries.filter((entry) => entry.isIntersecting).sort((left, right) => right.intersectionRatio - left.intersectionRatio)[0];
      if (!visible) {
        return;
      }
      links.forEach((link) => {
        const active = link.getAttribute("href") === `#${visible.target.id}`;
        link.classList.toggle("active", active);
        if (active) link.setAttribute("aria-current", "page");
        else link.removeAttribute("aria-current");
      });
    }, {rootMargin: "-18% 0px -68%", threshold: [0, 0.1, 0.35]});
    sections.forEach((section) => observer.observe(section));
  }

  function badge(value, styleValue = value) {
    const css = String(styleValue || "").toLowerCase().replace(/[^a-z0-9_-]/g, "_");
    return `<span class="badge ${css}">${escapeHtml(value || "-")}</span>`;
  }

  function setText(id, value) {
    document.getElementById(id).textContent = value;
  }

  function toggleEmpty(id, visible) {
    document.getElementById(id).style.display = visible ? "flex" : "none";
  }

  function formatTime(value) {
    return value ? formatter.format(new Date(value)) : "-";
  }

  function formatDuration(seconds) {
    const safe = Math.max(0, Math.round(Number(seconds) || 0));
    if (safe < 60) {
      return `${safe}s`;
    }
    const minutes = Math.floor(safe / 60);
    return `${minutes}m ${safe % 60}s`;
  }

  function escapeHtml(value) {
    return String(value ?? "")
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#039;");
  }
})();
