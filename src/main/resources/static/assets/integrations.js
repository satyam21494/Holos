/* Integrations — CRM, tenant-declared tools, and post-call analysis.
 *
 *   PUT/GET/DELETE /crm/connection, POST /crm/sync
 *   POST/GET /custom-tools, DELETE /custom-tools/{name}
 *   GET /post-call-analysis/schemas, /results, /results/{id}/deliveries
 *
 * Twelve endpoints that had no UI. The custom-tool endpoints existed only since this session's
 * earlier slice; the analysis and CRM ones had been unreachable from a browser since they shipped.
 */
(function () {
  "use strict";

  var tenantInput = document.querySelector("#tenant-id");
  if (!tenantInput) return;
  var tenantId = "";

  function api(path, options) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(tenantId) + path,
      Object.assign({ headers: { Accept: "application/json" } }, options || {}))
      .then(function (r) {
        if (r.status === 204) return null;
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
  function send(path, method, body) {
    return api(path, {
      method: method,
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body)
    });
  }
  function esc(v) {
    return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }
  function note(form, kind, message) {
    var el = form.querySelector ? form.querySelector("[data-note]") : form;
    if (!el) return;
    if (!message) { el.hidden = true; return; }
    el.hidden = false;
    el.className = "note is-" + kind;
    el.textContent = message;
  }
  function fieldError(id, message) {
    var el = document.querySelector("#" + id);
    if (!el) return true;
    var wrap = el.closest(".field");
    if (wrap) {
      wrap.classList.toggle("has-error", Boolean(message));
      var slot = wrap.querySelector(".error");
      if (slot) slot.textContent = message || "";
    }
    return !message;
  }
  function when(iso) {
    if (!iso) return "—";
    var d = new Date(iso);
    return d.toLocaleDateString(undefined, { month: "short", day: "numeric" }) + " " +
      d.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
  }
  function empty(body, cols, message, hint) {
    document.querySelector(body).innerHTML =
      '<tr><td colspan="' + cols + '"><div class="empty"><p>' + esc(message) + "</p>" +
      (hint ? '<span class="hint">' + esc(hint) + "</span>" : "") + "</div></td></tr>";
  }

  /* ---------- crm ---------- */

  var crmForm = document.querySelector("#crm-form");

  function loadCrm() {
    return api("/crm/connection")
      .then(function (c) {
        document.querySelector("#crm-state").innerHTML = c && c.enabled
          ? '<div class="note is-ok">Connected to ' + esc(c.provider) +
            ". Call outcomes are written there as they finish.</div>"
          : '<div class="note is-busy">Not connected. Call outcomes stay in Holos only.</div>';
        if (c) {
          document.querySelector("#crmProvider").value = c.provider;
          if (c.apiDomain) document.querySelector("#apiDomain").value = c.apiDomain;
        }
      })
      .catch(function () {
        document.querySelector("#crm-state").innerHTML =
          '<div class="note is-busy">Not connected. Call outcomes stay in Holos only.</div>';
      });
  }

  crmForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var token = document.querySelector("#accessToken").value.trim();
    if (!fieldError("accessToken", token ? null : "Enter the access token.")) {
      note(crmForm, "err", "Enter the access token.");
      return;
    }
    var button = crmForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(crmForm, "busy", "Connecting…");
    send("/crm/connection", "PUT", {
      provider: document.querySelector("#crmProvider").value,
      accessToken: token,
      secondaryCredential: document.querySelector("#secondaryCredential").value.trim() || null,
      apiDomain: document.querySelector("#apiDomain").value.trim() || null
    })
      .then(function () {
        note(crmForm, "ok", "Connected.");
        document.querySelector("#accessToken").value = "";
        document.querySelector("#secondaryCredential").value = "";
        return loadCrm();
      })
      .catch(function (e) { note(crmForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#crm-disconnect").addEventListener("click", function () {
    note(crmForm, "busy", "Disconnecting…");
    send("/crm/connection", "DELETE")
      .then(function () { note(crmForm, "ok", "Disconnected."); return loadCrm(); })
      .catch(function (e) { note(crmForm, "err", e.message); });
  });

  /* ---------- custom tools ---------- */

  var toolForm = document.querySelector("#tool-form");

  function loadTools() {
    return api("/custom-tools")
      .then(function (tools) {
        if (!tools || !tools.length) {
          empty("#tools-body", 5, "No tools yet.",
            "A tool lets the agent fetch or change something in your systems mid-call.");
          return;
        }
        document.querySelector("#tools-body").innerHTML = tools.map(function (t) {
          return "<tr>" +
            "<td>" + esc(t.toolName) + '<br><span class="muted">' + esc(t.description) + "</span></td>" +
            '<td class="mono">' + esc(t.endpointUrl) + "</td>" +
            '<td><span class="chip is-neutral">' + esc(t.authLevel) + "</span></td>" +
            "<td>" + (t.enabled
              ? '<span class="chip is-ok">enabled</span>'
              : '<span class="chip is-neutral">disabled</span>') + "</td>" +
            "<td>" + (t.enabled
              ? '<button type="button" class="btn btn-sm" data-disable-tool="' + esc(t.toolName) + '">Disable</button>'
              : "") + "</td></tr>";
        }).join("");
      })
      .catch(function (e) { empty("#tools-body", 5, e.message); });
  }

  toolForm.addEventListener("submit", function (event) {
    event.preventDefault();
    function v(id) { return document.querySelector("#" + id).value.trim(); }
    var ok = fieldError("toolName", v("toolName") ? null : "Give the tool a name.");
    ok = fieldError("toolDescription", v("toolDescription") ? null : "Say what it does.") && ok;
    ok = fieldError("endpointUrl", v("endpointUrl") ? null : "Enter the endpoint.") && ok;
    if (!ok) { note(toolForm, "err", "Fill in the highlighted fields."); return; }

    var button = toolForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(toolForm, "busy", "Adding…");
    send("/custom-tools", "POST", {
      toolName: v("toolName"),
      description: v("toolDescription"),
      industries: [],
      endpointUrl: v("endpointUrl"),
      requestSchemaJson: "{\"type\":\"object\"}",
      authLevel: v("authLevel"),
      piiClass: v("piiClass"),
      idempotency: v("idempotency"),
      confirmationRequired: v("idempotency") === "NON_IDEMPOTENT",
      timeoutMs: 3000,
      maxAttempts: 2
    })
      .then(function (t) {
        note(toolForm, "ok", "Added " + t.toolName + ".");
        ["toolName", "toolDescription", "endpointUrl"].forEach(function (id) {
          document.querySelector("#" + id).value = "";
        });
        return loadTools();
      })
      .catch(function (e) { note(toolForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#tools-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-disable-tool]");
    if (!b) return;
    b.disabled = true;
    send("/custom-tools/" + encodeURIComponent(b.getAttribute("data-disable-tool")), "DELETE")
      .then(loadTools)
      .catch(function (e) { note(toolForm, "err", e.message); b.disabled = false; });
  });

  /* ---------- post-call analysis ---------- */

  function loadAnalysis() {
    return Promise.all([
      api("/post-call-analysis/schemas").catch(function () { return []; }),
      api("/post-call-analysis/results").catch(function () { return []; })
    ]).then(function (r) {
      var schemas = r[0] || [], results = r[1] || [];

      if (!schemas.length) {
        empty("#schemas-body", 4, "No analysis schemas defined.",
          "A schema names the fields to pull out of a finished call.");
      } else {
        document.querySelector("#schemas-body").innerHTML = schemas.map(function (s) {
          return "<tr><td>" + esc(s.name) + '<br><span class="muted">' + esc(s.description || "") + "</span></td>" +
            "<td>" + ((s.fields || []).map(function (f) {
              return '<span class="chip is-neutral">' + esc(f.name || f) + "</span>";
            }).join(" ") || "—") + "</td>" +
            '<td class="mono">' + esc(s.webhookUrl || "—") + "</td>" +
            "<td>" + (s.enabled
              ? '<span class="chip is-ok">enabled</span>'
              : '<span class="chip is-neutral">disabled</span>') + "</td></tr>";
        }).join("");
      }

      if (!results.length) {
        empty("#analysis-body", 3, "Nothing extracted yet.",
          "Results appear here after calls finish, once a schema is enabled.");
      } else {
        document.querySelector("#analysis-body").innerHTML = results.map(function (x) {
          var fields = x.fieldValues || {};
          var pairs = Object.keys(fields).map(function (k) {
            return '<span class="chip is-neutral">' + esc(k) + ": " + esc(fields[k]) + "</span>";
          }).join(" ");
          return "<tr><td>" + when(x.evaluatedAt) + "</td>" +
            '<td class="mono">' + esc(x.sessionId) + "</td>" +
            "<td>" + (pairs || "—") + "</td></tr>";
        }).join("");
      }
    });
  }

  /* ---------- load ---------- */

  function load(id) {
    tenantId = (id || "").trim();
    if (!tenantId) return;
    try { localStorage.setItem("holos-tenant", tenantId); } catch (e) { /* storage off */ }
    loadCrm(); loadTools(); loadAnalysis();
  }

  document.querySelector("#load-workspace").addEventListener("click", function () { load(tenantInput.value); });
  tenantInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); load(tenantInput.value); }
  });

  var fromQuery = new URLSearchParams(window.location.search).get("tenant");
  var remembered = null;
  try { remembered = localStorage.getItem("holos-tenant"); } catch (e) { /* storage off */ }
  var initial = fromQuery || remembered;
  if (initial) { tenantInput.value = initial; load(initial); }
})();
