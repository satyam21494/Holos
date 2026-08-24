/*
 * The Operate shell uses only current tenant endpoints. Contacts are session-derived until a CRM
 * integration is configured; simulations link to the versioned graph builder instead of showing
 * synthetic results as if they were production evidence.
 */
(function () {
  "use strict";

  var input = document.querySelector("#tenant-id");
  var surface = document.querySelector("#operate-surface");
  if (!input || !surface) return;

  var state = {
    tenantId: "", active: "analytics", preview: "populated", loading: false, error: "",
    calls: [], qa: null, flagged: [], campaigns: [], invoices: [], billing: null, profile: null,
    requests: [], transcript: null, acknowledged: {}
  };
  var industryPaths = {
    CONSUMER_SERVICES: "consumer-services", FINANCIAL_SERVICES: "financial-services",
    HEALTHCARE: "healthcare", HOTELS: "hotels", INSURANCE: "insurance",
    RESTAURANTS: "restaurants", RETAIL: "retail", TELECOM: "telecom", UTILITIES: "utilities"
  };
  var copy = {
    analytics: ["Surface 16 / Analytics", "Where the volume went, and what it cost.", "One operational view for every current call, quality result, campaign, and workflow request."],
    alerting: ["Surface 17 / Alerting", "What is firing, and what you need to catch.", "Signals are derived from escalations, scored calls, and billing state already held by this workspace."],
    simulation: ["Surface 18 / Simulation testing", "Did this version get worse at anything?", "Review failed production conversations here; use the builder to run controlled agent simulations before publishing."],
    qa: ["Surface 19-20 / QA & post-call", "Author the rubric. Leave a trail.", "Quality results expose failed criteria and the exact stored call for review without leaving Operations."],
    contacts: ["Surface 21 / Contacts", "A person, not a phone number.", "This contact view is safely derived from caller sessions until a CRM becomes the identity system of record."],
    chat: ["Surface 22 / Chat channel", "Every session in one operational record.", "Voice and chat share one governed transcript, redaction boundary, and handoff context."],
    folders: ["Surface 23-24 / Folders & templates", "Structure for the agents you are operating.", "Current intents, campaigns, and workflow requests form the runtime inventory; versioned graphs live in Agent Builder."]
  };

  function api(path) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + path, { headers: { Accept: "application/json" } })
      .then(function (response) {
        return response.json().catch(function () { return null; }).then(function (body) {
          if (!response.ok) throw new Error((body && (body.detail || body.message)) || ("Request failed (" + response.status + ")"));
          return body;
        });
      });
  }
  function esc(value) { return String(value == null ? "" : value).replace(/[&<>"']/g, function (character) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[character]; }); }
  function human(value) { return String(value || "Unclassified").replace(/_/g, " ").replace(/\b\w/g, function (character) { return character.toUpperCase(); }); }
  function count(value) { return Number(value || 0).toLocaleString(); }
  function duration(value) { var seconds = Number(value || 0); return Math.floor(seconds / 60) + "m " + String(seconds % 60).padStart(2, "0") + "s"; }
  function moment(value) { return value ? new Date(value).toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" }) : "No timestamp"; }
  function money(value, currency) { return new Intl.NumberFormat(undefined, { style: "currency", currency: currency || "INR", maximumFractionDigits: 0 }).format(Number(value || 0) / 100); }
  function chip(label, tone) { return '<span class="operate-chip operate-chip--' + tone + '">' + esc(label) + "</span>"; }
  function panel(title, body, meta) { return '<section class="operate-panel"><header class="operate-panel-head"><h2>' + esc(title) + "</h2>" + (meta ? '<span class="operate-panel-meta">' + meta + "</span>" : "") + "</header>" + body + "</section>"; }
  function metric(label, value, detail, tone) { return '<div class="operate-metric"><strong' + (tone ? ' class="is-' + tone + '"' : "") + ">" + esc(value) + "</strong><span>" + esc(label) + "</span><small>" + esc(detail || "") + "</small></div>"; }
  function empty(title, detail, action) { return '<section class="operate-empty"><i data-lucide="circle-dashed"></i><h2>' + esc(title) + "</h2><p>" + esc(detail) + "</p>" + (action || "") + "</section>"; }
  function skeleton() { return '<div class="operate-skeletons" aria-label="Loading"><span></span><span></span><span></span><span></span><span></span><span></span></div>'; }
  function stats() {
    var escalated = state.calls.filter(function (call) { return call.escalationRequired || call.status === "ESCALATED"; }).length;
    var seconds = state.calls.reduce(function (total, call) { return total + Number(call.durationSeconds || 0); }, 0);
    return { total: state.calls.length, escalated: escalated, contained: state.calls.length - escalated, duration: state.calls.length ? Math.round(seconds / state.calls.length) : 0 };
  }
  function contacts() {
    var known = {};
    return state.calls.filter(function (call) { var key = call.callerPhoneNumber || call.sessionId; if (!key || known[key]) return false; known[key] = true; return true; });
  }
  function callsTable(calls, title) {
    var rows = calls.length ? calls.map(function (call) {
      var outcome = call.escalationRequired ? chip("Handoff", "amber") : chip("Contained", "good");
      return '<tr><td><strong>' + esc(call.callerPhoneNumber || "Unknown caller") + '</strong><small>' + esc(call.sessionId || "") + '</small></td><td>' + esc(human(call.currentIntent)) + "</td><td>" + chip(call.status || "Unknown", call.status === "ESCALATED" ? "danger" : "good") + '</td><td class="operate-table-number">' + esc(duration(call.durationSeconds)) + "</td><td>" + outcome + '</td><td><button type="button" class="operate-table-action" data-open-transcript="' + esc(call.sessionId) + '">Review</button></td></tr>';
    }).join("") : '<tr><td colspan="6">No calls have reached this workspace yet.</td></tr>';
    return panel(title, '<div class="operate-table-wrap"><table class="operate-table"><thead><tr><th>Caller</th><th>Intent</th><th>Status</th><th>Duration</th><th>Outcome</th><th><span class="sr-only">Review</span></th></tr></thead><tbody>' + rows + "</tbody></table></div>");
  }
  function prioritySignals() {
    var unpaid = state.invoices.filter(function (invoice) { return invoice.status !== "PAID"; }).length;
    var items = [
      ["QA results below threshold", state.flagged.length, "Open QA to inspect criteria and a transcript.", "coral"],
      ["Human handoffs", stats().escalated, "Sessions marked for a person to review.", "amber"],
      ["Unpaid invoices", unpaid, "Billing status returned by the workspace account.", "cyan"]
    ];
    return '<ul class="operate-priority-list">' + items.map(function (item) { return '<li><span class="operate-signal-dot is-' + item[3] + '"></span><div><strong>' + item[0] + '</strong><small>' + item[2] + '</small></div><b>' + count(item[1]) + "</b></li>"; }).join("") + "</ul>";
  }
  function renderAnalytics() {
    var current = stats();
    var spend = state.invoices.reduce(function (total, invoice) { return total + Number(invoice.amountPaise || 0); }, 0);
    var qaScore = state.qa && state.qa.averageScore != null ? Math.round(state.qa.averageScore) + "%" : "Not scored";
    var points = state.calls.slice(0, 12).map(function (call, index) { return Math.min(93, Math.max(18, 24 + Number(call.durationSeconds || 0) / 4 + index * 3)); });
    var line = points.length > 1 ? points.map(function (point, index) { return (index * 100 / (points.length - 1)).toFixed(1) + "," + (100 - point).toFixed(1); }).join(" ") : "0,72 100,36";
    return '<div class="operate-metrics">' +
      metric("Calls handled", count(current.total), "Current loaded window", "cyan") +
      metric("Contained", current.total ? Math.round(current.contained * 100 / current.total) + "%" : "—", count(current.contained) + " without handoff", "good") +
      metric("Average handle time", duration(current.duration), "Across current calls") +
      metric("Recorded spend", money(spend), "Invoices in this workspace", "amber") +
      metric("Mean QA score", qaScore, count(state.flagged.length) + " below threshold", state.flagged.length ? "amber" : "good") +
      metric("Escalations", count(current.escalated), "Require human context", current.escalated ? "danger" : "good") +
      '</div><div class="operate-grid operate-grid--analytics">' +
      panel("Call volume and escalation", '<div class="operate-chart" role="img" aria-label="Line chart showing the distribution of call handling time in the current window"><div class="operate-chart-legend"><span><i class="is-cyan"></i> Call duration</span><span><i class="is-coral"></i> Escalations ' + count(current.escalated) + "</span></div><svg viewBox=\"0 0 100 100\" preserveAspectRatio=\"none\" aria-hidden=\"true\"><path d=\"M0,92 L" + line + " L100,100 L0,100 Z\"></path><polyline points=\"" + line + '\"></polyline></svg><div class="operate-chart-axis"><span>First call</span><span>Latest call</span></div></div>') +
      panel("Priority signals", prioritySignals()) + "</div>" + callsTable(state.calls.slice(0, 8), "Breakdown by session");
  }
  function alertItems() {
    var items = [];
    state.flagged.forEach(function (result) { items.push({ id: "qa-" + result.sessionId, type: "Critical", title: "QA below threshold", detail: "A scored call did not meet the current portfolio threshold.", sessionId: result.sessionId, tone: "danger" }); });
    state.calls.filter(function (call) { return call.escalationRequired || call.status === "ESCALATED"; }).forEach(function (call) { items.push({ id: "call-" + call.sessionId, type: "Attention", title: "Human handoff required", detail: call.escalationReason || "This session was routed to a person for judgment.", sessionId: call.sessionId, tone: "amber" }); });
    state.invoices.filter(function (invoice) { return invoice.status !== "PAID"; }).forEach(function (invoice) { items.push({ id: "invoice-" + invoice.id, type: "Billing", title: "Invoice requires review", detail: "An invoice is not marked paid in the billing account.", tone: "cyan" }); });
    return items;
  }
  function renderAlerting() {
    var all = alertItems();
    var active = all.filter(function (item) { return !state.acknowledged[item.id]; });
    var body = active.length ? active.map(function (item) {
      return '<article class="operate-alert operate-alert--' + item.tone + '"><div><span>' + esc(item.type) + '</span><h2>' + esc(item.title) + '</h2><p>' + esc(item.detail) + '</p></div><div class="operate-alert-actions">' + (item.sessionId ? '<button type="button" data-open-transcript="' + esc(item.sessionId) + '">Open call</button>' : "") + '<button type="button" data-acknowledge="' + esc(item.id) + '">Acknowledge</button></div></article>';
    }).join("") : empty("Nothing requires attention.", "Current calls, quality results, and billing state contain no unresolved signals.");
    var acknowledged = all.filter(function (item) { return state.acknowledged[item.id]; });
    return '<div class="operate-alert-layout">' + panel("Rules", '<div class="operate-rule-list"><div><i class="is-coral"></i><strong>QA below threshold</strong><span>' + count(state.flagged.length) + ' active</span></div><div><i class="is-amber"></i><strong>Handoff required</strong><span>Escalation on any session</span></div><div><i class="is-cyan"></i><strong>Billing status</strong><span>Invoice not marked paid</span></div></div>') + '<section class="operate-alert-feed"><header class="operate-feed-head"><div><i class="product-status-dot"></i> Live feed</div><span>' + count(active.length) + " active</span></header>" + body + (acknowledged.length ? '<section class="operate-acknowledged"><h2>Acknowledged</h2>' + acknowledged.map(function (item) { return '<div><span>' + esc(item.title) + '</span><small>Marked reviewed in this browser</small></div>'; }).join("") + "</section>" : "") + "</section></div>";
  }
  function renderSimulation() {
    var flagged = state.flagged.slice(0, 24);
    var cells = flagged.length ? flagged.map(function (result) { return '<button type="button" class="operate-run-cell is-failed" data-open-transcript="' + esc(result.sessionId) + '" aria-label="Review failed conversation ' + esc(result.sessionId) + '"></button>'; }).join("") : '<span class="operate-run-empty">No failed QA sessions are available for replay.</span>';
    return '<div class="operate-simulation-controls"><div><span>Review source</span><strong>Live QA and call history</strong></div><div><span>Candidate changes</span><strong>Versioned agent drafts</strong></div><a class="product-button product-button--signal" href="/graph-editor.html"><i data-lucide="flask-conical"></i> Open builder tests</a></div>' +
      panel("Regression review", '<div class="operate-run-head"><span>Failed quality sessions are available for replay.</span><b>' + count(flagged.length) + " flagged</b></div><div class=\"operate-run-grid\">" + cells + "</div><p class=\"operate-run-note\">Select a failed session to inspect its stored transcript. New synthetic conversation batches run from Agent Builder so graph and version state remain together.</p>") +
      panel("Current test signal", '<div class="operate-test-summary"><div><span>Portfolio QA</span><strong>' + esc(state.qa && state.qa.averageScore != null ? Math.round(state.qa.averageScore) + "%" : "Not scored") + '</strong></div><div><span>Threshold</span><strong>70%</strong></div><div><span>Reviewed calls</span><strong>' + count(state.qa && state.qa.scoredResults) + "</strong></div></div>" + (flagged[0] ? '<button class="product-button product-button--quiet" type="button" data-open-transcript="' + esc(flagged[0].sessionId) + '">Open weakest session</button>' : ""));
  }
  function renderQa() {
    var criteria = ["Identity before account data", "Resolved stated intent", "Policy scoped action", "Transcript redaction", "Handoff context"];
    var rows = state.flagged.length ? state.flagged.map(function (result) { var criterion = result.criterionResults ? Object.keys(result.criterionResults)[0] : "No criterion supplied"; return '<tr><td><strong>' + esc(result.sessionId) + '</strong><small>' + esc(moment(result.evaluatedAt)) + '</small></td><td>' + chip(result.overallScore == null ? "Unscored" : Math.round(result.overallScore) + "%", "danger") + '</td><td>' + esc(human(criterion)) + '</td><td><button class="operate-table-action" type="button" data-open-transcript="' + esc(result.sessionId) + '">Review call</button></td></tr>'; }).join("") : '<tr><td colspan="4">No call has scored below the active threshold.</td></tr>';
    return '<div class="operate-qa-summary"><div><span>Portfolio score</span><strong>' + esc(state.qa && state.qa.averageScore != null ? Math.round(state.qa.averageScore) + "%" : "—") + '</strong></div><div><span>Scored calls</span><strong>' + count(state.qa && state.qa.scoredResults) + '</strong></div><div><span>Below threshold</span><strong class="is-coral">' + count(state.flagged.length) + "</strong></div></div>" +
      '<div class="operate-qa-layout">' + panel("Rubric coverage", '<ol class="operate-criteria">' + criteria.map(function (criterion, index) { return '<li><span>' + String(index + 1).padStart(2, "0") + '</span><div><strong>' + esc(criterion) + '</strong><small>Evaluated where applicable to a governed call.</small></div><b>' + (index === 3 && state.flagged.length ? "Review" : "Tracked") + "</b></li>"; }).join("") + "</ol>") + panel("Calls needing review", '<div class="operate-table-wrap"><table class="operate-table"><thead><tr><th>Call</th><th>Score</th><th>Weakest criterion</th><th></th></tr></thead><tbody>' + rows + "</tbody></table></div>") + "</div>";
  }
  function renderContacts() {
    var list = contacts();
    var rows = list.length ? list.map(function (call) { var repeats = state.calls.filter(function (item) { return item.callerPhoneNumber === call.callerPhoneNumber; }).length; return '<tr><td><strong>' + esc(call.callerPhoneNumber || "Unknown caller") + '</strong><small>Session-derived caller</small></td><td>' + chip(call.escalationRequired ? "Handoff" : "Operational", call.escalationRequired ? "amber" : "good") + '</td><td class="operate-table-number">' + count(repeats) + '</td><td>' + esc(moment(call.startedAt)) + '</td><td>' + esc(human(call.currentIntent)) + '</td><td><button class="operate-table-action" type="button" data-open-transcript="' + esc(call.sessionId) + '">History</button></td></tr>'; }).join("") : '<tr><td colspan="6">Calls will create a session-derived contact row here.</td></tr>';
    return '<div class="operate-contact-layout"><aside class="operate-filter-panel"><h2>Contact scope</h2><div><i class="is-good"></i><span>Session-derived callers</span><b>' + count(list.length) + '</b></div><div><i class="is-amber"></i><span>Handoff context</span><b>' + count(stats().escalated) + '</b></div><p>Holos only exposes the caller data returned by your call session APIs. Add a CRM connection when identity, consent, and lifecycle records are ready.</p><a href="/integrations" class="product-button product-button--quiet">Connect CRM</a></aside>' + panel("Caller sessions", '<div class="operate-table-wrap"><table class="operate-table"><thead><tr><th>Contact</th><th>Current state</th><th>Sessions</th><th>Last contact</th><th>Intent</th><th></th></tr></thead><tbody>' + rows + "</tbody></table></div>") + "</div>";
  }
  function renderChat() {
    var current = state.transcript && state.transcript.sessionId ? state.calls.filter(function (call) { return call.sessionId === state.transcript.sessionId; })[0] : state.calls[0];
    var transcript = current && state.transcript && state.transcript.sessionId === current.sessionId ? state.transcript.entries : null;
    var body = transcript && transcript.length ? transcript.map(function (entry) { return '<article class="operate-turn is-' + esc(String(entry.speaker || "agent").toLowerCase()) + '"><span>' + esc(entry.speaker || "Agent") + '</span><p>' + esc(entry.redactedText || entry.text || "") + "</p></article>"; }).join("") : '<div class="operate-chat-placeholder"><i data-lucide="messages-square"></i><p>Select a session to retrieve its stored, redacted transcript.</p></div>';
    var sessions = state.calls.slice(0, 7).map(function (call) { return '<button type="button" class="operate-session-item' + (current && call.sessionId === current.sessionId ? " is-selected" : "") + '" data-open-transcript="' + esc(call.sessionId) + '"><strong>' + esc(call.callerPhoneNumber || "Unknown caller") + '</strong><span>' + esc(human(call.currentIntent)) + '</span><small>' + esc(moment(call.startedAt)) + "</small></button>"; }).join("") || '<p class="operate-muted-copy">No sessions are available.</p>';
    return '<div class="operate-chat-layout"><aside class="operate-session-list"><header><h2>Sessions</h2><span><i class="product-status-dot"></i> ' + count(state.calls.length) + '</span></header>' + sessions + '</aside><section class="operate-transcript-panel"><header><div><h2>' + esc(current ? (current.callerPhoneNumber || "Session") : "Transcript") + '</h2><span>' + esc(current ? human(current.currentIntent) : "Choose a session") + '</span></div>' + (current ? chip(current.status || "Unknown", current.status === "ESCALATED" ? "danger" : "good") : "") + '</header><div class="operate-transcript-body">' + body + '</div></section><aside class="operate-session-facts"><h2>Session</h2><dl><div><dt>Intent</dt><dd>' + esc(current ? human(current.currentIntent) : "—") + '</dd></div><div><dt>Status</dt><dd>' + esc(current ? current.status : "—") + '</dd></div><div><dt>Handoff</dt><dd>' + esc(current && current.escalationRequired ? "Required" : "Not required") + '</dd></div><div><dt>Duration</dt><dd>' + esc(current ? duration(current.durationSeconds) : "—") + '</dd></div></dl><p>Transcript redaction is applied by the service before content is displayed here.</p></aside></div>';
  }
  function renderFolders() {
    var groups = {}, intents;
    state.calls.forEach(function (call) { var key = human(call.currentIntent); groups[key] = (groups[key] || 0) + 1; });
    intents = Object.keys(groups).map(function (key) { return { name: key, count: groups[key] }; });
    var folders = [["Live intent inventory", intents], ["Campaign operations", state.campaigns.map(function (item) { return { name: item.name, count: item.status }; })], ["Workflow requests", state.requests.slice(0, 5).map(function (item) { return { name: human(item.workflowKey || "Request"), count: item.externalReference || "Open" }; })]];
    var tree = folders.map(function (folder, index) { var items = folder[1]; return '<section class="operate-folder' + (index === 0 ? " is-selected" : "") + '"><div><i data-lucide="folder"></i><strong>' + esc(folder[0]) + '</strong><b>' + count(items.length) + '</b></div><ul>' + (items.length ? items.map(function (item) { return '<li><i data-lucide="git-branch"></i><span>' + esc(item.name) + '</span><small>' + esc(item.count) + "</small></li>"; }).join("") : "<li><span>No active records</span></li>") + "</ul></section>"; }).join("");
    var cards = intents.slice(0, 6); if (!cards.length) cards = [{ name: "Agent workspace", count: "Create the first conversation-flow version in Agent Builder." }];
    return '<div class="operate-folders-layout"><aside class="operate-folder-tree"><header><h2>Runtime inventory</h2><span>' + count(intents.length + state.campaigns.length + state.requests.length) + '</span></header>' + tree + '<a class="product-button product-button--quiet" href="/graph-editor.html">Open agent builder</a></aside><section class="operate-template-area"><header><div><h2>Versioned agent work</h2><p>Agent folders, templates, and published graphs are created and promoted in Agent Builder.</p></div><a class="product-button product-button--signal" href="/graph-editor.html"><i data-lucide="workflow"></i> Manage agents</a></header><div class="operate-template-grid">' + cards.map(function (item) { return '<article class="operate-template-card"><h3>' + esc(item.name) + '</h3><p>' + esc(typeof item.count === "number" ? count(item.count) + " current session" + (item.count === 1 ? "" : "s") : item.count) + '</p><a href="/graph-editor.html">Open in builder <i data-lucide="arrow-up-right"></i></a></article>'; }).join("") + "</div></section></div>";
  }
  function view() { return { analytics: renderAnalytics, alerting: renderAlerting, simulation: renderSimulation, qa: renderQa, contacts: renderContacts, chat: renderChat, folders: renderFolders }[state.active]; }
  function render() {
    var text = copy[state.active];
    document.getElementById("operate-surface-id").textContent = text[0]; document.getElementById("operate-title").textContent = text[1]; document.getElementById("operate-description").textContent = text[2];
    document.querySelectorAll(".operate-rail-link").forEach(function (button) { var active = button.dataset.surface === state.active; button.classList.toggle("is-active", active); button.toggleAttribute("aria-current", active); });
    document.querySelectorAll("[data-state]").forEach(function (button) { button.setAttribute("aria-selected", button.dataset.state === state.preview ? "true" : "false"); });
    surface.dataset.surface = state.active; surface.dataset.state = state.loading ? "loading" : state.preview;
    if (state.loading || state.preview === "loading") surface.innerHTML = skeleton();
    else if (!state.tenantId) surface.innerHTML = empty("Choose a workspace to begin.", "Operations becomes available when your sign-in, a query parameter, or a workspace id provides tenant context.");
    else if (state.preview === "empty") surface.innerHTML = empty("No records in this view yet.", "This view is ready for the first session, campaign, or quality result returned for the workspace.");
    else if (state.preview === "error" || state.error) surface.innerHTML = empty("This operational view could not load.", state.error || "Refresh the workspace data. If this continues, verify access to the selected workspace.", '<button class="product-button product-button--quiet" type="button" data-retry><i data-lucide="refresh-cw"></i> Retry</button>');
    else surface.innerHTML = view()();
    window.lucide && window.lucide.createIcons({ nodes: [surface] });
  }
  function updateCounts() { var alerts = stats().escalated + state.flagged.length, values = { "rail-call-count": state.calls.length, "rail-alert-count": alerts, "rail-test-count": state.flagged.length, "rail-qa-count": state.flagged.length, "rail-contact-count": contacts().length, "rail-chat-count": state.calls.length, "rail-folder-count": Math.max(state.campaigns.length, state.requests.length) }; Object.keys(values).forEach(function (id) { document.getElementById(id).textContent = count(values[id]); }); }
  function setStatus(label, tone) { var element = document.getElementById("operate-context-status"); element.className = "operate-context-status" + (tone ? " is-" + tone : ""); element.innerHTML = "<i></i>" + esc(label); }
  function openTranscript(id) { if (!id) return; state.active = "chat"; state.transcript = { sessionId: id, entries: [] }; render(); api("/calls/" + encodeURIComponent(id) + "/transcript").then(function (result) { state.transcript = { sessionId: id, entries: result && result.entries ? result.entries : [] }; state.error = ""; render(); }).catch(function (error) { state.error = error.message; render(); }); }
  function refresh() {
    if (!state.tenantId) return;
    state.loading = true; state.error = ""; setStatus("Refreshing workspace", "loading"); render();
    Promise.all([api("/calls?page=0&size=50"), api("/qa/portfolio?threshold=70").catch(function () { return null; }), api("/qa/portfolio/flagged?threshold=70").catch(function () { return []; }), api("/campaigns").catch(function () { return []; }), api("/billing/invoices").catch(function () { return []; }), api("/profile").catch(function () { return null; }), api("/billing/account").catch(function () { return null; })])
      .then(function (result) { state.calls = (result[0] && result[0].content) || []; state.qa = result[1]; state.flagged = result[2] || []; state.campaigns = result[3] || []; state.invoices = result[4] || []; state.profile = result[5]; state.billing = result[6]; var path = state.profile && industryPaths[state.profile.industry]; return path ? api("/" + path + "/requests").catch(function () { return []; }) : []; })
      .then(function (requests) { state.requests = requests || []; state.loading = false; setStatus("Live workspace data", "good"); updateCounts(); render(); })
      .catch(function (error) { state.loading = false; state.error = error.message; setStatus("Could not refresh workspace", "danger"); render(); });
  }
  function load(tenantId) { state.tenantId = String(tenantId || "").trim(); if (!state.tenantId) return render(); try { localStorage.setItem("holos-tenant", state.tenantId); } catch (ignore) {} refresh(); }

  document.querySelectorAll("[data-surface]").forEach(function (button) { button.addEventListener("click", function () { state.active = button.dataset.surface; state.preview = "populated"; render(); }); });
  document.querySelectorAll("[data-state]").forEach(function (button) { button.addEventListener("click", function () { state.preview = button.dataset.state; render(); }); });
  document.getElementById("load-workspace").addEventListener("click", function () { load(input.value); });
  document.getElementById("refresh").addEventListener("click", refresh);
  input.addEventListener("keydown", function (event) { if (event.key === "Enter") { event.preventDefault(); load(input.value); } });
  surface.addEventListener("click", function (event) { var transcript = event.target.closest("[data-open-transcript]"); var acknowledgment = event.target.closest("[data-acknowledge]"); if (transcript) openTranscript(transcript.dataset.openTranscript); else if (acknowledgment) { state.acknowledged[acknowledgment.dataset.acknowledge] = true; render(); } else if (event.target.closest("[data-retry]")) { state.preview = "populated"; refresh(); } });
  window.holosResolveWorkspace({ input: input, load: load });
  render();
})();
