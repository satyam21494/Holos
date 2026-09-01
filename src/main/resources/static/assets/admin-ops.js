(function () {
  "use strict";

  // Staff-only admin surfaces with no frontend until now: ComplianceController
  // (/api/v1/admin/compliance/*) and SystemIncidentAdminController
  // (/api/v1/admin/status/incidents/*, including D7's CERT-In workflow) were curl/Postman/test-only.
  // This file wires both into the existing staff dashboard shell (dashboard.html), reusing its own
  // markup conventions (ops-panel, ops-table, badge, metric-cell) rather than a separate page.

  const complianceReportEndpoint = "/api/v1/admin/compliance/report";
  const complianceExportEndpoint = (sessionId) => `/api/v1/admin/compliance/export-requests?sessionId=${encodeURIComponent(sessionId)}`;
  const complianceDeletionEndpoint = (sessionId) => `/api/v1/admin/compliance/deletion-requests?sessionId=${encodeURIComponent(sessionId)}`;
  const complianceLegalHoldEndpoint = (sessionId) => `/api/v1/admin/compliance/legal-hold?sessionId=${encodeURIComponent(sessionId)}`;
  const complianceReleaseHoldEndpoint = (sessionId, releasedBy) =>
    `/api/v1/admin/compliance/legal-hold?sessionId=${encodeURIComponent(sessionId)}&releasedBy=${encodeURIComponent(releasedBy || "operator")}`;

  const incidentsEndpoint = "/api/v1/admin/status/incidents";
  const incidentUpdatesEndpoint = (id) => `/api/v1/admin/status/incidents/${encodeURIComponent(id)}/updates`;
  const certInOverdueEndpoint = "/api/v1/admin/status/incidents/cert-in/overdue";
  const certInDraftEndpoint = (id) => `/api/v1/admin/status/incidents/${encodeURIComponent(id)}/cert-in/draft`;
  const certInMarkReportedEndpoint = (id) => `/api/v1/admin/status/incidents/${encodeURIComponent(id)}/cert-in/mark-reported`;

  const formatter = new Intl.DateTimeFormat(undefined, {
    hour: "2-digit", minute: "2-digit", day: "2-digit", month: "short", year: "numeric"
  });

  document.addEventListener("DOMContentLoaded", () => {
    if (!document.getElementById("compliance") || !document.getElementById("incidents")) {
      return;
    }
    initCompliance();
    initIncidents();
  });

  // ---------------------------------------------------------------- compliance ----

  function initCompliance() {
    document.querySelector("#complianceRefresh").addEventListener("click", loadComplianceReport);
    document.querySelector("#cxExportButton").addEventListener("click", () => runComplianceAction("export"));
    document.querySelector("#cxDeletionButton").addEventListener("click", () => runComplianceAction("deletion"));
    document.querySelector("#cxHoldButton").addEventListener("click", () => runComplianceAction("hold"));
    document.querySelector("#cxReleaseButton").addEventListener("click", () => runComplianceAction("release"));
    document.querySelector("#cxResultClose").addEventListener("click", () => toggleHidden("#cxResult", true));
    loadComplianceReport();
  }

  async function loadComplianceReport() {
    try {
      const response = await fetchJson(complianceReportEndpoint);
      const report = response.body;
      setText("cxTotalSessions", report.totalCallSessions);
      setText("cxRecordingConsent", report.sessionsWithRecordingConsent);
      setText("cxEscalated", report.escalatedSessions);
      setText("cxLegalHold", report.legalHoldSessions);
      setText("cxExpiredRetention", report.expiredRetentionSessions);
      setText("cxAuditEvents", report.totalAuditEvents);
      setText("cxImmutableAuditEvents", report.immutableAuditEvents);
      setText("complianceUpdatedAt", `Synced ${formatTime(report.generatedAt)}`);
      const note = document.querySelector("#cxRecordingCaptureNote");
      note.textContent = report.callRecordingCaptureImplemented
        ? `Call recording capture is live — ${report.recordingMetadataEntries} recordings on file (${report.recordingsWithConsent} with consent, ${report.encryptedRecordings} encrypted).`
        : "Call recording capture is not implemented yet (D4) — 0 recordings reflects that nothing tells a provider to record a call, not a clean baseline.";
    } catch (error) {
      setText("complianceUpdatedAt", `Failed to load: ${error.message}`);
    }
  }

  async function runComplianceAction(action) {
    const sessionId = document.querySelector("#cxSessionId").value.trim();
    if (!sessionId) {
      showComplianceResult("Session ID required", "Enter a session ID before running a compliance action.", true);
      return;
    }
    try {
      let response;
      let title;
      switch (action) {
        case "export":
          response = await fetchJson(complianceExportEndpoint(sessionId), {method: "POST"});
          title = `Export fulfilled for ${sessionId}`;
          break;
        case "deletion":
          response = await fetchJson(complianceDeletionEndpoint(sessionId), {method: "POST"});
          title = `Deletion request recorded for ${sessionId}`;
          break;
        case "hold": {
          const reason = document.querySelector("#cxHoldReason").value.trim();
          if (!reason) {
            showComplianceResult("Reason required", "A legal hold needs a real, on-record reason.", true);
            return;
          }
          response = await fetchJson(complianceLegalHoldEndpoint(sessionId), {
            method: "PUT",
            body: JSON.stringify({reason, placedBy: "operator"})
          });
          title = `Legal hold placed on ${sessionId}`;
          break;
        }
        case "release": {
          const releasedBy = document.querySelector("#cxReleasedBy").value.trim() || "operator";
          response = await fetchJson(complianceReleaseHoldEndpoint(sessionId, releasedBy), {method: "DELETE"});
          title = `Legal hold released on ${sessionId}`;
          break;
        }
        default:
          return;
      }
      showComplianceResult(title, JSON.stringify(response.body, null, 2), false);
      loadComplianceReport();
    } catch (error) {
      showComplianceResult(`${action} failed`, error.message, true);
    }
  }

  function showComplianceResult(title, body, isError) {
    setText("cxResultTitle", title);
    document.querySelector("#cxResultBody").textContent = body;
    document.querySelector("#cxResult").classList.toggle("is-error", isError);
    toggleHidden("#cxResult", false);
  }

  // ---------------------------------------------------------------- incidents ----

  let currentIncidents = [];

  function initIncidents() {
    document.querySelector("#incCertInReportable").addEventListener("change", (event) => {
      toggleHidden("#incCertInCategoryField", !event.target.checked);
    });
    document.querySelector("#createIncidentButton").addEventListener("click", createIncident);
    document.querySelector("#incidentActionClose").addEventListener("click", closeIncidentAction);
    document.querySelector("#incidentsBody").addEventListener("click", onIncidentRowAction);
    loadIncidents();
    loadCertInOverdue();
    // Ticks the CERT-In countdown visible without a network round trip -- the deadline itself
    // never changes between incident loads, only how much of it is left to render.
    window.setInterval(() => renderIncidents(currentIncidents), 30000);
  }

  async function loadIncidents() {
    try {
      const response = await fetchJson(incidentsEndpoint);
      currentIncidents = response.body;
      renderIncidents(currentIncidents);
    } catch (error) {
      setText("incidentCount", `Failed to load: ${error.message}`);
    }
  }

  async function loadCertInOverdue() {
    try {
      const response = await fetchJson(certInOverdueEndpoint);
      const overdue = response.body;
      const banner = document.querySelector("#certInOverdueBanner");
      if (overdue.length === 0) {
        toggleHidden("#certInOverdueBanner", true);
        return;
      }
      setText("certInOverdueText",
        `${overdue.length} incident${overdue.length === 1 ? "" : "s"} past the 6-hour CERT-In reporting deadline with no report filed: ${overdue.map((i) => i.title).join(", ")}`);
      toggleHidden("#certInOverdueBanner", false);
      void banner;
    } catch {
      // Non-fatal -- the main incident table still loads and shows each incident's own deadline.
    }
  }

  function renderIncidents(incidents) {
    setText("incidentCount", `${incidents.length} record${incidents.length === 1 ? "" : "s"}`);
    toggleEmpty("incidentsEmpty", incidents.length === 0);
    document.querySelector("#incidentsBody").innerHTML = incidents.map((incident) => `
      <tr data-id="${incident.id}" data-record="${escapeHtml(JSON.stringify(incident))}" data-record-title="Incident ${escapeHtml(incident.title)}" tabindex="0">
        <td data-label="Incident"><strong>${escapeHtml(incident.title)}</strong><br><code>#${incident.id}</code></td>
        <td data-label="Severity">${badge(incident.severity, severityStyle(incident.severity))}</td>
        <td data-label="Status">${badge(incident.status, statusStyle(incident.status))}</td>
        <td data-label="Created">${formatTime(incident.createdAt)}</td>
        <td data-label="CERT-In">${certInBadge(incident)}</td>
        <td data-label="Actions">
          <div class="incident-row-actions">
            <button class="product-button" type="button" data-action="update" data-id="${incident.id}">Post update</button>
            ${incident.certInReportable ? `<button class="product-button" type="button" data-action="draft" data-id="${incident.id}">Draft report</button>` : ""}
            ${incident.certInReportable && !incident.certInReportedAt ? `<button class="product-button product-button--signal" type="button" data-action="mark-reported" data-id="${incident.id}">Mark reported</button>` : ""}
          </div>
        </td>
      </tr>
    `).join("");
  }

  function certInBadge(incident) {
    if (!incident.certInReportable) {
      return "-";
    }
    if (incident.certInReportedAt) {
      return badge("Reported", "completed");
    }
    if (!incident.certInDeadline) {
      return badge(incident.certInCategory || "Reportable", "pending");
    }
    const remainingMs = new Date(incident.certInDeadline).getTime() - Date.now();
    if (remainingMs <= 0) {
      return badge("Overdue", "escalated");
    }
    return badge(`${formatCountdown(remainingMs)} left`, remainingMs < 60 * 60000 ? "escalated" : "pending");
  }

  /** A real live countdown, not a static "reportable" label -- the whole point of a 6-hour SLA
   * is knowing how much of it is left, not just that a deadline exists. */
  function formatCountdown(remainingMs) {
    const totalMinutes = Math.floor(remainingMs / 60000);
    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;
    if (hours > 0) {
      return `${hours}h ${minutes}m`;
    }
    return `${minutes}m`;
  }

  function severityStyle(severity) {
    if (severity === "CRITICAL") return "escalated";
    if (severity === "MAJOR") return "pending";
    return "";
  }

  function statusStyle(status) {
    if (status === "RESOLVED") return "completed";
    if (status === "INVESTIGATING") return "pending";
    return "";
  }

  async function createIncident() {
    const title = document.querySelector("#incTitle").value.trim();
    const message = document.querySelector("#incMessage").value.trim();
    const severity = document.querySelector("#incSeverity").value;
    const certInReportable = document.querySelector("#incCertInReportable").checked;
    const certInCategory = certInReportable ? document.querySelector("#incCertInCategory").value : null;
    if (!title || !message) {
      showIncidentAction("Missing fields", "<p>Title and first update message are both required.</p>", true);
      return;
    }
    try {
      await fetchJson(incidentsEndpoint, {
        method: "POST",
        body: JSON.stringify({title, severity, message, certInReportable, certInCategory})
      });
      document.querySelector("#incTitle").value = "";
      document.querySelector("#incMessage").value = "";
      document.querySelector("#incCertInReportable").checked = false;
      toggleHidden("#incCertInCategoryField", true);
      loadIncidents();
      loadCertInOverdue();
    } catch (error) {
      showIncidentAction("Create incident failed", `<p>${escapeHtml(error.message)}</p>`, true);
    }
  }

  function onIncidentRowAction(event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = button.dataset.id;
    const incident = currentIncidents.find((i) => String(i.id) === String(id));
    if (button.dataset.action === "update") {
      openPostUpdateForm(id, incident);
    } else if (button.dataset.action === "draft") {
      openCertInDraft(id, incident);
    } else if (button.dataset.action === "mark-reported") {
      openMarkReportedForm(id, incident);
    }
  }

  function openPostUpdateForm(id, incident) {
    setText("incidentActionTitle", `Post update — ${incident ? incident.title : `#${id}`}`);
    document.querySelector("#incidentActionBody").innerHTML = `
      <form class="field-grid" id="incidentUpdateForm" novalidate>
        <div class="field">
          <label for="incUpdateStatus">New status</label>
          <select id="incUpdateStatus">
            <option value="INVESTIGATING">Investigating</option>
            <option value="IDENTIFIED">Identified</option>
            <option value="MONITORING">Monitoring</option>
            <option value="RESOLVED">Resolved</option>
          </select>
        </div>
        <div class="field"><label for="incUpdateMessage">Message</label><input id="incUpdateMessage" maxlength="2000" required></div>
      </form>
      <div class="ops-actions"><button class="product-button product-button--signal" type="button" id="incidentUpdateSubmit">Post update</button></div>
    `;
    document.querySelector("#incidentUpdateSubmit").addEventListener("click", async () => {
      const status = document.querySelector("#incUpdateStatus").value;
      const message = document.querySelector("#incUpdateMessage").value.trim();
      if (!message) return;
      try {
        await fetchJson(incidentUpdatesEndpoint(id), {method: "POST", body: JSON.stringify({status, message})});
        closeIncidentAction();
        loadIncidents();
        loadCertInOverdue();
      } catch (error) {
        document.querySelector("#incidentActionBody").insertAdjacentHTML("beforeend",
          `<p style="color:var(--product-coral)">${escapeHtml(error.message)}</p>`);
      }
    });
    toggleHidden("#incidentActionPanel", false);
  }

  async function openCertInDraft(id, incident) {
    setText("incidentActionTitle", `CERT-In draft report — ${incident ? incident.title : `#${id}`}`);
    document.querySelector("#incidentActionBody").innerHTML = "<p>Loading draft…</p>";
    toggleHidden("#incidentActionPanel", false);
    try {
      const response = await fetch(certInDraftEndpoint(id), {headers: {"Accept": "text/plain"}});
      const text = await response.text();
      if (!response.ok) {
        throw new Error(text || `HTTP ${response.status}`);
      }
      document.querySelector("#incidentActionBody").innerHTML = `<pre>${escapeHtml(text)}</pre>`;
    } catch (error) {
      document.querySelector("#incidentActionBody").innerHTML = `<p style="color:var(--product-coral)">${escapeHtml(error.message)}</p>`;
    }
  }

  function openMarkReportedForm(id, incident) {
    setText("incidentActionTitle", `Mark CERT-In reported — ${incident ? incident.title : `#${id}`}`);
    document.querySelector("#incidentActionBody").innerHTML = `
      <p>Record this only once a human has actually filed the report with CERT-In (email <code>incident@cert-in.org.in</code>, phone <code>1800-11-4949</code>, fax <code>1800-11-6969</code>) — there is no submission API to call automatically.</p>
      <form class="field-grid" id="markReportedForm" novalidate>
        <div class="field"><label for="incReportReference">CERT-In reference (optional)</label><input id="incReportReference" maxlength="300"></div>
      </form>
      <div class="ops-actions"><button class="product-button product-button--signal" type="button" id="markReportedSubmit">Mark reported</button></div>
    `;
    document.querySelector("#markReportedSubmit").addEventListener("click", async () => {
      const reference = document.querySelector("#incReportReference").value.trim() || null;
      try {
        await fetchJson(certInMarkReportedEndpoint(id), {method: "POST", body: JSON.stringify({reference})});
        closeIncidentAction();
        loadIncidents();
        loadCertInOverdue();
      } catch (error) {
        document.querySelector("#incidentActionBody").insertAdjacentHTML("beforeend",
          `<p style="color:var(--product-coral)">${escapeHtml(error.message)}</p>`);
      }
    });
  }

  function closeIncidentAction() {
    toggleHidden("#incidentActionPanel", true);
    document.querySelector("#incidentActionBody").innerHTML = "";
  }

  function showIncidentAction(title, bodyHtml, isError) {
    setText("incidentActionTitle", title);
    document.querySelector("#incidentActionBody").innerHTML = bodyHtml;
    document.querySelector("#incidentActionPanel").classList.toggle("is-error", isError);
    toggleHidden("#incidentActionPanel", false);
  }

  // ---------------------------------------------------------------- shared helpers ----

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

  function toggleHidden(selector, hidden) {
    const el = document.querySelector(selector);
    if (el) el.hidden = hidden;
  }

  function toggleEmpty(id, visible) {
    const el = document.getElementById(id);
    if (el) el.style.display = visible ? "flex" : "none";
  }

  function formatTime(value) {
    return value ? formatter.format(new Date(value)) : "-";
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
