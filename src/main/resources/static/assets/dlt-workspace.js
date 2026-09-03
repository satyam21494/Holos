(function () {
  "use strict";
  var ui = window.HolosIntegrationsUI;
  if (!ui) return;
  var api = ui.api, esc = ui.esc, base = "/dlt-workspace";
  var state = { tenant: "", senders: [], templates: [], evidence: [], reminders: [], audit: [], draft: null, generation: 0 };
  function attrs(name, value) { return 'data-dlt-' + name + '="' + esc(value) + '"'; }
  function actions(html) { return '<div class="int-actions">' + html + '</div>'; }
  function action(name, label, icon, id) { return ui.button("dlt-" + name, label, icon, id ? attrs("id", id) : ""); }
  function field(name, label, value, extra) { return '<div class="int-field"><label for="dw-' + name + '">' + esc(label) + '</label><input id="dw-' + name + '" name="' + name + '" value="' + esc(value || "") + '" ' + (extra || "") + '></div>'; }
  function area(name, label, value, extra) { return '<div class="int-field"><label for="dw-' + name + '">' + esc(label) + '</label><textarea id="dw-' + name + '" name="' + name + '" rows="5" ' + (extra || "") + '>' + esc(value || "") + '</textarea></div>'; }
  function select(name, label, value, options, extra) {
    return '<div class="int-field"><label for="dw-' + name + '">' + esc(label) + '</label><select id="dw-' + name + '" name="' + name + '" ' + (extra || "") + '>' + options.map(function (option) {
      var pair = Array.isArray(option) ? option : [option, option]; return '<option value="' + esc(pair[0]) + '"' + (String(pair[0]) === String(value || "") ? " selected" : "") + '>' + esc(pair[1]) + '</option>';
    }).join("") + '</select></div>';
  }
  function footer(label) { return '<div class="int-actions"><button type="button" class="btn" data-dialog-close>Cancel</button><button class="btn btn-primary" type="submit">' + esc(label) + '</button></div>'; }
  function check(name, label) { return '<label class="int-checkbox"><input type="checkbox" name="' + name + '" required>' + esc(label) + '</label>'; }
  function value(form, name) { var element = form.elements.namedItem(name); return element ? element.value.trim() : ""; }
  function csvList(value) { return value.split(",").map(function (x) { return x.trim(); }).filter(Boolean); }
  function current(id) { return state.senders.concat(state.templates).find(function (x) { return x.id === id; }); }
  function parseVariables(text) { var out = [], match, re = /\{([A-Za-z][A-Za-z0-9_]{0,39})}/g; while ((match = re.exec(text))) if (!out.includes(match[1])) out.push(match[1]); return out; }
  function sectionError(id, error) { if (error.name !== "AbortError") document.getElementById(id).innerHTML = ui.empty(error.message); }
  function statusActions(item) {
    var html = action("detail", "Details", "file-search", item.id);
    if (item.status === "DRAFT" || item.status === "REJECTED") html += action("edit", "Edit", "pencil", item.id);
    if (item.status === "DRAFT") html += action("transition", "Submit", "send", item.id);
    if (item.status === "REJECTED") html += action("transition", "Resubmit", "rotate-ccw", item.id);
    if (item.status === "SUBMITTED") html += action("decision", "Decision", "badge-check", item.id);
    return actions(html);
  }
  function renderSenders() {
    var q = document.getElementById("dlt-sender-search").value.toLowerCase(), rows = state.senders.filter(function (x) { return !q || [x.name, x.senderId, x.externalId, x.provider].join(" ").toLowerCase().includes(q); });
    document.getElementById("dlt-sender-count").textContent = rows.length + " sender IDs";
    document.getElementById("dlt-senders-body").innerHTML = ui.table(["Sender ID", "Provider", "DLT id", "Assigned agents", "Status", "Actions"], rows.map(function (x) {
      return ['<strong class="int-mono">' + esc(x.senderId) + '</strong><small>' + esc(x.name) + '</small>', esc(x.provider || "Any configured provider"), esc(x.externalId || "Not issued"), esc((x.agentIds || []).join(", ") || "Unassigned"), ui.status(x.status), statusActions(x)];
    }), "No sender IDs registered."); ui.refreshIcons();
  }
  function renderTemplates() {
    var q = document.getElementById("dlt-template-search").value.toLowerCase(), filter = document.getElementById("dlt-template-status").value;
    var rows = state.templates.filter(function (x) { return (!q || [x.name, x.senderId, x.externalId, x.contentText].join(" ").toLowerCase().includes(q)) && (!filter || x.status === filter); });
    document.getElementById("dlt-template-count").textContent = rows.length + " templates";
    document.getElementById("dlt-templates-body").innerHTML = ui.table(["Template", "Sender", "DLT id", "Variables", "Status", "Actions"], rows.map(function (x) {
      return ['<strong>' + esc(x.name) + '</strong><small>' + esc((x.contentText || "").slice(0, 100)) + '</small>', '<span class="int-mono">' + esc(x.senderId) + '</span>', esc(x.externalId || "Not issued"), esc((x.variables || []).join(", ") || "None"), ui.status(x.status), statusActions(x)];
    }), "No templates registered."); ui.refreshIcons();
  }
  function renderEvidence() {
    document.getElementById("dlt-evidence-body").innerHTML = ui.table(["File", "Step", "Uploaded", "Action"], state.evidence.map(function (x) {
      return ['<strong>' + esc(x.fileName) + '</strong><small>' + esc(x.mediaType + " / " + Math.ceil(x.byteSize / 1024) + " KB") + '</small>', esc(x.stepKey), esc(ui.when(x.uploadedAt)), action("evidence-download", "Download", "download", x.id)];
    }), "No evidence uploaded."); ui.refreshIcons();
  }
  function renderReminders() {
    document.getElementById("dlt-reminders-body").innerHTML = ui.table(["Due", "Step", "Status", "Action"], state.reminders.map(function (x) {
      return [esc(ui.when(x.scheduledFor)), '<strong>' + esc(x.stepKey) + '</strong><small>' + esc(x.note || "") + '</small>', ui.status(x.status), x.status === "PENDING" ? action("reminder-complete", "Complete", "check", x.id) : "-"];
    }), "No approval reminders scheduled."); ui.refreshIcons();
  }
  function renderAudit() {
    document.getElementById("dlt-audit-body").innerHTML = ui.table(["When", "Action", "Resource", "Change", "Actor", "Summary"], state.audit.map(function (x) {
      return [esc(ui.when(x.occurredAt)), esc(x.action.replace(/_/g, " ").toLowerCase()), esc(x.resourceType), esc((x.previousStatus || "-") + " -> " + (x.newStatus || "-")), esc(x.actor || "System"), esc(x.summary)];
    }), "No registration changes recorded."); ui.refreshIcons();
  }
  async function loadAll(tenant) {
    tenant = (tenant || "").trim(); if (!tenant) return;
    var generation = ++state.generation; state.tenant = tenant; ui.setTenant(tenant);
    ["dlt-senders-body", "dlt-templates-body", "dlt-evidence-body", "dlt-reminders-body", "dlt-audit-body"].forEach(function (id) { document.getElementById(id).innerHTML = ui.empty("Loading..."); });
    var calls = [
      api(base + "/resources/SENDER").then(function (x) { if (generation === state.generation) { state.senders = x; renderSenders(); } }).catch(function (e) { sectionError("dlt-senders-body", e); }),
      api(base + "/resources/TEMPLATE").then(function (x) { if (generation === state.generation) { state.templates = x; renderTemplates(); } }).catch(function (e) { sectionError("dlt-templates-body", e); }),
      api(base + "/evidence").then(function (x) { if (generation === state.generation) { state.evidence = x; renderEvidence(); } }).catch(function (e) { sectionError("dlt-evidence-body", e); }),
      api(base + "/reminders").then(function (x) { if (generation === state.generation) { state.reminders = x; renderReminders(); } }).catch(function (e) { sectionError("dlt-reminders-body", e); }),
      api(base + "/audit").then(function (x) { if (generation === state.generation) { state.audit = x; renderAudit(); } }).catch(function (e) { sectionError("dlt-audit-body", e); }),
      api(base + "/draft").then(function (x) { if (generation === state.generation) state.draft = x; })
    ];
    await Promise.all(calls); ui.refreshIcons();
  }
  function selectView(name, focus) {
    document.querySelectorAll("[data-dlt-view]").forEach(function (tab) { var selected = tab.dataset.dltView === name; tab.setAttribute("aria-selected", selected); tab.tabIndex = selected ? 0 : -1; document.getElementById(tab.getAttribute("aria-controls")).hidden = !selected; if (selected && focus) tab.focus(); });
    history.replaceState(null, "", location.pathname + location.search + "#" + name);
  }
  function draft() {
    var current = state.draft || { values: {}, revision: 0 }, v = current.values || {}, timer;
    var html = '<p class="int-muted">Saved server-side as you type. Credentials are never accepted in a registration draft.</p><div class="int-field-grid">' +
      select("dltPlatform", "DLT platform", v.dltPlatform, ["JIO_TRUECONNECT", "AIRTEL_SMARTPING", "VODAFONE_IDEA_DLT", "TANLA_VILPOWER", "OTHER"]) +
      field("companyName", "Registered company", v.companyName, 'maxlength="200"') + field("gstNumber", "GST number", v.gstNumber, 'maxlength="20"') +
      field("panNumber", "PAN number", v.panNumber, 'maxlength="20"') + field("authorizedSignatoryName", "Authorised signatory", v.authorizedSignatoryName, 'maxlength="200"') + '</div><p id="dlt-draft-status" class="int-muted">Revision ' + current.revision + '</p>' + footer("Save and close");
    var dialog = ui.openDialog("Registration draft", html, async function (form) { clearTimeout(timer); await saveDraft(form); return true; });
    var form = dialog.querySelector("form");
    async function saveDraft(form) {
      var values = {}; ["dltPlatform", "companyName", "gstNumber", "panNumber", "authorizedSignatoryName"].forEach(function (name) { values[name] = value(form, name); });
      state.draft = await api(base + "/draft", { values: values, expectedRevision: state.draft ? state.draft.revision : 0 }, "PUT");
      var slot = document.getElementById("dlt-draft-status"); if (slot) slot.textContent = "Saved / revision " + state.draft.revision + " / " + ui.when(state.draft.updatedAt);
    }
    form.addEventListener("input", function () { clearTimeout(timer); timer = setTimeout(function () { saveDraft(form).catch(function (e) { document.getElementById("dlt-draft-status").textContent = e.message; }); }, 700); });
  }
  function importApprovals() {
    var v = state.draft && state.draft.values || {};
    var html = '<p class="int-notice">Import only approvals already issued by your DLT platform. Holos cannot verify or create them.</p><div class="int-field-grid">' +
      select("dltPlatform", "DLT platform", v.dltPlatform, ["JIO_TRUECONNECT", "AIRTEL_SMARTPING", "VODAFONE_IDEA_DLT", "TANLA_VILPOWER", "OTHER"], "required") +
      field("companyName", "Registered company", v.companyName, "required maxlength=200") + field("gstNumber", "GST number", v.gstNumber, "required maxlength=20") +
      field("panNumber", "PAN number", v.panNumber, "required maxlength=20") + field("authorizedSignatoryName", "Authorised signatory", v.authorizedSignatoryName, "required maxlength=200") +
      field("principalEntityId", "Principal Entity id", "", "required maxlength=120") + field("senderId", "Approved sender ID", "", 'required pattern="[A-Za-z0-9]{6}"') +
      field("templateId", "Approved template id", "", "required maxlength=120") + select("provider", "Sending provider", "HOLOS_GATEWAY", ["HOLOS_GATEWAY", "KALEYRA", "EXOTEL"]) +
      field("category", "Template category", "SERVICE_IMPLICIT", "required maxlength=40") + field("agentIds", "Assigned agent IDs", "", 'placeholder="agent-a, agent-b"') + '</div>' +
      area("templateText", "Exact approved text", "", "required maxlength=2000") + '<label class="int-checkbox"><input type="checkbox" name="activate">Activate the imported primary approvals using the platform-managed provider account</label>' +
      check("confirmed", "I confirm these identifiers and exact text were approved by the named DLT platform.") + footer("Import approvals");
    ui.openDialog("Import existing registration", html, async function (form) {
      await api(base + "/import", { dltPlatform: value(form, "dltPlatform"), companyName: value(form, "companyName"), gstNumber: value(form, "gstNumber"), panNumber: value(form, "panNumber"), authorizedSignatoryName: value(form, "authorizedSignatoryName"), principalEntityId: value(form, "principalEntityId"), senderId: value(form, "senderId"), templateId: value(form, "templateId"), templateText: value(form, "templateText"), category: value(form, "category"), provider: value(form, "provider"), agentIds: csvList(value(form, "agentIds")), activate: form.elements.namedItem("activate").checked, confirmed: true });
      ui.flash("Existing approvals imported."); location.reload();
    });
  }
  function editor(type, item) {
    var current = item || {}, senderOptions = state.senders.map(function (x) { return [x.senderId, x.senderId + " / " + x.status]; });
    var html = '<div class="int-field-grid">' + field("name", type === "SENDER" ? "Display name" : "Template name", current.name, "required maxlength=200") +
      (type === "SENDER" ? field("senderId", "Six-character sender ID", current.senderId, 'required pattern="[A-Za-z0-9]{6}" maxlength="6"') : select("senderId", "Sender ID", current.senderId, senderOptions, "required")) +
      field("provider", "Provider mapping", current.provider, 'placeholder="HOLOS_GATEWAY" maxlength="30"') + field("agentIds", "Assigned agent IDs", (current.agentIds || []).join(", "), 'placeholder="agent-a, agent-b"') +
      (type === "TEMPLATE" ? field("category", "DLT category", current.category || "SERVICE_IMPLICIT", "required maxlength=40") : "") + '</div>' +
      (type === "TEMPLATE" ? area("contentText", "Exact message text", current.contentText, 'required maxlength="2000" placeholder="Your code is {otp}"') + '<p class="int-muted">Named variables use {name}. Values are required before a test send.</p>' : "") + footer(item ? "Save changes" : "Create " + type.toLowerCase());
    ui.openDialog(item ? "Edit " + item.name : "New " + type.toLowerCase(), html, async function (form) {
      var body = { name: value(form, "name"), senderId: value(form, "senderId"), provider: value(form, "provider") || null, category: value(form, "category") || null, contentText: value(form, "contentText") || null, variables: type === "TEMPLATE" ? parseVariables(value(form, "contentText")) : [], agentIds: csvList(value(form, "agentIds")), expectedRevision: item ? item.revision : null };
      await api(base + "/resources/" + type + (item ? "/" + encodeURIComponent(item.id) : ""), body, item ? "PUT" : "POST"); ui.flash(type.toLowerCase() + " saved."); await loadAll(state.tenant);
    });
  }
  function transition(item) {
    var actionName = item.status === "DRAFT" ? "SUBMIT" : "RESUBMIT";
    ui.openDialog(actionName === "SUBMIT" ? "Submit for approval" : "Resubmit after rejection", '<p class="int-notice">Complete this action on your DLT platform, then record it here. Holos does not submit to the platform.</p>' + check("confirmed", "I reviewed the current content and am recording the external submission.") + footer(actionName === "SUBMIT" ? "Record submission" : "Record resubmission"), async function () {
      await api(base + "/resources/" + item.resourceType + "/" + encodeURIComponent(item.id) + "/transition", { action: actionName, confirmed: true, expectedRevision: item.revision }); await loadAll(state.tenant);
    });
  }
  function decision(item) {
    var html = '<p class="int-muted">Record the decision exactly as shown on your DLT platform.</p>' + select("decision", "Decision", "APPROVE", [["APPROVE", "Approved"], ["REJECT", "Rejected"]]) + field("externalId", "Approved id", item.externalId, "maxlength=120") + area("rejectionReason", "Rejection reason", "", "maxlength=500") + check("confirmed", "I confirm this is the external platform's decision.") + footer("Record decision");
    ui.openDialog("Record DLT decision", html, async function (form) { await api(base + "/resources/" + item.resourceType + "/" + encodeURIComponent(item.id) + "/transition", { action: value(form, "decision"), externalId: value(form, "externalId") || null, rejectionReason: value(form, "rejectionReason") || null, confirmed: true, expectedRevision: item.revision }); await loadAll(state.tenant); });
  }
  function detail(item) {
    var metadata = Object.assign({}, item); delete metadata.contentText;
    var html = item.contentText ? '<h3>Message text</h3><div class="dlt-template-preview">' + esc(item.contentText) + '</div>' : "";
    html += '<pre>' + esc(JSON.stringify(metadata, null, 2)) + '</pre>'; ui.openDialog(item.name, html);
  }
  function uploadEvidence() {
    var html = select("stepKey", "Registration step", "ENTITY", ["ENTITY", "SENDER", "TEMPLATE", "ACTIVATION"]) + '<div class="int-field"><label for="dw-evidence">PDF, PNG, or JPEG / maximum 2 MB</label><input class="dlt-file-input" id="dw-evidence" name="file" type="file" accept="application/pdf,image/png,image/jpeg" required></div>' + footer("Upload evidence");
    ui.openDialog("Upload approval evidence", html, async function (form) {
      var file = form.elements.namedItem("file").files[0], data = new FormData(); data.append("file", file);
      var response = await fetch("/api/v1/tenants/" + encodeURIComponent(state.tenant) + base + "/evidence?stepKey=" + encodeURIComponent(value(form, "stepKey")), { method: "POST", credentials: "same-origin", body: data });
      var body = await response.json().catch(function () { return null; }); if (!response.ok) throw new Error(body && (body.detail || body.message) || "Evidence upload failed.");
      form.elements.namedItem("file").value = ""; ui.flash("Evidence encrypted and uploaded."); await loadAll(state.tenant);
    });
  }
  async function downloadEvidence(id) {
    var response = await fetch("/api/v1/tenants/" + encodeURIComponent(state.tenant) + base + "/evidence/" + encodeURIComponent(id) + "/content", { credentials: "same-origin" });
    if (!response.ok) { var problem = await response.json().catch(function () { return null; }); throw new Error(problem && (problem.detail || problem.message) || "Evidence download failed."); }
    var blob = await response.blob(), disposition = response.headers.get("Content-Disposition") || "", match = disposition.match(/filename\*?=(?:UTF-8'')?\"?([^\";]+)/i);
    var name = match ? decodeURIComponent(match[1]) : "dlt-evidence", url = URL.createObjectURL(blob), link = document.createElement("a");
    link.href = url; link.download = name; link.click(); setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
  }
  function newReminder() {
    var minimum = new Date(Date.now() + 60000).toISOString().slice(0, 16);
    ui.openDialog("Schedule approval reminder", select("stepKey", "Step", "ENTITY", ["ENTITY", "SENDER", "TEMPLATE", "ACTIVATION"]) + field("scheduledFor", "Remind at", minimum, "type=datetime-local required") + area("note", "Note", "", "maxlength=500") + footer("Schedule"), async function (form) {
      await api(base + "/reminders", { stepKey: value(form, "stepKey"), scheduledFor: new Date(value(form, "scheduledFor")).toISOString(), note: value(form, "note") || null }); await loadAll(state.tenant);
    });
  }
  function testSms() {
    var approved = state.templates.filter(function (x) { return x.status === "APPROVED"; });
    if (!approved.length) { ui.flash("Approve at least one template before preparing a test SMS.", true); return; }
    var options = approved.map(function (x) { return [x.id, x.name + " / " + x.externalId]; });
    var html = field("toPhoneNumber", "Test recipient", "", 'type="tel" required placeholder="+919876543210"') + select("templateId", "Approved template", options[0][0], options, "required") + '<div id="dlt-test-variables"></div>' + footer("Run readiness checks");
    var dialog = ui.openDialog("Prepare controlled test", html, async function (form) {
      var template = current(value(form, "templateId")), variables = {}; (template.variables || []).forEach(function (key) { variables[key] = value(form, "var-" + key); });
      var request = { toPhoneNumber: value(form, "toPhoneNumber"), templateId: template.id, variables: variables };
      var readiness = await api(base + "/readiness", request);
      var checks = '<ul class="dlt-check-list">' + readiness.checks.map(function (x) { return '<li class="' + (x.passed ? "is-pass" : "is-fail") + '">' + ui.icon(x.passed ? "circle-check" : "circle-x") + '<span><strong>' + esc(x.key) + '</strong><br>' + esc(x.message) + '</span></li>'; }).join("") + '</ul>';
      ui.openDialog("Review test SMS", '<div class="dlt-template-preview">' + esc(readiness.preview.renderedText) + '</div><p class="int-muted">' + esc(readiness.preview.encoding + " / " + readiness.preview.characters + " characters / " + readiness.preview.segments + " segment(s)") + '</p>' + checks +
        (readiness.ready ? check("confirmed", "Send this exact message once to the consented test contact.") + footer("Send test SMS") : '<p class="int-notice is-error">Resolve failed checks before sending.</p>'), async function () {
          if (!readiness.ready) return false;
          var delivery = await api(base + "/test-message", Object.assign({ confirmed: true }, request)); ui.detail("Test SMS result", delivery); await loadAll(state.tenant); return false;
        }); return false;
    });
    function variables() { var t = current(dialog.querySelector('[name="templateId"]').value); document.getElementById("dlt-test-variables").innerHTML = (t.variables || []).map(function (key) { return field("var-" + key, key, "", "required maxlength=500"); }).join(""); }
    dialog.querySelector('[name="templateId"]').addEventListener("change", variables); variables();
  }
  function exportAudit() {
    var columns = ["occurredAt", "action", "resourceType", "resourceId", "previousStatus", "newStatus", "actor", "summary"];
    function csv(v) { var s = String(v == null ? "" : v); if (/^[=+@\-\t\r\n]/.test(s)) s = "'" + s; return '"' + s.replace(/"/g, '""') + '"'; }
    var content = [columns.join(",")].concat(state.audit.map(function (row) { return columns.map(function (key) { return csv(row[key]); }).join(","); })).join("\r\n");
    var url = URL.createObjectURL(new Blob([content], { type: "text/csv;charset=utf-8" })), link = document.createElement("a"); link.href = url; link.download = "holos-dlt-audit.csv"; link.click(); setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
  }
  document.querySelector('[role="tablist"]').addEventListener("click", function (event) { var tab = event.target.closest("[data-dlt-view]"); if (tab) selectView(tab.dataset.dltView); });
  document.querySelector('[role="tablist"]').addEventListener("keydown", function (event) { var tabs = Array.from(document.querySelectorAll("[data-dlt-view]")), at = tabs.indexOf(document.activeElement); if (at < 0 || !["ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key)) return; event.preventDefault(); var index = event.key === "Home" ? 0 : event.key === "End" ? tabs.length - 1 : (at + (event.key === "ArrowRight" ? 1 : -1) + tabs.length) % tabs.length; selectView(tabs[index].dataset.dltView, true); });
  document.addEventListener("click", function (event) {
    var target = event.target.closest("[data-dlt-action], [data-action^='dlt-']"); if (!target) return;
    var actionName = target.dataset.dltAction || target.dataset.action;
    var item = current(target.dataset.dltId), handlers = {
      draft: draft, import: importApprovals, "sender-new": function () { editor("SENDER"); }, "template-new": function () { editor("TEMPLATE"); },
      "dlt-detail": function () { detail(item); }, "dlt-edit": function () { editor(item.resourceType, item); }, "dlt-transition": function () { transition(item); }, "dlt-decision": function () { decision(item); },
      "evidence-upload": uploadEvidence, "dlt-evidence-download": function () { return downloadEvidence(target.dataset.dltId); }, "reminder-new": newReminder, test: testSms, "audit-export": exportAudit,
      "dlt-reminder-complete": async function () { await api(base + "/reminders/" + encodeURIComponent(target.dataset.dltId) + "/complete", {}); await loadAll(state.tenant); }
    };
    if (handlers[actionName]) ui.task(target, handlers[actionName]);
  });
  document.getElementById("dlt-sender-search").addEventListener("input", renderSenders);
  document.getElementById("dlt-template-search").addEventListener("input", renderTemplates);
  document.getElementById("dlt-template-status").addEventListener("change", renderTemplates);
  document.getElementById("dlt-refresh").addEventListener("click", function () { ui.task(this, function () { return loadAll(state.tenant); }); });
  window.addEventListener("holos:dlt-workspace", function (event) { ui.task(null, function () { return loadAll(event.detail.tenantId); }); });
  selectView(location.hash.slice(1) || "registration"); ui.refreshIcons();
})();
