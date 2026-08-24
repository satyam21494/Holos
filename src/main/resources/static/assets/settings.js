/* Workspace settings — API keys, people, single sign-on, event notifications.
 *
 *   POST/GET /api-keys        DELETE /api-keys/{id}
 *   PUT/GET/DELETE /roles/{subject}, GET /roles
 *   PUT/GET/DELETE /sso/connection
 *   POST/GET /webhooks        DELETE /webhooks/{id}
 *
 * Twelve endpoints that had no UI. Workspace resolution matches the other console pages.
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
    var el = form.querySelector("[data-note]");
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
    return iso ? new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" }) : "—";
  }
  function empty(body, cols, message) {
    document.querySelector(body).innerHTML =
      '<div class="setup-evidence-empty"><p>' + esc(message) + "</p></div>";
  }
  function evidence(primary, supporting, boundary, state, action) {
    return '<article class="setup-evidence-row">' +
      '<div class="setup-evidence-cell"><strong>' + esc(primary) + "</strong>" +
        (supporting ? "<small>" + esc(supporting) + "</small>" : "") + "</div>" +
      '<div class="setup-evidence-cell setup-evidence-cell--mono"><span>' + esc(boundary || "—") + "</span></div>" +
      '<div class="setup-evidence-cell setup-evidence-cell--status">' + state + "</div>" +
      '<div class="setup-evidence-cell setup-evidence-cell--status">' + (action || "") + "</div>" +
      "</article>";
  }

  /* ---------- api keys ---------- */

  var keyForm = document.querySelector("#key-form");

  function loadKeys() {
    return api("/api-keys")
      .then(function (keys) {
        if (!keys || !keys.length) { empty("#keys-body", 5, "No keys issued yet."); return; }
        document.querySelector("#keys-body").innerHTML = keys.map(function (k) {
          var revoked = Boolean(k.revokedAt);
          var status = revoked
            ? '<span class="chip is-neutral">revoked</span>'
            : '<span class="chip is-ok">active</span>';
          var action = revoked ? "" : '<button type="button" class="btn btn-sm" data-revoke-key="' + k.id + '">Revoke</button>';
          return evidence(k.label || "Unnamed key", "Created " + when(k.createdAt) + " · last used " + (k.lastUsedAt ? when(k.lastUsedAt) : "never"), k.keyPrefix + "...", status, action);
        }).join("");
      })
      .catch(function (e) { empty("#keys-body", 5, e.message); });
  }

  keyForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var button = keyForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(keyForm, "busy", "Issuing…");
    send("/api-keys", "POST", { label: document.querySelector("#keyLabel").value.trim() || null })
      .then(function (issued) {
        note(keyForm, "ok", "Key issued. Copy it now — it is not shown again.");
        document.querySelector("#new-key").textContent = issued.apiKey;
        var reveal = document.querySelector("#key-reveal");
        reveal.hidden = false;
        reveal.classList.remove("is-revealed");
        window.requestAnimationFrame(function () { reveal.classList.add("is-revealed"); });
        document.querySelector("#keyLabel").value = "";
        return loadKeys();
      })
      .catch(function (e) { note(keyForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#keys-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-revoke-key]");
    if (!b) return;
    b.disabled = true;
    send("/api-keys/" + b.getAttribute("data-revoke-key"), "DELETE")
      .then(loadKeys)
      .catch(function (e) { note(keyForm, "err", e.message); b.disabled = false; });
  });

  document.querySelector("#copy-key").addEventListener("click", function () {
    var btn = this, text = document.querySelector("#new-key").textContent || "";
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () {
        btn.textContent = "Copied";
        window.setTimeout(function () { btn.textContent = "Copy key"; }, 1600);
      }, function () { btn.textContent = "Press Ctrl+C"; });
    } else { btn.textContent = "Press Ctrl+C"; }
  });

  /* ---------- people ---------- */

  var roleForm = document.querySelector("#role-form");

  function loadRoles() {
    return api("/roles")
      .then(function (rows) {
        if (!rows || !rows.length) { empty("#roles-body", 4, "Nobody granted access yet."); return; }
        document.querySelector("#roles-body").innerHTML = rows.map(function (r) {
          return evidence(r.subject, "Granted " + when(r.createdAt), r.role,
            '<span class="chip is-ok">can sign in</span>',
            '<button type="button" class="btn btn-sm" data-revoke-role="' + esc(r.subject) + '">Remove</button>');
        }).join("");
      })
      .catch(function (e) { empty("#roles-body", 4, e.message); });
  }

  roleForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var subject = document.querySelector("#subject").value.trim();
    if (!fieldError("subject", subject ? null : "Enter who to grant access to.")) {
      note(roleForm, "err", "Enter who to grant access to.");
      return;
    }
    var button = roleForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(roleForm, "busy", "Granting…");
    send("/roles/" + encodeURIComponent(subject), "PUT", { role: document.querySelector("#role").value })
      .then(function () {
        note(roleForm, "ok", subject + " can now sign in.");
        document.querySelector("#subject").value = "";
        return loadRoles();
      })
      .catch(function (e) { note(roleForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#roles-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-revoke-role]");
    if (!b) return;
    b.disabled = true;
    send("/roles/" + encodeURIComponent(b.getAttribute("data-revoke-role")), "DELETE")
      .then(loadRoles)
      .catch(function (e) { note(roleForm, "err", e.message); b.disabled = false; });
  });

  /* ---------- sso ---------- */

  var ssoForm = document.querySelector("#sso-form");
  var protocol = document.querySelector("#protocol");

  function syncProtocolFields() {
    ssoForm.querySelectorAll("[data-sso]").forEach(function (g) {
      g.hidden = g.getAttribute("data-sso") !== protocol.value;
    });
  }
  protocol.addEventListener("change", syncProtocolFields);
  syncProtocolFields();

  function loadSso() {
    return api("/sso/connection")
      .then(function (c) {
        document.querySelector("#sso-state").innerHTML = c && c.enabled
          ? '<div class="note is-ok">Connected via ' + esc(c.protocol) + ". People can sign in with your identity provider.</div>"
          : '<div class="note is-busy">Not connected. People sign in with Holos accounts.</div>';
        if (c) {
          protocol.value = c.protocol;
          syncProtocolFields();
          if (c.oidcIssuerUri) document.querySelector("#oidcIssuerUri").value = c.oidcIssuerUri;
          if (c.oidcClientId) document.querySelector("#oidcClientId").value = c.oidcClientId;
          if (c.samlAssertingPartyEntityId) document.querySelector("#samlAssertingPartyEntityId").value = c.samlAssertingPartyEntityId;
          if (c.samlAssertingPartySsoUrl) document.querySelector("#samlAssertingPartySsoUrl").value = c.samlAssertingPartySsoUrl;
        }
      })
      // No connection yet is the normal state, not an error.
      .catch(function () {
        document.querySelector("#sso-state").innerHTML =
          '<div class="note is-busy">Not connected. People sign in with Holos accounts.</div>';
      });
  }

  ssoForm.addEventListener("submit", function (event) {
    event.preventDefault();
    function v(id) { var el = document.querySelector("#" + id); return el ? el.value.trim() : ""; }
    var oidc = protocol.value === "OIDC";
    if (oidc && !fieldError("oidcIssuerUri", v("oidcIssuerUri") ? null : "Enter your issuer URL.")) {
      note(ssoForm, "err", "Enter your issuer URL.");
      return;
    }
    var button = ssoForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(ssoForm, "busy", "Saving…");
    send("/sso/connection", "PUT", {
      protocol: protocol.value,
      oidcIssuerUri: oidc ? v("oidcIssuerUri") : null,
      oidcClientId: oidc ? v("oidcClientId") : null,
      oidcClientSecret: oidc ? v("oidcClientSecret") || null : null,
      samlAssertingPartyEntityId: oidc ? null : v("samlAssertingPartyEntityId"),
      samlAssertingPartySsoUrl: oidc ? null : v("samlAssertingPartySsoUrl"),
      samlAssertingPartyCertificatePem: oidc ? null : v("samlAssertingPartyCertificatePem") || null
    })
      .then(function () { note(ssoForm, "ok", "Sign-on saved."); return loadSso(); })
      .catch(function (e) { note(ssoForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#sso-disconnect").addEventListener("click", function () {
    note(ssoForm, "busy", "Disconnecting…");
    send("/sso/connection", "DELETE")
      .then(function () { note(ssoForm, "ok", "Disconnected."); return loadSso(); })
      .catch(function (e) { note(ssoForm, "err", e.message); });
  });

  /* ---------- webhooks ---------- */

  var webhookForm = document.querySelector("#webhook-form");

  function loadWebhooks() {
    return api("/webhooks")
      .then(function (subs) {
        if (!subs || !subs.length) { empty("#webhooks-body", 4, "No notifications configured."); return; }
        document.querySelector("#webhooks-body").innerHTML = subs.map(function (s) {
          var events = ((s.eventTypes && s.eventTypes.length)
              ? s.eventTypes.map(function (t) { return '<span class="chip is-neutral">' + esc(t) + "</span>"; }).join(" ")
              : '<span class="muted">all events</span>');
          // The signing secret is deliberately null here — it is returned once, at creation,
          // and never again. The evidence row names the delivery scope instead of implying a
          // missing secret with a useless table column.
          return evidence("Webhook delivery", "Added " + when(s.createdAt), s.targetUrl,
            '<span class="chip is-ok">signed</span> ' + events,
            '<button type="button" class="btn btn-sm" data-delete-webhook="' + s.id + '">Remove</button>');
        }).join("");
      })
      .catch(function (e) { empty("#webhooks-body", 4, e.message); });
  }

  webhookForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var url = document.querySelector("#targetUrl").value.trim();
    if (!fieldError("targetUrl", url ? null : "Enter the URL to notify.")) {
      note(webhookForm, "err", "Enter the URL to notify.");
      return;
    }
    var button = webhookForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(webhookForm, "busy", "Adding…");
    send("/webhooks", "POST", {
      targetUrl: url,
      eventTypes: document.querySelector("#eventTypes").value.trim()
    })
      .then(function (created) {
        // This is the only time the secret is returned, so say so rather than pointing at a
        // table that will never show it.
        note(webhookForm, "ok", created && created.secret
          ? "Added. Signing secret " + created.secret + " — copy it now, it is not shown again."
          : "Added.");
        document.querySelector("#targetUrl").value = "";
        return loadWebhooks();
      })
      .catch(function (e) { note(webhookForm, "err", e.message); })
      .then(function () { button.disabled = false; });
  });

  document.querySelector("#webhooks-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-delete-webhook]");
    if (!b) return;
    b.disabled = true;
    send("/webhooks/" + b.getAttribute("data-delete-webhook"), "DELETE")
      .then(loadWebhooks)
      .catch(function (e) { note(webhookForm, "err", e.message); b.disabled = false; });
  });

  /* ---------- load ---------- */

  function load(id) {
    tenantId = (id || "").trim();
    if (!tenantId) return;
    try { localStorage.setItem("holos-tenant", tenantId); } catch (e) { /* storage off */ }
    loadKeys(); loadRoles(); loadSso(); loadWebhooks();
  }

  document.querySelector("#load-workspace").addEventListener("click", function () { load(tenantInput.value); });
  tenantInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); load(tenantInput.value); }
  });

  // Session first, then ?tenant=, then the last one used. See holosResolveWorkspace in session.js:
  // a signed-in workspace fixes this bar, a platform account keeps it a picker.
  window.holosResolveWorkspace({ input: tenantInput, load: load });
})();
