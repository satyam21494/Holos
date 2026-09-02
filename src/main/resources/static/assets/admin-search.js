(function () {
  "use strict";

  // Everything DashboardController's single fixed-size summary endpoint couldn't cover: real
  // search/pagination over the full dataset (not just the summary's 20-40 row window), the
  // card-unblock reversal action, outbox-queue health, the tenant leaderboard, and the admin
  // action audit trail. See AdminOpsController's own javadoc for the backend side of this.

  const callsSearchEndpoint = "/api/v1/admin/calls/search";
  const auditSearchEndpoint = "/api/v1/admin/audit-logs/search";
  const cardBlocksSearchEndpoint = "/api/v1/admin/card-blocks/search";
  const unblockEndpoint = (caseId) => `/api/v1/admin/card-blocks/${encodeURIComponent(caseId)}/unblock`;
  const leaderboardEndpoint = "/api/v1/admin/tenants/leaderboard";
  const outboxHealthEndpoint = "/api/v1/admin/outbox/health";
  const adminActionsEndpoint = "/api/v1/admin/actions";

  const formatter = new Intl.DateTimeFormat(undefined, {
    hour: "2-digit", minute: "2-digit", day: "2-digit", month: "short"
  });

  document.addEventListener("DOMContentLoaded", () => {
    if (!document.getElementById("card-cases")) {
      return;
    }
    initCrossDatasetSearch();
    initCardBlocks();
    initOutboxHealth();
    initLeaderboard();
    initAdminActions();
    initRecordDetail();
  });

  // ---------------------------------------------------------------------- record detail ----
  // Every table on this dashboard (calls, audit logs, card cases, incidents, the leaderboard,
  // admin actions) renders its rows with the full record serialized into a data-record
  // attribute -- one shared delegated listener here opens the same detail overlay for any of
  // them, rather than five different single-purpose modals. Delegated on `document` since rows
  // are re-rendered constantly (auto-refresh, search, load-more) and a listener bound to a
  // specific tbody would need re-attaching after every render; delegation just reads whatever
  // is in the DOM at click time.

  function initRecordDetail() {
    const overlay = document.querySelector("#recordDetailOverlay");
    if (!overlay) return;
    document.addEventListener("click", (event) => {
      if (event.target.closest("button, a, input, select, textarea")) {
        return; // A row's own action (Unblock, Post update, ...) takes priority over "view".
      }
      const row = event.target.closest("tr[data-record]");
      if (row) openRecordDetail(row);
    });
    document.addEventListener("keydown", (event) => {
      if (event.key !== "Enter" && event.key !== " ") return;
      const row = event.target.closest("tr[data-record]");
      if (!row) return;
      event.preventDefault();
      openRecordDetail(row);
    });
    document.querySelector("#recordDetailClose").addEventListener("click", closeRecordDetail);
    overlay.addEventListener("click", (event) => {
      if (event.target === overlay) closeRecordDetail();
    });
    document.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && !overlay.hidden) closeRecordDetail();
    });
  }

  function openRecordDetail(row) {
    let record;
    try {
      record = JSON.parse(row.dataset.record);
    } catch {
      return;
    }
    setText("recordDetailTitle", row.dataset.recordTitle || "Record detail");
    document.querySelector("#recordDetailFields").innerHTML = Object.entries(record)
      .map(([key, value]) => `
        <dt>${escapeHtml(splitCamelCase(key))}</dt>
        <dd>${escapeHtml(formatFieldValue(value))}</dd>
      `).join("");
    document.querySelector("#recordDetailOverlay").hidden = false;
  }

  function closeRecordDetail() {
    document.querySelector("#recordDetailOverlay").hidden = true;
  }

  function splitCamelCase(key) {
    const spaced = key.replace(/([a-z0-9])([A-Z])/g, "$1 $2");
    return spaced.charAt(0).toUpperCase() + spaced.slice(1);
  }

  function formatFieldValue(value) {
    if (value === null || value === undefined || value === "") {
      return "-";
    }
    if (typeof value === "object") {
      return JSON.stringify(value, null, 2);
    }
    return String(value);
  }

  // ---------------------------------------------------------- cross-dataset search ----
  // The existing #callsSearch / #auditSearch boxes only ever filtered the ~30-40 rows the
  // summary endpoint already loaded -- real when someone is scanning what's on screen, useless
  // when they're looking for one call among 10,000. Debounced: non-empty query -> replace the
  // table with a real search across the full dataset; empty query -> fall back to whatever
  // dashboard.js's own summary-driven render already put there.

  function initCrossDatasetSearch() {
    const callsSearch = document.querySelector("#callsSearch");
    const auditSearch = document.querySelector("#auditSearch");
    if (callsSearch) callsSearch.addEventListener("input", debounce(() => runCallsSearch(callsSearch.value.trim()), 300));
    if (auditSearch) auditSearch.addEventListener("input", debounce(() => runAuditSearch(auditSearch.value.trim()), 300));
  }

  async function runCallsSearch(query) {
    if (!query) {
      return; // dashboard.js's own input listener already restored the summary-window view.
    }
    try {
      const page = await fetchJson(`${callsSearchEndpoint}?query=${encodeURIComponent(query)}&size=50`);
      const rows = page.body.content;
      setText("callCount", `${page.body.totalElements} matching (searched every tenant, not just this window)`);
      toggleEmpty("callsEmpty", rows.length === 0);
      document.querySelector("#callsBody").innerHTML = rows.map((call) => `
        <tr data-record="${escapeHtml(JSON.stringify(call))}" data-record-title="Call ${escapeHtml(call.sessionId)}" tabindex="0">
          <td data-label="Session"><code>${escapeHtml(call.sessionId)}</code><br><code>${escapeHtml(call.tenantId)}</code></td>
          <td data-label="Caller">${escapeHtml(call.callerPhoneNumber || "unknown")}<br><code>${escapeHtml(call.customerId || "")}</code></td>
          <td data-label="Intent">${badge(call.intent)}</td>
          <td data-label="Status">${badge(call.status, call.status)}</td>
          <td data-label="Handling">${formatDuration(call.handlingTimeSeconds)}<br><code>${formatTime(call.startedAt)}</code></td>
          <td data-label="Last tool">${escapeHtml(call.lastToolName || "-")}<br><code>${escapeHtml(call.lastToolReference || "")}</code></td>
          <td data-label="Handoff">${call.escalationRequired ? badge(call.escalationReason || "HANDOFF", "handoff") : "-"}</td>
        </tr>
      `).join("");
    } catch (error) {
      setText("callCount", `Search failed: ${error.message}`);
    }
  }

  async function runAuditSearch(query) {
    if (!query) {
      return;
    }
    try {
      const page = await fetchJson(`${auditSearchEndpoint}?query=${encodeURIComponent(query)}&size=50`);
      const rows = page.body.content;
      setText("auditCount", `${page.body.totalElements} matching (searched every tenant, not just this window)`);
      toggleEmpty("auditEmpty", rows.length === 0);
      document.querySelector("#auditBody").innerHTML = rows.map((event) => `
        <tr data-record="${escapeHtml(JSON.stringify(event))}" data-record-title="Audit event ${escapeHtml(event.eventId)}" tabindex="0">
          <td data-label="Event"><code>${escapeHtml(event.eventId)}</code></td>
          <td data-label="Type">${escapeHtml(event.type)}</td>
          <td data-label="Aggregate"><code>${escapeHtml(event.aggregateId)}</code></td>
          <td data-label="Status">${badge(event.status, event.status)}</td>
          <td data-label="Occurred">${formatTime(event.occurredAt)}</td>
          <td class="payload" data-label="Payload" title="${escapeHtml(event.payloadJson || "")}"><code>${escapeHtml(event.payloadJson || "")}</code></td>
        </tr>
      `).join("");
    } catch (error) {
      setText("auditCount", `Search failed: ${error.message}`);
    }
  }

  // ---------------------------------------------------------------------- card blocks ----
  // Full ownership of #card-cases: real pagination (the summary caps at 20 of however many
  // really exist), a status filter, and the unblock reversal action -- none of which existed
  // before this pass. dashboard.js no longer touches this table; see its own comment there.

  let cardBlocksPage = 0;
  let cardBlocksStatus = "";
  let cardBlocksRows = [];

  function initCardBlocks() {
    document.querySelectorAll("[data-cardblock-filter]").forEach((button) => {
      button.addEventListener("click", () => {
        cardBlocksStatus = button.dataset.cardblockFilter;
        document.querySelectorAll("[data-cardblock-filter]").forEach((item) => {
          const selected = item === button;
          item.classList.toggle("is-active", selected);
          item.setAttribute("aria-selected", String(selected));
        });
        loadCardBlocks(false);
      });
    });
    document.querySelector("#cardBlocksLoadMore").addEventListener("click", () => loadCardBlocks(true));
    document.querySelector("#blockedCardsBody").addEventListener("click", onCardBlockAction);
    loadCardBlocks(false);
  }

  async function loadCardBlocks(append) {
    if (!append) {
      cardBlocksPage = 0;
      cardBlocksRows = [];
    }
    const statusParam = cardBlocksStatus ? `&status=${encodeURIComponent(cardBlocksStatus)}` : "";
    try {
      const page = await fetchJson(`${cardBlocksSearchEndpoint}?page=${cardBlocksPage}&size=20${statusParam}`);
      cardBlocksRows = append ? cardBlocksRows.concat(page.body.content) : page.body.content;
      renderCardBlocks(page.body.totalElements);
      const loadMore = document.querySelector("#cardBlocksLoadMore");
      loadMore.hidden = cardBlocksPage + 1 >= page.body.totalPages;
      if (!loadMore.hidden) {
        cardBlocksPage += 1;
      }
    } catch (error) {
      setText("blockedCardCount", `Failed to load: ${error.message}`);
    }
  }

  function renderCardBlocks(totalElements) {
    setText("blockedCardCount", `${cardBlocksRows.length} of ${totalElements} records`);
    toggleEmpty("blockedCardsEmpty", cardBlocksRows.length === 0);
    document.querySelector("#blockedCardsBody").innerHTML = cardBlocksRows.map((row) => `
      <tr data-record="${escapeHtml(JSON.stringify(row))}" data-record-title="Card case ${escapeHtml(row.caseId)}" tabindex="0">
        <td data-label="Case"><code>${escapeHtml(row.caseId)}</code><br><code>${escapeHtml(row.callSessionId || "")}</code></td>
        <td data-label="Customer"><code>${escapeHtml(row.customerId)}</code></td>
        <td data-label="Status">${badge(row.status, row.status)}</td>
        <td data-label="Card">${escapeHtml(row.maskedCardReference || "-")}</td>
        <td data-label="Reason">${escapeHtml(row.reason)}</td>
        <td data-label="Created">${formatTime(row.createdAt)}</td>
        <td data-label="Actions">${row.status === "BLOCKED"
          ? `<button class="product-button" type="button" data-unblock="${escapeHtml(row.caseId)}">Unblock</button>`
          : "-"}</td>
      </tr>
    `).join("");
  }

  async function onCardBlockAction(event) {
    const button = event.target.closest("button[data-unblock]");
    if (!button) return;
    const caseId = button.dataset.unblock;
    button.disabled = true;
    button.textContent = "Unblocking…";
    try {
      await fetchJson(unblockEndpoint(caseId), {method: "POST"});
      loadCardBlocks(false);
    } catch (error) {
      button.disabled = false;
      button.textContent = "Unblock";
      window.alert(`Unblock failed: ${error.message}`);
    }
  }

  // ---------------------------------------------------------------------- outbox health ----
  // Replaces the hardcoded "Healthy" badge with a real check -- confirmed live before this
  // existed that a fresh demo-seed run leaves every outbox event at PENDING with nothing
  // draining the queue, and the old badge never reflected that.

  function initOutboxHealth() {
    loadOutboxHealth();
    window.setInterval(loadOutboxHealth, 30000);
  }

  async function loadOutboxHealth() {
    try {
      const health = await fetchJson(outboxHealthEndpoint);
      const body = health.body;
      const badgeEl = document.querySelector("#outboxHealthBadge");
      badgeEl.innerHTML = body.healthy ? "<i></i>Healthy" : "<i></i>Degraded";
      badgeEl.classList.toggle("is-degraded", !body.healthy);
      const ageText = body.oldestPendingAgeSeconds > 0
        ? `oldest pending ${formatDuration(body.oldestPendingAgeSeconds)} ago`
        : "queue empty";
      setText("outboxHealthDetail", `${body.pending} pending, ${body.failed} failed — ${ageText}`);
    } catch {
      setText("outboxHealthDetail", "Health check unavailable");
    }
  }

  // ---------------------------------------------------------------------- leaderboard ----

  function initLeaderboard() {
    if (!document.getElementById("leaderboard")) return;
    loadLeaderboard();
    window.setInterval(loadLeaderboard, 30000);
  }

  async function loadLeaderboard() {
    try {
      const response = await fetchJson(leaderboardEndpoint);
      const rows = response.body;
      setText("leaderboardCount", `${rows.length} tenant${rows.length === 1 ? "" : "s"}`);
      toggleEmpty("leaderboardEmpty", rows.length === 0);
      document.querySelector("#leaderboardBody").innerHTML = rows.map((row) => `
        <tr data-record="${escapeHtml(JSON.stringify(row))}" data-record-title="Tenant ${escapeHtml(row.tenantId)}" tabindex="0">
          <td data-label="Tenant"><code>${escapeHtml(row.tenantId)}</code></td>
          <td data-label="Total calls">${row.totalCalls}</td>
          <td data-label="Escalations">${row.escalations}</td>
          <td data-label="Escalation rate">${badge(`${row.escalationRatePercent}%`, row.escalationRatePercent > 30 ? "escalated" : "")}</td>
          <td data-label="Blocked-card cases">${row.blockedCardCases}</td>
        </tr>
      `).join("");
    } catch (error) {
      setText("leaderboardCount", `Failed to load: ${error.message}`);
    }
  }

  // ---------------------------------------------------------------------- admin actions ----

  function initAdminActions() {
    if (!document.getElementById("admin-actions")) return;
    loadAdminActions();
    window.setInterval(loadAdminActions, 30000);
  }

  async function loadAdminActions() {
    try {
      const page = await fetchJson(`${adminActionsEndpoint}?size=25`);
      const rows = page.body.content;
      setText("adminActionsCount", `${page.body.totalElements} records`);
      toggleEmpty("adminActionsEmpty", rows.length === 0);
      document.querySelector("#adminActionsBody").innerHTML = rows.map((row) => `
        <tr data-record="${escapeHtml(JSON.stringify(row))}" data-record-title="Admin action ${escapeHtml(row.action)}" tabindex="0">
          <td data-label="Actor"><code>${escapeHtml(row.actor)}</code></td>
          <td data-label="Action">${badge(row.action)}</td>
          <td data-label="Target">${escapeHtml(row.targetType)} <code>${escapeHtml(row.targetId)}</code></td>
          <td data-label="Details">${escapeHtml(row.details || "-")}</td>
          <td data-label="Occurred">${formatTime(row.occurredAt)}</td>
        </tr>
      `).join("");
    } catch (error) {
      setText("adminActionsCount", `Failed to load: ${error.message}`);
    }
  }

  // ---------------------------------------------------------------------- shared helpers ----

  function debounce(fn, delayMs) {
    let handle;
    return (...args) => {
      window.clearTimeout(handle);
      handle = window.setTimeout(() => fn(...args), delayMs);
    };
  }

  async function fetchJson(url, options = {}) {
    const response = await fetch(url, {
      ...options,
      headers: {"Accept": "application/json", "Content-Type": "application/json", ...(options.headers || {})}
    });
    const text = await response.text();
    const body = text ? JSON.parse(text) : null;
    if (!response.ok) {
      const message = (body && (body.detail || body.message)) || `HTTP ${response.status}`;
      throw new Error(message);
    }
    return {status: response.status, body};
  }

  function badge(value, styleValue) {
    const css = String(styleValue || value || "").toLowerCase().replace(/[^a-z0-9_-]/g, "_");
    return `<span class="badge ${css}">${escapeHtml(value || "-")}</span>`;
  }

  function setText(id, value) {
    const el = document.getElementById(id);
    if (el) el.textContent = value;
  }

  function toggleEmpty(id, visible) {
    const el = document.getElementById(id);
    if (el) el.style.display = visible ? "flex" : "none";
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
    if (minutes < 60) {
      return `${minutes}m ${safe % 60}s`;
    }
    return `${Math.floor(minutes / 60)}h ${minutes % 60}m`;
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
