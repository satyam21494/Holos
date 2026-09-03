/* India SMS DLT registration.
 *
 * Wraps TenantDltRegistrationController's eight endpoints — the largest single surface the
 * 2026-08-20 frontend audit found with no UI, and a compliance blocker: without DLT approval a
 * tenant cannot legally send commercial SMS in India at all.
 *
 *   POST /dlt-registration                GET  /dlt-registration
 *   POST /dlt-registration/entity/confirm
 *   POST /dlt-registration/sender-id      POST /dlt-registration/sender-id/confirm
 *   POST /dlt-registration/template       POST /dlt-registration/template/confirm
 *   POST /dlt-registration/activate
 *
 * The shape of this page follows the shape of the regulation: every step but the last happens on
 * the tenant's DLT platform, and Holos only records the id that platform issues. Each step is
 * therefore presented as two halves — "do this there", then "record what they gave you" — rather
 * than as a form that pretends Holos is doing the approving.
 */
(function () {
  "use strict";

  var tenantInput = document.querySelector("#tenant-id");
  if (!tenantInput) return;

  var state = { tenantId: "", reg: null };

  // Mirrors DltRegistrationStatus, which is strictly forward.
  var STEPS = [
    { status: "NOT_STARTED", label: "Company details", short: "Company" },
    { status: "ENTITY_SUBMITTED", label: "Principal Entity approval", short: "Entity", external: true },
    { status: "ENTITY_APPROVED", label: "Choose a sender id", short: "Sender id" },
    { status: "SENDER_ID_SUBMITTED", label: "Sender id approval", short: "Approval", external: true },
    { status: "SENDER_ID_APPROVED", label: "Message template", short: "Template" },
    { status: "TEMPLATE_SUBMITTED", label: "Template approval", short: "Approval", external: true },
    { status: "TEMPLATE_APPROVED", label: "Activate sending", short: "Activate" }
  ];

  var PLATFORMS = [
    ["JIO_TRUECONNECT", "Jio TrueConnect"],
    ["AIRTEL_SMARTPING", "Airtel SmartPing"],
    ["VODAFONE_IDEA_DLT", "Vodafone Idea DLT"],
    ["TANLA_VILPOWER", "Tanla Vilpower"],
    ["OTHER", "Another platform"]
  ];

  function platformName(v) {
    var m = PLATFORMS.find(function (p) { return p[0] === v; });
    return m ? m[1] : "your DLT platform";
  }

  function api(path, body) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + "/dlt-registration" + (path || ""),
      body === undefined
        ? { headers: { Accept: "application/json" } }
        : {
            method: "POST",
            headers: { "Content-Type": "application/json", Accept: "application/json" },
            body: JSON.stringify(body)
          })
      .then(function (r) {
        return r.json().catch(function () { return null; }).then(function (b) {
          if (!r.ok) {
            var e = new Error((b && (b.detail || b.message)) || ("Request failed (" + r.status + ")"));
            e.status = r.status;
            throw e;
          }
          return b;
        });
      });
  }

  function esc(v) {
    return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function note(kind, message) {
    var el = document.querySelector("#dlt-note");
    if (!message) { el.hidden = true; return; }
    el.hidden = false;
    el.className = "note is-" + kind;
    el.textContent = message;
  }

  function stepIndex(status) {
    var i = STEPS.findIndex(function (s) { return s.status === status; });
    return i === -1 ? STEPS.length : i; // ACTIVE sits past the last step
  }

  /* ---------- progress ---------- */

  function renderProgress() {
    var status = state.reg ? state.reg.status : "NOT_STARTED";
    var current = stepIndex(status);
    var active = status === "ACTIVE";

    document.querySelector("#dlt-track").innerHTML = STEPS.map(function (s, i) {
      var cls = active || i < current ? "is-done" : (i === current ? "is-current" : "is-todo");
      var stage = active || i < current ? "approved" : (i === current
        ? (s.external ? "waiting on DLT platform" : "waiting on you")
        : "not started");
      return '<li class="dlt-step ' + cls + '" data-stage="' + esc(stage) + '">' +
        '<span class="dlt-dot" aria-hidden="true"></span>' +
        '<span class="dlt-step-label">' + esc(s.short) + "</span>" +
        (s.external ? '<span class="dlt-ext" title="Happens on your DLT platform">external</span>' : "") +
        "</li>";
    }).join("");

    var stateEl = document.querySelector("#dlt-state");
    stateEl.textContent = active ? "Active — SMS enabled" : (state.reg ? esc(status).replace(/_/g, " ").toLowerCase() : "Not started");
    stateEl.className = "dlt-state " + (active ? "is-active" : state.reg ? "is-progress" : "is-idle");

    document.querySelector("#dlt-guidance").textContent =
      state.reg ? state.reg.nextStepGuidance : "Load a workspace to see where its registration stands.";
  }

  /* ---------- step panels ---------- */

  function field(id, label, placeholder, hint) {
    return '<div class="field"><label for="' + id + '">' + esc(label) + "</label>" +
      '<input id="' + id + '" placeholder="' + esc(placeholder || "") + '" autocomplete="off">' +
      (hint ? '<span class="hint">' + esc(hint) + "</span>" : "") +
      '<span class="error" role="alert"></span></div>';
  }

  /* Every external step gets the same two-part shape: what to do on the platform, then the one
     value to bring back. Making that split visible is the honest way to present a workflow whose
     approvals Holos has no control over. */
  function externalStep(title, doThis, recordId, recordLabel, placeholder, action) {
    return '<section class="dlt-card">' +
      '<h2>' + esc(title) + "</h2>" +
      '<div class="dlt-external"><span class="dlt-external-tag">On ' +
        esc(platformName(state.reg && state.reg.dltPlatform)) + "</span><p>" + esc(doThis) + "</p></div>" +
      '<form data-action="' + action + '">' +
        field(recordId, recordLabel, placeholder, "Exactly as issued — this is what your messages are sent under.") +
        '<button class="btn btn-primary" type="submit">Record and continue</button>' +
      "</form></section>";
  }

  function renderPanel() {
    var panel = document.querySelector("#dlt-panel");
    var status = state.reg ? state.reg.status : "NOT_STARTED";
    var r = state.reg || {};

    if (status === "NOT_STARTED") {
      panel.innerHTML = '<section class="dlt-card">' +
        "<h2>Start your registration</h2>" +
        '<p class="dlt-lede">These are the details your DLT platform verifies you by. They must match ' +
          "your GST registration exactly, or the Principal Entity application is rejected.</p>" +
        '<form data-action="start">' +
          '<div class="field"><label for="dltPlatform">DLT platform</label>' +
            '<select id="dltPlatform">' + PLATFORMS.map(function (p) {
              return '<option value="' + p[0] + '">' + p[1] + "</option>";
            }).join("") + "</select>" +
            '<span class="hint">Whichever your telecom relationship is with. Exotel partners with these.</span></div>' +
          field("companyName", "Registered company name", "Torrent Power Ltd", "As on your GST certificate.") +
          field("gstNumber", "GST number", "24AAACT0000A1Z5") +
          field("panNumber", "Company PAN", "AAACT0000A") +
          field("authorizedSignatoryName", "Authorised signatory", "A. Sharma",
            "The person whose Aadhaar/PAN the platform will verify.") +
          '<button class="btn btn-primary" type="submit">Start registration</button>' +
        "</form></section>";
      return;
    }

    if (status === "ENTITY_SUBMITTED") {
      panel.innerHTML = externalStep(
        "Register your company as a Principal Entity",
        "Register '" + (r.companyName || "your company") + "' as a Principal Entity using the GST, PAN and " +
          "signatory details you entered. Approval is typically a few working days.",
        "principalEntityId", "Principal Entity id", "110200001234567890", "entity/confirm");
      return;
    }

    if (status === "ENTITY_APPROVED") {
      panel.innerHTML = '<section class="dlt-card">' +
        "<h2>Choose your sender id</h2>" +
        '<p class="dlt-lede">Six characters, letters and digits. This is what recipients see instead of ' +
          "a phone number — and once approved it cannot be edited, only re-registered.</p>" +
        '<form data-action="sender-id">' +
          field("desiredSenderId", "Desired sender id", "HOLOSX", "Six characters, e.g. TPOWER.") +
          '<button class="btn btn-primary" type="submit">Submit sender id</button>' +
        "</form></section>";
      return;
    }

    if (status === "SENDER_ID_SUBMITTED") {
      panel.innerHTML = externalStep(
        "Register the sender id",
        "Register sender id '" + (r.desiredSenderId || "") + "' under Principal Entity " +
          (r.principalEntityId || "") + ". The platform may approve a different id than you asked for.",
        "approvedSenderId", "Approved sender id", r.desiredSenderId || "HOLOSX", "sender-id/confirm");
      return;
    }

    if (status === "SENDER_ID_APPROVED") {
      panel.innerHTML = '<section class="dlt-card">' +
        "<h2>Register your message template</h2>" +
        '<p class="dlt-lede">The exact text you will send. DLT matches every outgoing message against ' +
          "an approved template — anything that differs is blocked by the operator, not by Holos.</p>" +
        '<form data-action="template">' +
          '<div class="field"><label for="templateText">Template text</label>' +
            '<textarea id="templateText" rows="4" placeholder="Your bill of Rs {#var#} is due on {#var#}. ' +
              'Pay at {#var#} to avoid disconnection."></textarea>' +
            '<span class="hint">Use {#var#} for anything that changes per message.</span>' +
            '<span class="error" role="alert"></span></div>' +
          '<button class="btn btn-primary" type="submit">Submit template</button>' +
        "</form></section>";
      return;
    }

    if (status === "TEMPLATE_SUBMITTED") {
      panel.innerHTML = externalStep(
        "Register the template text",
        "Register this exact template under sender id " + (r.approvedSenderId || "") + ".",
        "dltTemplateId", "DLT template id", "1107100000001234567", "template/confirm");
      return;
    }

    if (status === "TEMPLATE_APPROVED") {
      panel.innerHTML = '<section class="dlt-card">' +
        "<h2>Activate sending</h2>" +
        '<p class="dlt-lede">Everything is approved. Send through the platform\'s shared Exotel account — ' +
          "still billed to you per message — or connect your own Exotel account instead.</p>" +
        '<form data-action="activate">' +
          '<details class="sidebar-details"><summary>Use my own Exotel account</summary>' +
            field("exotelAccountSid", "Account SID", "") +
            field("exotelApiKey", "API key", "") +
            field("exotelApiToken", "API token", "") +
            field("exotelSubdomain", "Subdomain", "api.exotel.com") +
          "</details>" +
          '<button class="btn btn-primary" type="submit">Activate SMS</button>' +
        "</form></section>";
      return;
    }

    // ACTIVE
    panel.innerHTML = '<section class="dlt-card is-active">' +
      "<h2>SMS is live</h2>" +
      '<p class="dlt-lede">Messages send under your own registered sender id. Keep the template ' +
        "registered — sending text that differs from it is blocked by the operator.</p>" +
      '<dl class="dlt-summary">' +
        summaryRow("Platform", platformName(r.dltPlatform)) +
        summaryRow("Company", r.companyName) +
        summaryRow("Principal Entity", r.principalEntityId) +
        summaryRow("Sender id", r.approvedSenderId) +
        summaryRow("Template id", r.dltTemplateId) +
      "</dl></section>";
  }

  function summaryRow(label, value) {
    return "<div><dt>" + esc(label) + '</dt><dd class="mono">' + esc(value || "—") + "</dd></div>";
  }

  /* ---------- submit ---------- */

  document.querySelector("#dlt-panel").addEventListener("submit", function (event) {
    event.preventDefault();
    var form = event.target.closest("form[data-action]");
    if (!form) return;
    var action = form.getAttribute("data-action");

    function value(id) {
      var el = document.querySelector("#" + id);
      return el ? el.value.trim() : "";
    }
    function require(ids) {
      var ok = true;
      ids.forEach(function (id) {
        var el = document.querySelector("#" + id);
        if (!el) return;
        var bad = !el.value.trim();
        var wrap = el.closest(".field");
        if (wrap) {
          wrap.classList.toggle("has-error", bad);
          var slot = wrap.querySelector(".error");
          if (slot) slot.textContent = bad ? "This is required." : "";
        }
        if (bad) ok = false;
      });
      return ok;
    }

    var path, body, needed;
    if (action === "start") {
      needed = ["companyName", "gstNumber", "panNumber", "authorizedSignatoryName"];
      path = "";
      body = {
        dltPlatform: value("dltPlatform"),
        companyName: value("companyName"),
        gstNumber: value("gstNumber"),
        panNumber: value("panNumber"),
        authorizedSignatoryName: value("authorizedSignatoryName")
      };
    } else if (action === "entity/confirm") {
      needed = ["principalEntityId"];
      path = "/entity/confirm";
      body = { principalEntityId: value("principalEntityId") };
    } else if (action === "sender-id") {
      needed = ["desiredSenderId"];
      path = "/sender-id";
      body = { desiredSenderId: value("desiredSenderId") };
    } else if (action === "sender-id/confirm") {
      needed = ["approvedSenderId"];
      path = "/sender-id/confirm";
      body = { approvedSenderId: value("approvedSenderId") };
    } else if (action === "template") {
      needed = ["templateText"];
      path = "/template";
      body = { templateText: value("templateText") };
    } else if (action === "template/confirm") {
      needed = ["dltTemplateId"];
      path = "/template/confirm";
      body = { dltTemplateId: value("dltTemplateId") };
    } else if (action === "activate") {
      needed = [];
      path = "/activate";
      // All-or-nothing: a half-filled Exotel block would activate against the shared account while
      // the operator thinks they supplied their own.
      var sid = value("exotelAccountSid");
      body = sid
        ? {
            provider: "EXOTEL",
            exotelAccountSid: sid,
            exotelApiKey: value("exotelApiKey"),
            exotelApiToken: value("exotelApiToken"),
            exotelSubdomain: value("exotelSubdomain")
          }
        : {};
    } else {
      return;
    }

    if (needed.length && !require(needed)) {
      note("err", "Fill in the highlighted fields.");
      return;
    }

    var button = form.querySelector("button[type=submit]");
    button.disabled = true;
    note("busy", "Saving…");
    api(path, body)
      .then(function (reg) {
        state.reg = reg;
        note("ok", reg.status === "ACTIVE" ? "SMS is now active." : "Saved. " + reg.nextStepGuidance);
        renderProgress();
        renderPanel();
      })
      .catch(function (e) {
        note("err", e.message);
        button.disabled = false;
      });
  });

  /* ---------- load ---------- */

  function load(tenantId) {
    state.tenantId = (tenantId || "").trim();
    if (!state.tenantId) return;
    window.dispatchEvent(new CustomEvent("holos:dlt-workspace", { detail: { tenantId: state.tenantId } }));
    try { localStorage.setItem("holos-tenant", state.tenantId); } catch (e) { /* storage off */ }
    note(null, null);
    api()
      .then(function (reg) { state.reg = reg; })
      // No registration yet is the normal starting state, not an error worth showing.
      .catch(function (e) { if (e.status !== 404) note("err", e.message); state.reg = null; })
      .then(function () { renderProgress(); renderPanel(); });
  }

  document.querySelector("#load-workspace").addEventListener("click", function () { load(tenantInput.value); });
  tenantInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); load(tenantInput.value); }
  });

  renderProgress();
  // Session first, then ?tenant=, then the last one used. See holosResolveWorkspace in session.js:
  // a signed-in workspace fixes this bar, a platform account keeps it a picker.
  window.holosResolveWorkspace({ input: tenantInput, load: load });
})();
