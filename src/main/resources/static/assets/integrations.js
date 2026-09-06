(function () {
  "use strict";
  var ui = window.HolosIntegrationsUI, input = document.getElementById("tenant-id");
  if (!ui || !input) return;
  var esc = ui.esc, api = ui.api, button = ui.button;
  var state = { catalog: [], connections: [], activity: [], executions: [], executionPage: 0, generation: 0,
    tools: [], credentials: [], schemas: [], results: [] };
  var editors = window.HolosIntegrationEditors ? window.HolosIntegrationEditors(ui) : null;
  var mcp = window.HolosMcpIntegrations ? window.HolosMcpIntegrations(ui) : null;
  var prefix = "/integrations", oauthKey = "holos-integration-oauth";
  var AUTH_LEVELS = ["NONE", "IDENTIFIED", "VERIFIED", "STEP_UP"];
  var PII_CLASSES = ["NONE", "CONTACT", "FINANCIAL", "HEALTH", "BIOMETRIC"];
  var IDEMPOTENCY_LEVELS = ["READ_ONLY", "IDEMPOTENT_KEYED", "NON_IDEMPOTENT"];
  var INDUSTRY_VALUES = ["CONSUMER_SERVICES", "FINANCIAL_SERVICES", "HEALTHCARE", "HOTELS", "INSURANCE", "RESTAURANTS", "RETAIL", "TELECOM", "UTILITIES"];
  function attr(key, value) { return 'data-' + key + '="' + esc(value) + '"'; }
  function actions(html) { return '<div class="int-actions">' + html + '</div>'; }
  function field(id, label, value, type, extra) {
    return '<div class="int-field"><label for="' + id + '">' + esc(label) + '</label><input name="' + id + '" id="' + id + '" type="' + (type || "text") + '" value="' + esc(value || "") + '" ' + (extra || "") + '></div>';
  }
  function footer(label) { return '<div class="int-actions"><button class="btn" type="button" data-dialog-close>Cancel</button><button class="btn btn-primary" type="submit">' + esc(label) + '</button></div>'; }
  function jsonField(id, label, value) { return '<div class="int-field"><label for="' + id + '">' + esc(label) + '</label><textarea class="int-mono" name="' + id + '" id="' + id + '" rows="6" required>' + esc(JSON.stringify(value, null, 2)) + '</textarea></div>'; }
  function value(form, name) { return form.elements.namedItem(name).value.trim(); }
  function checked(form, name) { return form.elements.namedItem(name).checked; }
  function checkbox(name, label) { return '<label class="int-checkbox"><input type="checkbox" name="' + name + '" required>' + esc(label) + '</label>'; }
  // Unlike checkbox() above (a consent gate that must always be ticked to submit), toggle() is a
  // plain on/off field -- confirmationRequired, enabled -- that starts wherever the record already is.
  function toggle(name, label, isChecked) { return '<label class="int-checkbox"><input type="checkbox" name="' + name + '"' + (isChecked ? " checked" : "") + '>' + esc(label) + '</label>'; }
  function selectField(id, label, options, selected, extra) {
    return '<div class="int-field"><label for="' + id + '">' + esc(label) + '</label><select name="' + id + '" id="' + id + '" ' + (extra || "") + '>' +
      options.map(function (o) {
        var v = typeof o === "string" ? o : o.value, l = typeof o === "string" ? o : o.label;
        return '<option value="' + esc(v) + '"' + (v === selected ? " selected" : "") + '>' + esc(l) + '</option>';
      }).join("") + '</select></div>';
  }
  function multiSelectField(id, label, options, selectedSet) {
    return '<div class="int-field"><label for="' + id + '">' + esc(label) + '</label><select name="' + id + '" id="' + id + '" multiple size="' + Math.min(6, options.length) + '">' +
      options.map(function (o) { return '<option value="' + esc(o) + '"' + (selectedSet.has(o) ? " selected" : "") + '>' + esc(o.replace(/_/g, " ")) + '</option>'; }).join("") + '</select></div>';
  }
  function selectedValues(form, name) { return Array.from(form.elements.namedItem(name).selectedOptions).map(function (o) { return o.value; }); }
  function connectionPath(key) { return prefix + "/connections/" + encodeURIComponent(key); }
  function connection(key) { return state.connections.find(function (c) { return c.key === key; }); }
  function provider(id) { return state.catalog.find(function (c) { return c.id === id; }); }
  function sectionError(id, error) {
    if (error.name === "AbortError") return;
    document.getElementById(id).innerHTML = ui.empty(error.message) + button("reload", "Retry", "refresh-cw");
  }

  function renderConnections() {
    document.getElementById("connection-count").textContent = state.connections.length + " configured";
    document.getElementById("connections-body").innerHTML = ui.table(
      ["Connection", "Status", "Credentials", "Last checked", "Actions"],
      state.connections.map(function (c) {
        var controls = button("connection-detail", "Details", "settings-2", attr("key", c.key)) +
          button("connection-test", "Test", "activity", attr("key", c.key));
        if (c.category === "CRM") controls += button("mapping", "Mapping", "git-compare-arrows", attr("key", c.key)) + button("sync-jobs", "Sync", "refresh-cw", attr("key", c.key));
        controls += button("disconnect", "Disconnect", "unplug", attr("key", c.key));
        return [
          '<strong>' + esc(c.name || c.provider) + '</strong><small>' + esc(c.category.replace(/_/g, " ")) + ' / ' + esc(c.runtimeMode || "Configuration") + '</small>',
          ui.status(c.enabled ? (c.diagnostic && c.diagnostic.status) || "Configured" : "Disabled"),
          ui.status(c.credentialStatus || "Stored") + (c.expiresAt ? '<small>Expires ' + esc(ui.when(c.expiresAt)) + '</small>' : ""),
          esc(c.diagnostic && c.diagnostic.checkedAt ? ui.when(c.diagnostic.checkedAt) : "Not tested"),
          actions(controls)
        ];
      }), "No systems connected to this workspace."
    );
    ui.refreshIcons();
  }
  function renderCatalog() {
    var query = document.getElementById("catalog-search").value.toLowerCase().trim();
    var category = document.getElementById("catalog-category").value;
    var rows = state.catalog.filter(function (item) {
      return (!category || item.category === category) && (!query || [item.id, item.name, item.category].join(" ").toLowerCase().includes(query));
    });
    document.getElementById("catalog-count").textContent = rows.length + " connectors";
    document.getElementById("catalog-body").innerHTML = ui.table(["Connector", "Category", "Availability", "Authentication", "Actions"], rows.map(function (item) {
      var controls = button("catalog-detail", "Details", "info", attr("provider", item.id));
      if (item.adapterAvailable) controls += button("connect", "Configure", "plus", attr("provider", item.id));
      if (item.oauthSupported) controls += button("oauth", "Sign in", "external-link", attr("provider", item.id));
      return [
        '<strong>' + esc(item.name) + '</strong><small>' + esc((item.capabilities || []).join(", ")) + '</small>',
        esc(item.category.replace(/_/g, " ")),
        ui.status(item.adapterAvailable ? "Available" : "Unavailable"),
        item.oauthSupported ? (item.oauthConfigured ? "OAuth / credential" : "OAuth setup required") : item.category === "MCP" ? "Optional bearer token" : "Credential",
        actions(controls)
      ];
    }), "No connectors match these filters.");
    ui.refreshIcons();
  }
  async function loadConnectors() {
    var gen = state.generation;
    try {
      var catalog = await api(prefix + "/catalog");
      if (gen !== state.generation) return;
      if (!Array.isArray(catalog)) throw new Error("The connector catalog returned an invalid response.");
      state.catalog = catalog; renderCatalog();
    } catch (e) { sectionError("catalog-body", e); }
    try {
      var rows = await api(prefix + "/connections");
      if (gen !== state.generation) return;
      if (!Array.isArray(rows)) throw new Error("Connections could not be loaded.");
      state.connections = rows; renderConnections();
    } catch (e) { sectionError("connections-body", e); }
    if (mcp && gen === state.generation) await mcp.load();
  }
  async function showConnection(key) {
    var c = connection(key); if (!c) return;
    var deps = await api(connectionPath(key) + "/dependencies");
    var html = '<dl class="int-detail-list">' + [
      ["Provider", c.provider], ["Runtime", c.runtimeMode], ["Credential status", c.credentialStatus],
      ["First connected", ui.when(c.createdAt)], ["Token expiry", c.expiresAt ? ui.when(c.expiresAt) : "Not supplied"],
      ["Last test", (c.diagnostic && c.diagnostic.status) || "Not tested"], ["Last successful request", ui.when(c.diagnostic && c.diagnostic.lastSuccessfulAt)],
      ["Diagnostic latency", c.diagnostic && c.diagnostic.latencyMs != null ? c.diagnostic.latencyMs + " ms" : "Not recorded"]
    ].map(function (r) { return '<div><dt>' + esc(r[0]) + '</dt><dd>' + esc(r[1] || "Not recorded") + '</dd></div>'; }).join("") + '</dl>' +
      '<h3>Dependencies</h3>' + dependencyTable(deps) +
      actions(button("connect", "Reconnect / rotate", "key-round", attr("provider", c.provider)));
    ui.openDialog(c.name || c.provider, html);
  }
  function dependencyTable(deps) {
    return ui.table(["Type", "Name", "Impact"], (deps.dependencies || []).map(function (d) {
      return [esc(d.type), esc(d.label || d.id), ui.status(d.blocking ? "Blocking" : "Referenced")];
    }), "No recorded dependencies.");
  }
  async function connect(id) {
    var item = provider(id); if (!item) throw new Error("Reload the catalog before connecting.");
    if (item.category === "MCP") { if (mcp) return mcp.configure(); throw new Error("MCP connector editor did not load."); }
    var existing = state.connections.find(function (c) { return c.category === item.category; });
    var dataSource = item.category === "DATA_SOURCE", postgres = id === "POSTGRESQL";
    var deps = !dataSource && existing ? await api(connectionPath(existing.key) + "/dependencies") : null;
    if (deps && (deps.dependencies || []).some(function (d) { return d.blocking; })) {
      ui.openDialog("Connection is in use", dependencyTable(deps) + '<p class="int-notice">Resolve blocking dependencies before replacing this connection.</p>'); return;
    }
    var domains = { ZOHO: "https://www.zohoapis.in", LEADSQUARED: "https://api-in21.leadsquared.com", SALESFORCE: "https://your-domain.my.salesforce.com", ZENDESK: "https://your-domain.zendesk.com", FRESHDESK: "https://your-domain.freshdesk.com", POSTGRESQL: "jdbc:postgresql://host:5432/database" };
    var html = '<p class="int-muted">' + esc(item.name) + '</p>';
    if (existing && !dataSource) html += '<p class="int-notice">This workspace has one ' + esc(item.category.toLowerCase()) + ' connection. Saving replaces ' + esc(existing.provider) + '.</p>' + dependencyTable(deps);
    html += '<div class="int-field-grid">' + (dataSource ? field("connectionName", "Connection name", "", "text", 'required maxlength="80" pattern="[A-Za-z0-9][A-Za-z0-9._-]{0,79}"') : "") +
      field("accessToken", postgres ? "Database password" : "Access token / API key", "", "password", 'required autocomplete="new-password" maxlength="2000"') +
      field("secondaryCredential", postgres ? "Database username" : id === "LEADSQUARED" ? "Secret key" : id === "FRESHDESK" || id === "ZENDESK" ? "Account email / secondary credential" : "Secondary credential (optional)", "", postgres ? "text" : "password", 'autocomplete="new-password" maxlength="500"') +
      field("apiDomain", postgres ? "JDBC URL" : "API base URL (optional)", "", "text", 'placeholder="' + esc(domains[id] || "Provider default") + '" maxlength="500"') +
      (id === "LEADSQUARED" ? field("activityConfig", "Activity event code (optional)", "", "text", 'inputmode="numeric"') : "") + '</div>';
    if (dataSource) html += jsonField("configurationJson", "Provider configuration", {});
    if (existing && !dataSource) html += checkbox("replaceConfirmed", "I reviewed the dependencies and approve replacing this connection.");
    html += footer("Save connection");
    ui.openDialog("Connect " + item.name, html, async function (form) {
      var body = { provider: id, accessToken: value(form, "accessToken"), secondaryCredential: value(form, "secondaryCredential") || null, apiDomain: value(form, "apiDomain") || null };
      var path = item.category === "CRM" ? "/crm/connection" : "/calendar/connection";
      if (id === "LEADSQUARED") body.activityConfig = value(form, "activityConfig") || null;
      if (dataSource) {
        var configuration = JSON.parse(value(form, "configurationJson"));
        if (!configuration || Array.isArray(configuration) || typeof configuration !== "object") throw new Error("Provider configuration must be a JSON object.");
        body.configurationJson = JSON.stringify(configuration); body.readOnly = true;
        path = "/data-sources/" + encodeURIComponent(value(form, "connectionName")) + "/connection";
      }
      await api(path, body, "PUT");
      form.querySelectorAll('input[type="password"]').forEach(function (el) { el.value = ""; });
      ui.flash("Connection saved. Run a health test to verify provider access.");
      await loadConnectors(); await loadActivity();
    });
  }
  async function startOauth(id) {
    var item = provider(id); if (!item) return;
    var limitations = (item.limitations || []).map(function (x) { return '<li>' + esc(x) + '</li>'; }).join("");
    ui.openDialog("Authorize " + item.name,
      '<p class="int-notice">' + (item.oauthConfigured ? "Authorization takes place on the provider website. Credentials stay on the server." : "This provider needs server-side OAuth client configuration before sign-in is available.") + '</p>' +
      (limitations ? '<ul>' + limitations + '</ul>' : "") +
      '<h3>Requested permissions</h3><p class="int-muted">' + esc((item.oauthScopes || []).join(", ") || "Review the exact permissions on the provider consent screen.") + '</p>' +
      (item.oauthConfigured && id === "GOOGLE_SHEETS" ? field("oauthName", "Connection name", "", "text", 'required maxlength="80"') + field("oauthResource", "Spreadsheet ID", "", "text", "required") : "") +
      (item.oauthConfigured && id === "GOOGLE_CALENDAR" ? field("oauthResource", "Calendar ID", "primary", "text") : "") +
      (item.oauthConfigured ? checkbox("oauthConfirmed", "I authorize connecting this provider to the selected workspace.") + footer("Continue to provider") : ""),
      async function (form) {
        var redirectUri = location.origin + location.pathname;
        var result = await api(prefix + "/oauth/" + encodeURIComponent(id) + "/start", { redirectUri: redirectUri, confirmed: true,
          name: form.elements.namedItem("oauthName") ? value(form, "oauthName") : null,
          resource: form.elements.namedItem("oauthResource") ? value(form, "oauthResource") : null });
        var url = new URL(result.authorizationUrl);
        if (url.protocol !== "https:") throw new Error("Provider authorization URL must use HTTPS.");
        sessionStorage.setItem(oauthKey, JSON.stringify({ provider: id, tenant: ui.tenant(), redirectUri: redirectUri, createdAt: Date.now() }));
        location.assign(url.href);
        return false;
      });
  }
  async function finishOauth() {
    var params = new URLSearchParams(location.search);
    if (!params.has("code") && !params.has("error")) return;
    var code = params.get("code"), oauthState = params.get("state"), failure = params.get("error");
    var url = new URL(location.href); ["code", "state", "error", "error_description"].forEach(function (k) { url.searchParams.delete(k); }); history.replaceState(null, "", url);
    var pending;
    try { pending = JSON.parse(sessionStorage.getItem(oauthKey) || "null"); } finally { sessionStorage.removeItem(oauthKey); }
    if (!pending || pending.tenant !== ui.tenant() || Date.now() - pending.createdAt > 15 * 60000) throw new Error("Authorization expired or belongs to another workspace. Start provider sign-in again.");
    if (failure) throw new Error("Provider authorization was cancelled or declined.");
    if (!code || !oauthState) throw new Error("Provider callback is incomplete.");
    await api(prefix + "/oauth/" + encodeURIComponent(pending.provider) + "/callback", { code: code, state: oauthState, redirectUri: pending.redirectUri });
    ui.flash("Provider authorization completed.");
  }
  async function disconnect(key) {
    var deps = await api(connectionPath(key) + "/dependencies");
    var blocked = deps.canDisconnect === false || (deps.dependencies || []).some(function (d) { return d.blocking; });
    ui.openDialog("Disconnect " + (connection(key).name || key), dependencyTable(deps) +
      (blocked ? '<p class="int-notice">Resolve blocking dependencies before disconnecting.</p>' : checkbox("confirmed", "Disconnect this system. Future requests that need it will stop working.") + footer("Disconnect")),
      async function () {
        await api(connectionPath(key) + "/disconnect", { confirmed: true });
        ui.flash("Connection disconnected. The change is recorded in activity."); await loadConnectors(); await loadActivity();
      });
  }
  async function testConnection(key) {
    ui.openDialog("Test connection", '<p class="int-notice">This sends a read-only diagnostic request to ' + esc(connection(key).provider) + '. No CRM records will be created.</p>' + footer("Run health test"),
      async function () {
        var result = await api(connectionPath(key) + "/test", {});
        ui.detail("Connection diagnostic", result); await loadConnectors(); await loadActivity(); return false;
      });
  }
  async function mapping(key) {
    var mapping = await api(connectionPath(key) + "/mapping");
    var fields = mapping.fields || {};
    ui.openDialog("CRM field mapping",
      '<p class="int-muted">Source payload fields map to the CRM adapter\'s contact and interaction fields.</p>' +
      '<div class="int-field"><label for="mapping-direction">Direction</label><select id="mapping-direction" name="direction"><option value="OUTBOUND">Outbound: Holos to CRM</option></select></div>' +
      '<div class="int-field-grid">' +
      field("customerPhoneNumber", "Source field for customer phone", fields.customerPhoneNumber || "customerPhoneNumber", "text", "required") +
      field("customerName", "Source field for customer name", fields.customerName || "customerName", "text", "required") +
      field("summary", "Source field for call summary", fields.summary || "summary", "text", "required") + '</div>' +
      '<label class="int-checkbox"><input name="enabled" type="checkbox" ' + (mapping.enabled !== false ? "checked" : "") + '>Enable this mapping</label>' +
      '<p class="int-muted">Matching and duplicate resolution use the provider adapter\'s phone lookup. Inbound and bidirectional sync are not enabled.</p>' + footer("Save mapping"),
      async function (form) {
        await api(connectionPath(key) + "/mapping", { direction: "OUTBOUND", enabled: checked(form, "enabled"), fields: {
          customerPhoneNumber: value(form, "customerPhoneNumber"), customerName: value(form, "customerName"), summary: value(form, "summary")
        } }, "PUT"); ui.flash("CRM mapping saved."); await loadActivity();
      });
  }
  async function syncJobs(key) {
    var jobs = await api(connectionPath(key) + "/sync-jobs");
    ui.openDialog("CRM sync jobs", '<p class="int-muted">An explicit sync writes a contact and interaction to the connected CRM. Matching follows the provider adapter.</p>' +
      ui.table(["Created", "Status", "Attempts", "Actions"], jobs.map(function (job) {
        return [esc(ui.when(job.createdAt)), ui.status(job.status), esc(job.attempts), actions(button("job-detail", "Details", "file-search", attr("key", key) + " " + attr("id", job.id)) +
          (job.status === "FAILED" ? button("job-retry", "Retry", "rotate-ccw", attr("key", key) + " " + attr("id", job.id)) : ""))];
      }), "No sync jobs have been recorded.") +
      actions(button("sync-new", "New sync", "plus", attr("key", key))));
    state.jobs = jobs;
  }
  async function newSync(key) {
    var mapping = await api(connectionPath(key) + "/mapping"), payload = {};
    Object.keys(mapping.fields || { customerPhoneNumber: "customerPhoneNumber", customerName: "customerName", summary: "summary" }).forEach(function (k) {
      payload[(mapping.fields || {})[k] || k] = "";
    });
    ui.openDialog("New CRM sync", jsonField("syncPayload", "Source payload", payload) +
      field("idempotencyKey", "Idempotency key", crypto.randomUUID(), "text", 'required maxlength="120"') +
      checkbox("confirmed", "I authorize writing this payload to the connected CRM.") + footer("Run sync"), async function (form) {
        var body = JSON.parse(value(form, "syncPayload"));
        if (!body || typeof body !== "object" || Array.isArray(body)) throw new Error("Source payload must be a JSON object.");
        var job = await api(connectionPath(key) + "/sync-jobs", { confirmed: true, idempotencyKey: value(form, "idempotencyKey"), payload: body });
        ui.detail("Sync result", job); await loadActivity(); return false;
      });
  }
  function retryJob(key, id) {
    ui.openDialog("Retry failed sync", '<p class="int-notice">The provider may have processed part of the earlier request. A retry could create a duplicate interaction.</p>' +
      checkbox("confirmed", "I reviewed the failure and accept the duplicate risk.") + footer("Retry sync"),
      async function () {
        var job = await api(connectionPath(key) + "/sync-jobs/" + encodeURIComponent(id) + "/retry", { confirmed: true, acknowledgeDuplicateRisk: true });
        ui.detail("Retry result", job); await loadActivity(); return false;
      });
  }
  // ---------- Your own tools ----------
  function toolPath(name) { return "/custom-tools/" + encodeURIComponent(name); }
  function tool(name) { return state.tools.find(function (t) { return t.toolName === name; }); }
  function filteredTools() {
    var q = document.getElementById("tool-search").value.trim().toLowerCase();
    return state.tools.filter(function (t) { return !q || [t.toolName, t.description, t.endpointUrl].join(" ").toLowerCase().includes(q); });
  }
  function renderTools() {
    var rows = filteredTools();
    document.getElementById("tool-count").textContent = state.tools.length + " tools";
    document.getElementById("tools-body").innerHTML = ui.table(
      ["Tool", "Endpoint", "Auth / PII", "Status", "Actions"],
      rows.map(function (t) {
        var controls = button("tool-dependencies", "Dependencies", "git-branch", attr("tool", t.toolName)) +
          button("tool-edit", "Edit", "pencil", attr("tool", t.toolName)) +
          (t.enabled ? button("tool-disable", "Disable", "power-off", attr("tool", t.toolName)) : "");
        return [
          '<strong>' + esc(t.toolName) + '</strong><small>' + esc(t.description) + '</small>',
          '<span class="int-mono">' + esc(t.endpointUrl) + '</span>',
          esc(t.authLevel) + ' / ' + esc(t.piiClass),
          ui.status(t.enabled ? "Enabled" : "Disabled"),
          actions(controls)
        ];
      }), "No custom tools declared yet."
    );
    ui.refreshIcons();
  }
  async function loadTools() {
    var gen = state.generation;
    try {
      var rows = await api("/custom-tools");
      if (gen !== state.generation) return;
      if (!Array.isArray(rows)) throw new Error("Custom tools could not be loaded.");
      state.tools = rows; renderTools();
    } catch (e) { sectionError("tools-body", e); }
  }
  // Edit-only (registering a new tool uses the always-present inline form in the page itself,
  // not a dialog -- see toolRegisterForm below).
  function toolForm(t) {
    var credOptions = [{ value: "", label: "No credential" }].concat(state.credentials.map(function (c) { return { value: c.credentialId, label: c.name }; }));
    return field("description", "Description", t.description, "text", 'required maxlength="500"') +
      field("endpointUrl", "Endpoint URL", t.endpointUrl, "text", 'required maxlength="1000" placeholder="https://api.example.com/loyalty"') +
      jsonField("requestSchemaJson", "Request schema (JSON Schema subset)", JSON.parse(t.requestSchemaJson)) +
      '<div class="int-field-grid">' +
      selectField("authLevel", "Auth level", AUTH_LEVELS, t.authLevel) +
      selectField("piiClass", "PII class", PII_CLASSES, t.piiClass) +
      selectField("idempotency", "Idempotency", IDEMPOTENCY_LEVELS, t.idempotency) +
      field("timeoutMs", "Timeout (ms)", t.timeoutMs, "number", 'required min="100" max="30000"') +
      field("maxAttempts", "Max attempts", t.maxAttempts, "number", 'required min="1" max="5"') +
      selectField("credentialId", "Credential", credOptions, t.credentialId || "") +
      '</div>' +
      multiSelectField("industries", "Industries (none selected = every industry)", INDUSTRY_VALUES, new Set(t.industries)) +
      toggle("confirmationRequired", "Require explicit confirmation before this tool acts", t.confirmationRequired) +
      toggle("enabled", "Enabled", t.enabled);
  }
  var toolRegisterForm = document.getElementById("tool-register-form");
  var toolRegisterToggle = document.getElementById("tool-register-toggle");
  function closeToolRegisterForm() { toolRegisterForm.hidden = true; toolRegisterForm.reset(); }
  toolRegisterToggle.addEventListener("click", function () { toolRegisterForm.hidden = !toolRegisterForm.hidden; if (!toolRegisterForm.hidden) toolRegisterForm.querySelector("#toolName").focus(); });
  document.getElementById("tool-register-cancel").addEventListener("click", closeToolRegisterForm);
  toolRegisterForm.addEventListener("submit", function (event) {
    event.preventDefault();
    ui.task(toolRegisterForm.querySelector('button[type="submit"]'), async function () {
      var form = toolRegisterForm;
      var schemaText = value(form, "requestSchemaJson");
      JSON.parse(schemaText);
      await api("/custom-tools", {
        toolName: value(form, "toolName"), description: value(form, "description"), endpointUrl: value(form, "endpointUrl"),
        requestSchemaJson: schemaText, authLevel: value(form, "authLevel"), piiClass: value(form, "piiClass"),
        idempotency: value(form, "idempotency"), confirmationRequired: checked(form, "confirmationRequired"),
        timeoutMs: Number(value(form, "timeoutMs")), maxAttempts: Number(value(form, "maxAttempts")),
        industries: selectedValues(form, "industries")
      });
      ui.flash("Tool registered. Attach a credential from Edit if the endpoint needs one.");
      closeToolRegisterForm();
      await loadTools();
    });
  });
  async function editTool(name) {
    var t = tool(name); if (!t) return;
    ui.openDialog("Edit " + name, toolForm(t) + footer("Save changes"), async function (form) {
      var schemaText = value(form, "requestSchemaJson");
      JSON.parse(schemaText);
      await api(toolPath(name), {
        description: value(form, "description"), endpointUrl: value(form, "endpointUrl"),
        requestSchemaJson: schemaText, responseSchemaJson: t.responseSchemaJson || null,
        authLevel: value(form, "authLevel"), piiClass: value(form, "piiClass"), idempotency: value(form, "idempotency"),
        confirmationRequired: checked(form, "confirmationRequired"),
        timeoutMs: Number(value(form, "timeoutMs")), maxAttempts: Number(value(form, "maxAttempts")),
        industries: selectedValues(form, "industries"), credentialId: value(form, "credentialId") || null,
        expectedRevision: t.revision, enabled: checked(form, "enabled")
      }, "PUT");
      ui.flash("Tool updated."); await loadTools();
    });
  }
  async function toolDependencyRows(name) {
    var deps = await api(toolPath(name) + "/dependencies");
    return ui.table(["Agent", "Version", "Status", "Node"], deps.map(function (d) {
      return [esc(d.agentName), "v" + d.versionNumber, ui.status(d.status), esc(d.nodeId)];
    }), "No agent version currently references this tool.");
  }
  async function toolDependencies(name) {
    ui.openDialog("Dependencies for " + name, await toolDependencyRows(name));
  }
  async function disableTool(name) {
    var rows = await toolDependencyRows(name);
    ui.openDialog("Disable " + name, rows +
      '<p class="int-notice">Disabling stops any agent still calling this tool from succeeding at runtime.</p>' +
      checkbox("confirmed", "Disable this tool.") + footer("Disable"),
      async function () {
        await api(toolPath(name) + "?confirm=true", undefined, "DELETE");
        ui.flash("Tool disabled."); await loadTools();
      });
  }

  // ---------- Tool credentials ----------
  function credential(id) { return state.credentials.find(function (c) { return c.credentialId === id; }); }
  function renderCredentials() {
    document.getElementById("credentials-body").innerHTML = ui.table(
      ["Name", "Type", "Allowed tools", "Expires", "Status", "Actions"],
      state.credentials.map(function (c) {
        var controls = button("credential-edit", "Rotate", "key-round", attr("id", c.credentialId)) +
          (c.enabled ? button("credential-disable", "Disable", "power-off", attr("id", c.credentialId)) : "");
        return [esc(c.name), esc(c.authType), esc((c.allowedToolNames || []).join(", ")), c.expiresAt ? esc(ui.when(c.expiresAt)) : "Never", ui.status(c.enabled ? "Enabled" : "Disabled"), actions(controls)];
      }), "No tool credentials saved yet."
    );
    ui.refreshIcons();
  }
  async function loadCredentials() {
    var gen = state.generation;
    try {
      var rows = await api("/custom-tools/credentials");
      if (gen !== state.generation) return;
      if (!Array.isArray(rows)) throw new Error("Tool credentials could not be loaded.");
      state.credentials = rows; renderCredentials();
    } catch (e) { sectionError("credentials-body", e); }
  }
  function credentialForm(c) {
    return field("name", "Name", c ? c.name : "", "text", 'required maxlength="200" placeholder="Loyalty API key"') +
      selectField("authType", "Auth type", ["BEARER", "BASIC", "HEADER"], c ? c.authType : "BEARER") +
      field("headerName", "Header name (HEADER type only)", c ? c.headerName : "", "text", 'maxlength="100" placeholder="X-Api-Key"') +
      field("secret", c ? "New secret (leave blank to keep current)" : "Secret", "", "password", (c ? "" : "required") + ' maxlength="4000" autocomplete="new-password"') +
      field("allowedToolNames", "Allowed tool names (comma-separated)", c ? (c.allowedToolNames || []).join(", ") : "", "text", 'required placeholder="check_loyalty_points"') +
      field("allowedOrigin", "Allowed origin (HTTPS origin only, no path)", c ? c.allowedOrigin : "", "text", 'required maxlength="1000" placeholder="https://api.example.com"') +
      field("expiresAt", "Expires", c && c.expiresAt ? c.expiresAt.slice(0, 16) : "", "datetime-local", "required");
  }
  function credentialBody(form) {
    return {
      name: value(form, "name"), authType: value(form, "authType"), headerName: value(form, "headerName") || null,
      secret: value(form, "secret") || null,
      allowedToolNames: value(form, "allowedToolNames").split(",").map(function (s) { return s.trim(); }).filter(Boolean),
      allowedOrigin: value(form, "allowedOrigin"), expiresAt: new Date(value(form, "expiresAt")).toISOString()
    };
  }
  async function newCredential() {
    ui.openDialog("New tool credential", credentialForm(null) + footer("Save"), async function (form) {
      await api("/custom-tools/credentials", credentialBody(form));
      ui.flash("Credential saved. Attach it to a tool from that tool's Edit dialog.");
      await loadCredentials();
    });
  }
  async function editCredential(id) {
    var c = credential(id); if (!c) return;
    ui.openDialog("Rotate " + c.name, credentialForm(c) + footer("Save changes"), async function (form) {
      await api("/custom-tools/credentials/" + encodeURIComponent(id), credentialBody(form), "PUT");
      ui.flash("Credential updated."); await loadCredentials();
    });
  }
  async function disableCredential(id) {
    var c = credential(id); if (!c) return;
    ui.openDialog("Disable " + c.name,
      '<p class="int-notice">Any tool referencing this credential will fail its next real call.</p>' +
      checkbox("confirmed", "Disable this credential.") + footer("Disable"),
      async function () {
        await api("/custom-tools/credentials/" + encodeURIComponent(id) + "?confirm=true", undefined, "DELETE");
        ui.flash("Credential disabled."); await loadCredentials();
      });
  }

  // ---------- Call analysis ----------
  function schema(id) { return state.schemas.find(function (s) { return s.schemaId === id; }); }
  function renderSchemas() {
    document.getElementById("schemas-body").innerHTML = ui.table(
      ["Schema", "Fields", "Delivery", "Status", "Actions"],
      state.schemas.map(function (s) {
        var controls = button("schema-fields", "Fields", "list", attr("id", s.schemaId)) + button("schema-edit", "Edit", "pencil", attr("id", s.schemaId));
        return [
          '<strong>' + esc(s.name) + '</strong><small>' + esc(s.description || "") + '</small>',
          String(s.fields.length) + (s.fields.length === 1 ? " field" : " fields"),
          s.webhookUrl ? '<span class="int-mono">' + esc(s.webhookUrl) + '</span>' : "Not delivered",
          ui.status(s.enabled ? "Enabled" : "Disabled"),
          actions(controls)
        ];
      }), "No call-analysis schemas declared yet."
    );
    var select = document.getElementById("result-schema-filter"), current = select.value;
    select.innerHTML = '<option value="">All schemas</option>' + state.schemas.map(function (s) {
      return '<option value="' + esc(s.schemaId) + '"' + (s.schemaId === current ? " selected" : "") + '>' + esc(s.name) + '</option>';
    }).join("");
    ui.refreshIcons();
  }
  async function loadSchemas() {
    var gen = state.generation;
    try {
      var rows = await api("/post-call-analysis/schemas");
      if (gen !== state.generation) return;
      if (!Array.isArray(rows)) throw new Error("Call analysis schemas could not be loaded.");
      state.schemas = rows; renderSchemas(); renderResults();
    } catch (e) { sectionError("schemas-body", e); }
  }
  function schemaForm(s) {
    var sampleFields = s ? s.fields : [{ key: "refund_offered", label: "Did the agent offer a refund?", type: "BOOLEAN", options: [], required: false, constraints: null }];
    return field("name", "Name", s ? s.name : "", "text", 'required maxlength="200" placeholder="Refund quality check"') +
      field("description", "Description", s ? s.description : "", "text", 'maxlength="500"') +
      field("webhookUrl", "Delivery webhook URL (optional)", s ? s.webhookUrl : "", "text", 'maxlength="1000" placeholder="https://api.example.com/analysis-results"') +
      jsonField("fields", "Fields (key, label, type: BOOLEAN | TEXT | NUMBER | SELECTOR, options, required)", sampleFields) +
      (s ? toggle("enabled", "Enabled", s.enabled) : "");
  }
  async function newSchema() {
    ui.openDialog("New call analysis schema", schemaForm(null) + footer("Create"), async function (form) {
      var fields = JSON.parse(value(form, "fields"));
      if (!Array.isArray(fields)) throw new Error("Fields must be a JSON array.");
      await api("/post-call-analysis/schemas", { name: value(form, "name"), description: value(form, "description") || null, fields: fields, webhookUrl: value(form, "webhookUrl") || null, enabled: true });
      ui.flash("Schema created."); await loadSchemas();
    });
  }
  async function editSchema(id) {
    var s = schema(id); if (!s) return;
    ui.openDialog("Edit " + s.name, schemaForm(s) + footer("Save changes"), async function (form) {
      var fields = JSON.parse(value(form, "fields"));
      if (!Array.isArray(fields)) throw new Error("Fields must be a JSON array.");
      await api("/post-call-analysis/schemas/" + encodeURIComponent(s.name), { name: value(form, "name"), description: value(form, "description") || null, fields: fields, webhookUrl: value(form, "webhookUrl") || null, enabled: checked(form, "enabled") }, "PUT");
      ui.flash("Schema updated."); await loadSchemas();
    });
  }
  function schemaFields(id) {
    var s = schema(id); if (!s) return;
    ui.detail(s.name + " -- fields", s.fields);
  }
  function renderResults() {
    var filter = document.getElementById("result-schema-filter").value;
    var rows = state.results.filter(function (r) { return !filter || r.schemaId === filter; });
    document.getElementById("result-count").textContent = rows.length + " results";
    document.getElementById("results-body").innerHTML = ui.table(
      ["Session", "Schema", "Evaluated", "Validation", "Actions"],
      rows.map(function (r) {
        var s = schema(r.schemaId);
        return [esc(r.sessionId), esc(s ? s.name : r.schemaId), esc(ui.when(r.evaluatedAt)), ui.status(r.validationPassed ? "Passed" : "Failed"), actions(button("result-detail", "Details", "file-search", attr("id", r.resultId)))];
      }), "No call-analysis results yet."
    );
    ui.refreshIcons();
  }
  async function loadResults() {
    var gen = state.generation;
    try {
      var rows = await api("/post-call-analysis/results");
      if (gen !== state.generation) return;
      if (!Array.isArray(rows)) throw new Error("Call analysis results could not be loaded.");
      state.results = rows; renderResults();
    } catch (e) { sectionError("results-body", e); }
  }
  async function resultDetail(id) {
    var r = state.results.find(function (x) { return x.resultId === id; });
    if (!r) return;
    var deliveries = await api("/post-call-analysis/results/" + encodeURIComponent(id) + "/deliveries");
    ui.openDialog("Result " + r.sessionId,
      '<dl class="int-detail-list">' + Object.keys(r.fieldValues || {}).map(function (k) {
        return '<div><dt>' + esc(k) + '</dt><dd>' + esc(r.fieldValues[k]) + '</dd></div>';
      }).join("") + '</dl>' +
      '<h3>Deliveries</h3>' + ui.table(["Delivered to", "Status", "Attempts", "Last error"], deliveries.map(function (d) {
        return [esc(d.webhookUrl), ui.status(d.status), esc(d.attempts), esc(d.lastError || "None")];
      }), "This result has no delivery attempts recorded."));
  }

  function filteredActivity() {
    var q = document.getElementById("activity-search").value.trim().toLowerCase(), s = document.getElementById("activity-status").value;
    return state.activity.filter(function (a) {
      return (!q || [a.action, a.actor, a.key, a.message].join(" ").toLowerCase().includes(q)) && (!s || (s === "SUCCESS" ? /SUCCESS|SUCCEEDED|OK/.test(a.status) : a.status === s));
    });
  }
  function renderActivity() {
    var rows = filteredActivity();
    document.getElementById("activity-body").innerHTML = ui.table(["When", "Connection", "Action", "Status", "Actor", "Details"], rows.map(function (a) {
      return [esc(ui.when(a.occurredAt)), esc(a.key), esc(a.action), ui.status(a.status), esc(a.actor), button("activity-detail", "Details", "file-search", attr("id", a.id))];
    }), "No recorded activity matches these filters.");
    document.getElementById("activity-window").textContent = rows.length + " shown from the latest " + state.activity.length + " records. Earlier activity is not included in this window.";
    ui.refreshIcons();
  }
  async function loadActivity() {
    var gen = state.generation;
    try {
      var data = await api(prefix + "/activity?limit=" + document.getElementById("activity-limit").value);
      if (gen !== state.generation) return;
      if (!Array.isArray(data)) throw new Error("Activity could not be loaded.");
      state.activity = data; renderActivity();
    } catch (e) { sectionError("activity-body", e); }
  }
  async function loadExecutions() {
    var gen = state.generation;
    var params = new URLSearchParams({ page: String(state.executionPage), size: "25", q: document.getElementById("execution-search").value, status: document.getElementById("execution-status").value });
    try {
      var page = await api("/custom-tools/activity?" + params);
      if (gen !== state.generation) return;
      if (!page || !Array.isArray(page.content)) throw new Error("Execution history could not be loaded.");
      state.executions = page.content;
      document.getElementById("executions-body").innerHTML = ui.table(["Started", "Tool", "Source", "Status", "Duration", "Details"], page.content.map(function (x) {
        return [esc(ui.when(x.startedAt)), '<strong>' + esc(x.toolName) + '</strong><small>' + esc(x.sessionId || "") + '</small>', esc(x.source), ui.status(x.status), esc(x.durationMs == null ? "-" : x.durationMs + " ms"), button("execution-detail", "Details", "file-search", attr("id", x.executionId))];
      }), "No tool executions match these filters.");
      document.getElementById("executions-pagination").innerHTML = button("executions-prev", "Previous", "chevron-left", state.executionPage === 0 ? "disabled" : "") +
        '<span class="int-muted">Page ' + (page.number + 1) + ' of ' + Math.max(1, page.totalPages) + ' / ' + page.totalElements + ' records</span>' +
        button("executions-next", "Next", "chevron-right", state.executionPage + 1 >= page.totalPages ? "disabled" : "");
      ui.refreshIcons();
    } catch (e) { sectionError("executions-body", e); }
  }
  function exportActivity() {
    var cols = ["occurredAt", "key", "action", "status", "actor", "message"];
    function csv(v) { var s = String(v == null ? "" : v); if (/^[=+@\-\t\r\n]/.test(s)) s = "'" + s; return '"' + s.replace(/"/g, '""') + '"'; }
    var data = [cols.join(",")].concat(filteredActivity().map(function (row) { return cols.map(function (col) { return csv(row[col]); }).join(","); })).join("\r\n");
    var url = URL.createObjectURL(new Blob([data], { type: "text/csv;charset=utf-8" }));
    var a = document.createElement("a"); a.href = url; a.download = "holos-integration-activity.csv"; a.click(); setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
  }
  function selectView(view, focus) {
    if (!document.getElementById("integration-" + view)) view = "connectors";
    document.querySelectorAll("[data-view]").forEach(function (tab) {
      var active = tab.dataset.view === view; tab.setAttribute("aria-selected", String(active)); tab.tabIndex = active ? 0 : -1;
      document.getElementById(tab.getAttribute("aria-controls")).hidden = !active;
      if (active && focus) tab.focus();
    });
    history.replaceState(null, "", location.pathname + location.search + "#" + view);
  }
  document.querySelector(".int-tabs").addEventListener("click", function (event) { var tab = event.target.closest("[data-view]"); if (tab) selectView(tab.dataset.view); });
  document.querySelector(".int-tabs").addEventListener("keydown", function (event) {
    var tabs = Array.from(document.querySelectorAll("[data-view]")), index = tabs.indexOf(document.activeElement);
    if (index < 0 || !["ArrowRight", "ArrowLeft", "Home", "End"].includes(event.key)) return;
    event.preventDefault();
    var next = event.key === "Home" ? 0 : event.key === "End" ? tabs.length - 1 : (index + (event.key === "ArrowRight" ? 1 : -1) + tabs.length) % tabs.length;
    selectView(tabs[next].dataset.view, true);
  });
  document.addEventListener("click", function (event) {
    var el = event.target.closest("[data-action]"); if (!el) return;
    var action = el.dataset.action, key = el.dataset.key, id = el.dataset.id;
    var handlers = {
      "reload": function () { return load(ui.tenant()); }, "connect": function () { return connect(el.dataset.provider); },
      "catalog-detail": function () { ui.detail("Connector details", provider(el.dataset.provider)); },
      "connection-detail": function () { return showConnection(key); }, "connection-test": function () { return testConnection(key); },
      "oauth": function () { return startOauth(el.dataset.provider); }, "disconnect": function () { return disconnect(key); },
      "mapping": function () { return mapping(key); }, "sync-jobs": function () { return syncJobs(key); }, "sync-new": function () { return newSync(key); },
      "job-retry": function () { return retryJob(key, id); }, "job-detail": function () { ui.detail("Sync job", (state.jobs || []).find(function (j) { return String(j.id) === id; })); },
      "activity-detail": function () { ui.detail("Activity event", state.activity.find(function (a) { return String(a.id) === id; })); },
      "activity-export": exportActivity, "execution-detail": async function () { ui.detail("Tool execution", await api("/custom-tools/activity/" + encodeURIComponent(id))); },
      "executions-prev": function () { state.executionPage = Math.max(0, state.executionPage - 1); return loadExecutions(); },
      "executions-next": function () { state.executionPage++; return loadExecutions(); },
      "tool-edit": function () { return editTool(el.dataset.tool); },
      "tool-dependencies": function () { return toolDependencies(el.dataset.tool); }, "tool-disable": function () { return disableTool(el.dataset.tool); },
      "credential-new": newCredential, "credential-edit": function () { return editCredential(id); }, "credential-disable": function () { return disableCredential(id); },
      "schema-new": newSchema, "schema-edit": function () { return editSchema(id); }, "schema-fields": function () { return schemaFields(id); },
      "result-detail": function () { return resultDetail(id); }
    };
    if (handlers[action]) ui.task(el, handlers[action]);
  });
  document.getElementById("catalog-search").addEventListener("input", renderCatalog);
  document.getElementById("catalog-category").addEventListener("change", renderCatalog);
  document.getElementById("activity-search").addEventListener("input", renderActivity);
  document.getElementById("activity-status").addEventListener("change", renderActivity);
  document.getElementById("activity-limit").addEventListener("change", function () { ui.task(null, loadActivity); });
  var searchTimer;
  document.getElementById("execution-search").addEventListener("input", function () { clearTimeout(searchTimer); searchTimer = setTimeout(function () { state.executionPage = 0; loadExecutions(); }, 300); });
  document.getElementById("execution-status").addEventListener("change", function () { state.executionPage = 0; loadExecutions(); });
  document.getElementById("tool-search").addEventListener("input", renderTools);
  document.getElementById("result-schema-filter").addEventListener("change", renderResults);
  async function load(tenantId) {
    tenantId = (tenantId || "").trim(); if (!tenantId) return;
    state.generation++; if (editors) editors.reset(); if (mcp) mcp.reset(); ui.setTenant(tenantId);
    state.catalog = []; state.connections = []; state.activity = []; state.executions = []; state.executionPage = 0;
    state.tools = []; state.credentials = []; state.schemas = []; state.results = [];
    ["connections-body", "catalog-body", "activity-body", "executions-body", "tools-body", "credentials-body", "schemas-body", "results-body"]
      .forEach(function (id) { document.getElementById(id).innerHTML = ui.empty("Loading..."); });
    try { await finishOauth(); } catch (e) { ui.flash(e.message, true); }
    await loadConnectors();
    if (editors) await editors.load();
    await loadActivity(); await loadExecutions();
    await loadCredentials(); await loadTools();
    await loadSchemas(); await loadResults();
    ui.refreshIcons();
  }
  document.getElementById("load-workspace").addEventListener("click", function () { ui.task(this, function () { return load(input.value); }); });
  input.addEventListener("keydown", function (event) { if (event.key === "Enter") { event.preventDefault(); ui.task(null, function () { return load(input.value); }); } });
  document.getElementById("integration-refresh").addEventListener("click", function () { ui.task(this, function () { return load(ui.tenant() || input.value); }); });
  selectView(location.hash.slice(1) || "connectors"); ui.refreshIcons();
  window.holosResolveWorkspace({ input: input, load: function (id) { ui.task(null, function () { return load(id); }); } });
})();
