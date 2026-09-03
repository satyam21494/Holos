/* Tenant-scoped editors. The host owns transport, dialogs, theme, and icon rendering. */
(function () {
  "use strict";

  window.HolosIntegrationEditors = function (ui) {
    var epoch = 0;
    var active = false;
    var ownedDialog = null;
    var dialogEvents = null;
    var pageSize = 10;
    var sections = {
      tools: { panel: "integration-tools", title: "Custom tools", path: "/custom-tools", create: "New tool" },
      credentials: { panel: "integration-credentials", title: "Credential vault", path: "/custom-tools/credentials", create: "New credential" },
      schemas: { panel: "integration-analysis", title: "Analysis schemas", path: "/post-call-analysis/schemas", create: "New schema" },
      results: { panel: "integration-analysis", title: "Analysis results", path: "/post-call-analysis/results" }
    };
    var industries = ["CONSUMER_SERVICES", "FINANCIAL_SERVICES", "HEALTHCARE", "HOTELS", "INSURANCE", "RESTAURANTS", "RETAIL", "TELECOM", "UTILITIES"];
    var esc = ui.esc;

    function text(value) { return esc(value == null ? "" : String(value)); }
    function mono(value) { return '<span class="int-mono">' + text(value || "-") + "</span>"; }
    function notice(message, error) { return '<p class="int-notice" role="' + (error ? "alert" : "status") + '">' + text(message) + "</p>"; }
    function action(name, label, icon, key) {
      return ui.button("ie-" + name, label, icon, key == null ? "" : 'data-ie-key="' + text(key) + '"');
    }
    function field(name, label, value, attrs) {
      return '<label class="int-field"><span>' + text(label) + '</span><input name="' + text(name) + '" value="' + text(value) + '" ' + (attrs || "") + "></label>";
    }
    function area(name, label, value, attrs) {
      return '<label class="int-field"><span>' + text(label) + '</span><textarea name="' + text(name) + '" rows="5" ' + (attrs || "") + ">" + text(value) + "</textarea></label>";
    }
    function select(name, label, value, options, attrs) {
      return '<label class="int-field"><span>' + text(label) + '</span><select name="' + text(name) + '" ' + (attrs || "") + ">" + options.map(function (option) {
        var pair = Array.isArray(option) ? option : [option, option];
        return '<option value="' + text(pair[0]) + '"' + (String(pair[0]) === String(value) ? " selected" : "") + ">" + text(pair[1]) + "</option>";
      }).join("") + "</select></label>";
    }
    function check(name, label, checked, attrs) {
      return '<label class="int-checkbox"><input type="checkbox" name="' + text(name) + '"' + (checked ? " checked" : "") + " " + (attrs || "") + "><span>" + text(label) + "</span></label>";
    }
    function grid(html) { return '<div class="int-field-grid">' + html + "</div>"; }
    function value(form, name) { return form.elements.namedItem(name).value.trim(); }
    function checked(form, name) { return Boolean(form.elements.namedItem(name).checked); }
    function jsonObject(raw, label, optional) {
      if (!raw && optional) return null;
      var parsed;
      try { parsed = JSON.parse(raw); } catch (_) { throw new Error(label + " must be valid JSON."); }
      if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) throw new Error(label + " must be a JSON object.");
      return parsed;
    }
    function pretty(raw, fallback) {
      if (!raw) return fallback || "";
      try { return JSON.stringify(typeof raw === "string" ? JSON.parse(raw) : raw, null, 2); } catch (_) { return String(raw); }
    }
    function assertCurrent(token) {
      if (!active || epoch !== token) {
        var error = new Error("The tenant changed. Reopen this editor.");
        error.name = "AbortError";
        throw error;
      }
    }
    async function request(token, path, body, method) {
      assertCurrent(token);
      var response = await ui.api(path, body, method);
      assertCurrent(token);
      return response;
    }
    function credentialMetadata(item) {
      var result = {};
      ["credentialId", "name", "authType", "headerName", "allowedToolNames", "allowedOrigin", "enabled", "expiresAt", "createdAt", "updatedAt"].forEach(function (key) { result[key] = item[key]; });
      return result;
    }
    function wipe(dialog) {
      if (dialog) dialog.querySelectorAll('input[type="password"]').forEach(function (input) { input.value = ""; });
    }
    function listen(target, type, handler) {
      target.addEventListener(type, handler, { signal: dialogEvents.signal });
    }
    function releaseDialog() {
      wipe(ownedDialog);
      if (dialogEvents) dialogEvents.abort();
      dialogEvents = null;
      ownedDialog = null;
    }
    function dialog(title, html, submit, setup, submitLabel) {
      var token = epoch;
      assertCurrent(token);
      releaseDialog();
      dialogEvents = new AbortController();
      var submitting = false;
      var footer = submit ? '<div class="int-actions">' + action("cancel", "Cancel", "x") + '<button type="submit" class="btn btn-primary">' + ui.icon("save") + " " + text(submitLabel || "Save") + "</button></div>" : "";
      var result = ui.openDialog(title, html + '<div data-ie-error role="alert" hidden></div>' + footer, submit ? async function (form, node) {
        if (submitting) return false;
        submitting = true;
        var errorSlot = form.querySelector("[data-ie-error]");
        if (errorSlot) errorSlot.hidden = true;
        try {
          assertCurrent(token);
          var outcome = await submit(form, node, token);
          assertCurrent(token);
          return outcome;
        } catch (error) {
          if (epoch !== token || !active) return false;
          if (errorSlot) {
            errorSlot.className = "int-notice";
            errorSlot.textContent = error.message || "Request failed. Try again.";
            errorSlot.hidden = false;
            errorSlot.setAttribute("tabindex", "-1");
            errorSlot.focus();
          } else ui.flash(error.message || "Request failed.", true);
          return false;
        } finally { submitting = false; }
      } : undefined);
      var node = result && result.dialog ? result.dialog : result && result.tagName === "DIALOG" ? result : document.querySelector("dialog[open]");
      if (!node) return;
      ownedDialog = node;
      var form = node.querySelector("form");
      listen(node, "close", function () { releaseDialog(); });
      listen(node, "click", function (event) {
        var button = event.target.closest('[data-action="ie-cancel"]');
        if (!button) return;
        event.preventDefault();
        event.stopPropagation();
        wipe(node);
        ui.closeDialog();
      });
      if (setup && form) setup(form, node, token);
      ui.refreshIcons();
    }

    function mount() {
      Object.keys(sections).forEach(function (key) {
        var section = sections[key];
        section.items = [];
        section.query = "";
        section.page = 0;
        section.sequence = 0;
        section.error = "";
        section.ready = false;
        var panel = document.getElementById(section.panel);
        if (!panel) return;
        var root = document.createElement("section");
        root.dataset.ieSection = key;
        root.setAttribute("aria-labelledby", "ie-heading-" + key);
        root.innerHTML = '<div class="int-section-heading"><h2 id="ie-heading-' + key + '">' + text(section.title) + '</h2><div class="int-actions">' + action("refresh", "Refresh " + section.title.toLowerCase(), "refresh-cw", key) + (section.create ? action("new", section.create, "plus", key) : "") + '</div></div><div class="int-toolbar">' + field("search", "Search " + section.title.toLowerCase(), "", 'type="search" data-ie-search="' + key + '" autocomplete="off"') + '</div><div data-ie-content aria-live="polite"></div><nav class="int-toolbar" aria-label="' + text(section.title) + ' pagination"><span data-ie-count class="int-muted" aria-live="polite"></span><div class="int-actions">' + action("previous", "Previous page", "chevron-left", key) + action("next", "Next page", "chevron-right", key) + "</div></nav>";
        panel.appendChild(root);
        section.root = root;
        root.addEventListener("input", function (event) {
          if (!event.target.matches("[data-ie-search]")) return;
          section.query = event.target.value;
          section.page = 0;
          render(key);
        });
        root.addEventListener("click", function (event) {
          var button = event.target.closest('[data-action^="ie-"]');
          if (!button || !root.contains(button)) return;
          event.preventDefault();
          event.stopPropagation();
          if (!active) return;
          if (button.dataset.action === "ie-previous" || button.dataset.action === "ie-next") {
            sections[key].page += button.dataset.action === "ie-next" ? 1 : -1;
            render(key);
            return;
          }
          ui.task(button, function () { return dispatch(button, key); });
        });
      });
    }
    function rows(key, items) {
      return items.map(function (item) {
        if (key === "tools") return ["<strong>" + text(item.toolName) + "</strong><br><span class=\"int-muted\">" + text(item.description) + "</span>", mono(item.endpointUrl), text(item.authLevel), ui.status(item.enabled ? "enabled" : "disabled"), '<div class="int-actions">' + action("detail", "Tool details", "eye", item.toolName) + action("edit", "Edit tool", "pencil", item.toolName) + (item.enabled ? action("test", "Test tool", "play", item.toolName) + action("disable", "Disable tool", "power", item.toolName) : "") + "</div>"];
        if (key === "credentials") return ["<strong>" + text(item.name) + "</strong>", text(item.authType), mono(item.allowedOrigin) + '<br><span class="int-muted">' + text((item.allowedToolNames || []).join(", ")) + "</span>", ui.status(!item.enabled ? "disabled" : item.expiresAt && new Date(item.expiresAt).getTime() <= Date.now() ? "expired" : "enabled"), text(item.expiresAt ? ui.when(item.expiresAt) : "No expiry"), '<div class="int-actions">' + action("detail", "Credential metadata", "eye", item.credentialId) + (item.enabled ? action("edit", "Edit or rotate credential", "key-round", item.credentialId) + action("disable", "Disable credential", "power", item.credentialId) : "") + "</div>"];
        if (key === "schemas") return ["<strong>" + text(item.name) + "</strong><br><span class=\"int-muted\">" + text(item.description) + "</span>", text((item.fields || []).length), mono(item.webhookUrl), ui.status(item.enabled ? "enabled" : "disabled"), '<div class="int-actions">' + action("detail", "Schema details", "eye", item.name) + action("edit", "Edit schema", "pencil", item.name) + "</div>"];
        var schema = sections.schemas.items.find(function (candidate) { return candidate.schemaId === item.schemaId; });
        return [mono(item.resultId), mono(item.sessionId), text(schema ? schema.name : item.schemaId), ui.status(item.validationPassed === true ? "valid" : item.validationPassed === false ? "validation_failed" : "not recorded"), text(ui.when(item.evaluatedAt)), '<div class="int-actions">' + action("detail", "Result details", "eye", item.resultId) + action("deliveries", "Webhook deliveries", "send", item.resultId) + "</div>"];
      });
    }
    function render(key) {
      var section = sections[key];
      if (!section.root) return;
      var content = section.root.querySelector("[data-ie-content]");
      var needle = section.query.toLowerCase().trim();
      var items = section.items.filter(function (item) { return JSON.stringify(item).toLowerCase().includes(needle); });
      var pages = Math.max(1, Math.ceil(items.length / pageSize));
      section.page = Math.min(section.page, pages - 1);
      var headers = {
        tools: ["Tool", "Endpoint", "Customer authentication", "Status", "Actions"],
        credentials: ["Name", "Authentication", "Scope", "Status", "Expires", "Actions"],
        schemas: ["Schema", "Fields", "Webhook", "Status", "Actions"],
        results: ["Result", "Session", "Schema", "Validation", "Evaluated", "Actions"]
      };
      content.setAttribute("aria-busy", String(Boolean(section.loading)));
      if (!active) content.innerHTML = ui.empty("Select a tenant to load " + section.title.toLowerCase() + ".");
      else if (section.loading && !section.ready) content.innerHTML = notice("Loading " + section.title.toLowerCase() + "...");
      else if (section.error) content.innerHTML = notice(section.error, true);
      else content.innerHTML = ui.table(headers[key], rows(key, items.slice(section.page * pageSize, (section.page + 1) * pageSize)), needle ? "No matching " + section.title.toLowerCase() + "." : "No " + section.title.toLowerCase() + " yet.");
      section.root.querySelector("[data-ie-count]").textContent = section.ready && !section.error ? items.length + " total | Page " + (section.page + 1) + " of " + pages : "";
      section.root.querySelector('[data-action="ie-previous"]').disabled = !active || section.page === 0 || !section.ready || Boolean(section.error);
      section.root.querySelector('[data-action="ie-next"]').disabled = !active || section.page >= pages - 1 || !section.ready || Boolean(section.error);
      section.root.querySelectorAll('[data-action="ie-new"], [data-action="ie-refresh"]').forEach(function (button) { button.disabled = !active || Boolean(section.loading); });
      ui.refreshIcons();
    }
    async function reload(key) {
      var section = sections[key];
      var token = epoch;
      var sequence = ++section.sequence;
      section.loading = true;
      section.error = "";
      render(key);
      try {
        var items = await request(token, section.path);
        if (sequence !== section.sequence) return;
        if (!Array.isArray(items)) throw new Error("The server returned an unexpected " + section.title.toLowerCase() + " response.");
        section.items = key === "credentials" ? items.map(credentialMetadata) : items;
        section.ready = true;
      } catch (error) {
        if (token !== epoch || sequence !== section.sequence) return;
        section.items = [];
        section.ready = false;
        section.error = error.message || "Could not load " + section.title.toLowerCase() + ".";
      } finally {
        if (token === epoch && sequence === section.sequence) {
          section.loading = false;
          render(key);
          if (key === "schemas") render("results");
        }
      }
    }
    function find(key, id) {
      var property = { tools: "toolName", credentials: "credentialId", schemas: "name", results: "resultId" }[key];
      var item = sections[key].items.find(function (candidate) { return String(candidate[property]) === id; });
      if (!item) throw new Error("This item is no longer available. Refresh the list.");
      return item;
    }
    async function dispatch(button, key) {
      var verb = button.dataset.action.slice(3);
      var id = button.dataset.ieKey;
      if (verb === "refresh") return reload(key);
      if (verb === "new") return key === "tools" ? toolEditor() : key === "credentials" ? credentialEditor() : schemaEditor();
      var item = find(key, id);
      if (verb === "edit") return key === "tools" ? toolEditor(item) : key === "credentials" ? credentialEditor(item) : schemaEditor(item);
      if (verb === "detail") { releaseDialog(); ui.detail(sections[key].title + " details", item); ownedDialog = document.querySelector("dialog[open]"); return; }
      if (verb === "test") return testTool(item);
      if (verb === "disable") return disableItem(key, item);
      if (verb === "deliveries") return deliveries(item);
    }

    function toolEditor(original) {
      var tool = original || { authLevel: "NONE", piiClass: "NONE", idempotency: "READ_ONLY", timeoutMs: 3000, maxAttempts: 2, industries: [] };
      var saved = original || null;
      var html = grid(field("toolName", "Tool name", tool.toolName, 'required maxlength="100"' + (original ? " readonly" : "")) + field("description", "Description", tool.description, 'required maxlength="500"') + field("endpointUrl", "Endpoint URL", tool.endpointUrl, 'type="url" required maxlength="1000"') + select("authLevel", "Customer authentication", tool.authLevel, ["NONE", "IDENTIFIED", "VERIFIED", "STEP_UP"]) + select("piiClass", "Sensitive data", tool.piiClass, ["NONE", "CONTACT", "FINANCIAL", "HEALTH", "BIOMETRIC"]) + select("idempotency", "Side effects", tool.idempotency, [["READ_ONLY", "Read only"], ["IDEMPOTENT_KEYED", "State changing, deduplicated"], ["NON_IDEMPOTENT", "State changing, not deduplicated"]]) + field("timeoutMs", "Timeout (milliseconds)", tool.timeoutMs, 'type="number" required min="100" max="30000" step="1"') + field("maxAttempts", "Maximum attempts", tool.maxAttempts, 'type="number" required min="1" max="5" step="1"') + check("confirmationRequired", "Require caller confirmation", tool.confirmationRequired) + '<label class="int-field"><span>Credential reference</span><select name="credentialId"><option value="">None</option></select></label>') + '<fieldset><legend>Industries</legend><div class="int-field-grid">' + industries.map(function (industry) { return check("industry", industry.replace(/_/g, " "), (tool.industries || []).includes(industry), 'value="' + industry + '"'); }).join("") + "</div></fieldset>" + grid(area("requestSchemaJson", "Request JSON schema", pretty(tool.requestSchemaJson, '{\n  "type": "object",\n  "properties": {}\n}'), 'required maxlength="8000" class="int-mono" spellcheck="false"') + area("responseSchemaJson", "Response JSON schema (optional)", pretty(tool.responseSchemaJson), 'maxlength="8000" class="int-mono" spellcheck="false"')) + '<div data-ie-tool-notice></div>';
      if (original) html += check("enabled", "Enabled", tool.enabled);
      dialog(original ? "Edit " + tool.toolName : "New custom tool", html, async function (form, node, token) {
        var body = {
          description: value(form, "description"), industries: Array.from(form.querySelectorAll('[name="industry"]:checked')).map(function (input) { return input.value; }),
          endpointUrl: value(form, "endpointUrl"), requestSchemaJson: JSON.stringify(jsonObject(value(form, "requestSchemaJson"), "Request schema")),
          responseSchemaJson: value(form, "responseSchemaJson") ? JSON.stringify(jsonObject(value(form, "responseSchemaJson"), "Response schema", true)) : null,
          authLevel: value(form, "authLevel"), piiClass: value(form, "piiClass"), idempotency: value(form, "idempotency"), confirmationRequired: checked(form, "confirmationRequired"),
          timeoutMs: Number(value(form, "timeoutMs")), maxAttempts: Number(value(form, "maxAttempts")), credentialId: value(form, "credentialId") || null
        };
        if (body.idempotency !== "READ_ONLY" && body.authLevel === "NONE") throw new Error("State-changing tools require customer authentication.");
        if (body.idempotency === "NON_IDEMPOTENT" && !body.confirmationRequired) throw new Error("Non-idempotent tools require caller confirmation.");
        if (original) body.enabled = checked(form, "enabled");
        var name = saved ? saved.toolName : value(form, "toolName");
        if (body.credentialId) {
          var credential = find("credentials", body.credentialId);
          if (!credentialAllowed(credential, name, body.endpointUrl)) throw new Error("The credential is not active or is outside this tool's origin/name scope.");
        }
        if (!saved) {
          var create = Object.assign({ toolName: name }, body);
          delete create.responseSchemaJson;
          delete create.credentialId;
          saved = await request(token, "/custom-tools", create);
          form.elements.namedItem("toolName").readOnly = true;
          form.querySelector("[data-ie-tool-notice]").innerHTML = notice("Tool created. Saving extended settings; a retry will update this tool.");
        }
        body.expectedRevision = saved.revision;
        saved = await request(token, "/custom-tools/" + encodeURIComponent(name), body, "PUT");
        await reload("tools");
        assertCurrent(token);
        ui.flash("Tool saved.");
      }, function (form) {
        function updateCredentials() {
          var input = form.elements.namedItem("credentialId");
          var selected = input.dataset.initialized ? input.value : tool.credentialId || "";
          input.dataset.initialized = "true";
          input.innerHTML = '<option value="">None</option>' + sections.credentials.items.map(function (credential) {
            var allowed = credentialAllowed(credential, value(form, "toolName"), value(form, "endpointUrl"));
            return '<option value="' + text(credential.credentialId) + '"' + (selected === credential.credentialId ? " selected" : "") + (allowed ? "" : " disabled") + ">" + text(credential.name + (allowed ? "" : " (unavailable or out of scope)")) + "</option>";
          }).join("");
          if (selected && !sections.credentials.items.some(function (credential) { return credential.credentialId === selected; })) {
            input.insertAdjacentHTML("beforeend", '<option selected disabled value="' + text(tool.credentialId) + '">Unavailable credential: ' + text(tool.credentialId) + "</option>");
          }
        }
        ["toolName", "endpointUrl"].forEach(function (name) { listen(form.elements.namedItem(name), "input", updateCredentials); });
        updateCredentials();
        if (sections.credentials.error) form.querySelector("[data-ie-tool-notice]").innerHTML = notice("Credential metadata could not be loaded. Refresh the vault before changing a credential reference.", true);
      });
    }
    function credentialAllowed(credential, name, endpoint) {
      if (!credential.enabled || (credential.expiresAt && new Date(credential.expiresAt).getTime() <= Date.now())) return false;
      if (!(credential.allowedToolNames || []).includes(name)) return false;
      try { return new URL(endpoint).origin === new URL(credential.allowedOrigin).origin; } catch (_) { return false; }
    }
    function testTool(tool) {
      var changesState = tool.idempotency !== "READ_ONLY";
      dialog("Test " + tool.toolName, notice("This sends a real request to " + tool.endpointUrl + "." + (changesState ? " It can change data or trigger external actions." : " No simulated response is used.")) + area("params", "Request parameters (JSON)", "{}", 'required class="int-mono" spellcheck="false"') + field("sessionId", "Active session ID" + (tool.authLevel === "NONE" ? " (optional)" : " (required for customer authentication)"), "", 'maxlength="100"' + (tool.authLevel === "NONE" ? "" : " required")) + check("authorized", "I authorize this live request for this tenant.", false, "required") + check("confirmed", changesState ? "I confirm this action and accept any real side effects." : "I confirm sending this real outbound request.", false, "required"), async function (form, node, token) {
        if (!checked(form, "authorized") || !checked(form, "confirmed")) throw new Error("Explicit authorization and confirmation must be selected.");
        var response = await request(token, "/custom-tools/" + encodeURIComponent(tool.toolName) + "/test", { params: jsonObject(value(form, "params"), "Request parameters"), authorized: true, confirmed: true, sessionId: value(form, "sessionId") || null });
        form.elements.namedItem("params").value = "{}";
        releaseDialog();
        ui.detail("Tool test result", response);
        ownedDialog = document.querySelector("dialog[open]");
        return false;
      }, null, "Run live test");
    }

    function credentialEditor(credential) {
      var item = credential || { authType: "BEARER", allowedToolNames: [] };
      var names = Array.from(new Set(sections.tools.items.map(function (tool) { return tool.toolName; }).concat(item.allowedToolNames || []))).sort();
      var scopes = names.map(function (name) { return check("toolScope", name, (item.allowedToolNames || []).includes(name), 'value="' + text(name) + '"'); }).join("");
      var expires = item.expiresAt ? new Date(item.expiresAt) : null;
      var localExpiry = expires && !Number.isNaN(expires.getTime()) ? new Date(expires.getTime() - expires.getTimezoneOffset() * 60000).toISOString().slice(0, 16) : "";
      dialog(credential ? "Edit or rotate " + item.name : "New credential", grid(field("name", "Credential name", item.name, 'required maxlength="200"') + select("authType", "Authentication type", item.authType, [["BEARER", "Bearer token"], ["BASIC", "Basic authentication"], ["HEADER", "Custom header"]]) + field("headerName", "Header name", item.headerName, 'maxlength="100"') + field("allowedOrigin", "Allowed origin", item.allowedOrigin, 'type="url" required placeholder="https://api.example.com"') + field("expiresAt", "Expires at (local time, optional)", localExpiry, 'type="datetime-local"') + field("secret", credential ? "New secret (leave blank to retain current value)" : "Secret", "", 'type="password" autocomplete="new-password" data-ie-secret' + (credential ? "" : " required"))) + '<p class="int-muted" data-ie-secret-label></p><fieldset><legend>Allowed tools</legend><div class="int-field-grid">' + (scopes || '<p class="int-muted">No tools available. Create a tool before assigning its credential.</p>') + "</div></fieldset>" + notice("Secret values are write-only. Basic authentication expects username:password. Submitting clears the entered secret, including when a request fails."), async function (form, node, token) {
        var authType = value(form, "authType");
        var allowed = Array.from(form.querySelectorAll('[name="toolScope"]:checked')).map(function (input) { return input.value; });
        if (!allowed.length) throw new Error("Select at least one allowed tool.");
        var origin;
        try { origin = new URL(value(form, "allowedOrigin")); } catch (_) { throw new Error("Enter a valid allowed origin."); }
        if (origin.protocol !== "https:" || origin.username || origin.password || origin.search || origin.hash || origin.pathname !== "/") throw new Error("Allowed origin must be HTTPS with no credentials, path, query, or fragment.");
        var expiry = value(form, "expiresAt");
        if (expiry && new Date(expiry).getTime() <= Date.now()) throw new Error("Expiry must be in the future.");
        var secretInput = form.elements.namedItem("secret");
        if (!credential && !secretInput.value) throw new Error("Enter a secret.");
        if (credential && authType !== item.authType && !secretInput.value) throw new Error("Enter a new secret when changing the authentication type.");
        if (authType === "HEADER" && !value(form, "headerName")) throw new Error("Enter the authentication header name.");
        if (authType === "BASIC" && secretInput.value && !secretInput.value.includes(":")) throw new Error("Basic authentication expects username:password.");
        var body = { name: value(form, "name"), authType: authType, headerName: authType === "HEADER" ? value(form, "headerName") : null, allowedOrigin: origin.origin, allowedToolNames: allowed, expiresAt: expiry ? new Date(expiry).toISOString() : null };
        if (secretInput.value) body.secret = secretInput.value;
        secretInput.value = "";
        try {
          await request(token, "/custom-tools/credentials" + (credential ? "/" + encodeURIComponent(item.credentialId) : ""), body, credential ? "PUT" : "POST");
        } catch (_) {
          throw new Error("Credential was not saved. Verify the scope and permissions, then re-enter the secret to retry.");
        } finally { delete body.secret; wipe(node); }
        await reload("credentials");
        assertCurrent(token);
        ui.flash("Credential saved. Secret values are not displayed.");
      }, function (form) {
        function typeChanged() {
          var type = value(form, "authType");
          form.elements.namedItem("headerName").disabled = type !== "HEADER";
          form.elements.namedItem("headerName").required = type === "HEADER";
          form.querySelector("[data-ie-secret-label]").textContent = type === "BASIC" ? "Secret format: username:password" : type === "HEADER" ? "Secret is sent as the selected header value." : "Secret is sent as a bearer token.";
        }
        listen(form.elements.namedItem("authType"), "change", typeChanged);
        typeChanged();
      });
    }
    async function disableItem(key, item) {
      var token = epoch;
      var tool = key === "tools";
      var name = tool ? item.toolName : item.name;
      var dependencies = tool ? await request(token, "/custom-tools/" + encodeURIComponent(item.toolName) + "/dependencies") : sections.tools.items.filter(function (candidate) { return candidate.credentialId === item.credentialId; });
      if (!Array.isArray(dependencies)) throw new Error("Could not verify dependencies. Refresh and try again.");
      var html = notice("Disable " + name + "? Existing history is retained. " + (tool ? "Calls can no longer execute this tool." : "Tools using this credential can no longer authenticate."));
      if (dependencies.length) html += ui.table(tool ? ["Agent", "Version", "Node", "Status"] : ["Tool", "Status"], dependencies.map(function (dependency) {
        return tool ? [text(dependency.agentName || dependency.agentId), text(dependency.versionNumber), mono(dependency.nodeId), ui.status(dependency.status)] : [text(dependency.toolName), ui.status(dependency.enabled ? "enabled" : "disabled")];
      }), "No dependencies.");
      html += check("confirm", "I confirm disabling " + name + (dependencies.length ? " and accept the impact on these dependencies." : "."), false, "required");
      dialog("Disable " + name, html, async function (form, node, current) {
        if (!checked(form, "confirm")) throw new Error("Confirm before disabling.");
        await request(current, "/custom-tools/" + (tool ? encodeURIComponent(item.toolName) : "credentials/" + encodeURIComponent(item.credentialId)) + (dependencies.length ? "?confirm=true" : ""), undefined, "DELETE");
        await reload(key);
        assertCurrent(current);
        ui.flash(name + " disabled.");
      }, null, "Disable");
    }

    function schemaField(fieldValue, index) {
      var item = fieldValue || { type: "TEXT", options: [], constraints: {} };
      var limits = item.constraints || {};
      return '<fieldset data-ie-schema-field><legend>Field <span data-ie-field-number>' + (index + 1) + '</span></legend>' + grid(field("key", "Key", item.key, 'required maxlength="100"') + field("label", "Label", item.label, 'required maxlength="500"') + select("type", "Type", item.type || "TEXT", [["TEXT", "Text"], ["BOOLEAN", "Boolean"], ["NUMBER", "Number"], ["SELECTOR", "Selector"]]) + check("required", "Required", item.required)) + '<div data-ie-options>' + area("options", "Options (one per line)", (item.options || []).join("\n")) + '</div><div data-ie-text-limits>' + grid(field("minLength", "Minimum length", limits.minLength, 'type="number" min="0" max="500" step="1"') + field("maxLength", "Maximum length", limits.maxLength, 'type="number" min="0" max="500" step="1"')) + '</div><div data-ie-number-limits>' + grid(field("minimum", "Minimum value", limits.minimum, 'type="number" step="any"') + field("maximum", "Maximum value", limits.maximum, 'type="number" step="any"')) + '</div><div class="int-actions">' + action("field-up", "Move field up", "arrow-up") + action("field-down", "Move field down", "arrow-down") + action("field-remove", "Remove field", "trash-2") + "</div></fieldset>";
    }
    function schemaEditor(schema) {
      var item = schema || { fields: [], enabled: true };
      dialog(schema ? "Edit " + item.name : "New analysis schema", grid(field("name", "Schema name", item.name, 'required maxlength="200"' + (schema ? " readonly" : "")) + field("description", "Description", item.description, 'maxlength="500"') + field("webhookUrl", "Delivery webhook URL (optional)", item.webhookUrl, 'type="url" maxlength="1000"') + (schema ? check("enabled", "Enabled", item.enabled) : "")) + '<div class="int-section-heading"><h3>Extraction fields</h3>' + action("field-add", "Add field", "plus") + '</div><div data-ie-fields>' + (item.fields.length ? item.fields : [{}]).map(schemaField).join("") + "</div>", async function (form, node, token) {
        var keys = new Set();
        var fields = Array.from(form.querySelectorAll("[data-ie-schema-field]")).map(function (fieldNode) {
          function get(name) { return fieldNode.querySelector('[name="' + name + '"]').value.trim(); }
          var key = get("key");
          var label = get("label");
          var type = get("type");
          if (!key || !label) throw new Error("Every field needs a key and label.");
          if (keys.has(key)) throw new Error("Duplicate field key: " + key);
          keys.add(key);
          var options = type === "SELECTOR" ? get("options").split(/\r?\n/).map(function (option) { return option.trim(); }).filter(Boolean) : [];
          if (type === "SELECTOR" && (options.length < 2 || new Set(options).size !== options.length)) throw new Error("Selector " + key + " needs at least two distinct options.");
          var constraints = {};
          (type === "TEXT" ? ["minLength", "maxLength"] : type === "NUMBER" ? ["minimum", "maximum"] : []).forEach(function (name) {
            if (get(name) !== "") constraints[name] = Number(get(name));
          });
          if (constraints.minLength != null && constraints.maxLength != null && constraints.minLength > constraints.maxLength) throw new Error("Minimum length exceeds maximum length for " + key + ".");
          if (constraints.minimum != null && constraints.maximum != null && constraints.minimum > constraints.maximum) throw new Error("Minimum exceeds maximum for " + key + ".");
          return { key: key, label: label, type: type, options: options, required: fieldNode.querySelector('[name="required"]').checked, constraints: constraints };
        });
        if (!fields.length) throw new Error("Add at least one extraction field.");
        if (fields.length > 50 || JSON.stringify({ fields: fields }).length > 8000) throw new Error("Schema exceeds the limit of 50 fields or 8,000 JSON characters.");
        var body = { description: value(form, "description"), fields: fields, webhookUrl: value(form, "webhookUrl") || null };
        if (schema) body.enabled = checked(form, "enabled");
        else body.name = value(form, "name");
        await request(token, "/post-call-analysis/schemas" + (schema ? "/" + encodeURIComponent(item.name) : ""), body, schema ? "PUT" : "POST");
        await reload("schemas");
        assertCurrent(token);
        ui.flash("Analysis schema saved.");
      }, function (form) {
        var container = form.querySelector("[data-ie-fields]");
        function update() {
          var fields = Array.from(container.querySelectorAll("[data-ie-schema-field]"));
          fields.forEach(function (fieldNode, index) {
            fieldNode.querySelector("[data-ie-field-number]").textContent = String(index + 1);
            var type = fieldNode.querySelector('[name="type"]').value;
            [["options", "SELECTOR"], ["text-limits", "TEXT"], ["number-limits", "NUMBER"]].forEach(function (pair) {
              var group = fieldNode.querySelector("[data-ie-" + pair[0] + "]");
              group.hidden = type !== pair[1];
              group.querySelectorAll("input, textarea").forEach(function (input) { input.disabled = group.hidden; });
            });
            fieldNode.querySelector('[data-action="ie-field-up"]').disabled = index === 0;
            fieldNode.querySelector('[data-action="ie-field-down"]').disabled = index === fields.length - 1;
          });
          form.querySelector('[data-action="ie-field-add"]').disabled = fields.length >= 50;
          ui.refreshIcons();
        }
        listen(form, "change", function (event) { if (event.target.name === "type") update(); });
        listen(form, "click", function (event) {
          var button = event.target.closest('[data-action^="ie-field-"]');
          if (!button) return;
          event.preventDefault();
          event.stopPropagation();
          var verb = button.dataset.action;
          var fieldNode = button.closest("[data-ie-schema-field]");
          if (verb === "ie-field-add") { container.insertAdjacentHTML("beforeend", schemaField({}, container.children.length)); container.lastElementChild.querySelector("input").focus(); }
          if (verb === "ie-field-remove") { var next = fieldNode.nextElementSibling || fieldNode.previousElementSibling; fieldNode.remove(); (next ? next.querySelector("input") : form.querySelector('[data-action="ie-field-add"]')).focus(); }
          if (verb === "ie-field-up" && fieldNode.previousElementSibling) container.insertBefore(fieldNode, fieldNode.previousElementSibling);
          if (verb === "ie-field-down" && fieldNode.nextElementSibling) container.insertBefore(fieldNode.nextElementSibling, fieldNode);
          update();
        });
        update();
      });
    }
    async function deliveries(item) {
      var token = epoch;
      var items = await request(token, "/post-call-analysis/results/" + encodeURIComponent(item.resultId) + "/deliveries");
      if (!Array.isArray(items)) throw new Error("The server returned an unexpected delivery response.");
      dialog("Webhook deliveries", ui.table(["Delivery", "Webhook", "Status", "Attempts", "Delivered", "Last error"], items.map(function (delivery) {
        return [mono(delivery.deliveryId), mono(delivery.webhookUrl), ui.status(delivery.status), text(delivery.attempts), text(ui.when(delivery.deliveredAt)), text(delivery.lastError || "-")];
      }), "No delivery attempts for this result."));
    }
    function reset() {
      epoch += 1;
      active = false;
      if (ownedDialog) { wipe(ownedDialog); ui.closeDialog(); }
      releaseDialog();
      Object.keys(sections).forEach(function (key) {
        var section = sections[key];
        section.sequence += 1;
        section.items = [];
        section.query = "";
        section.page = 0;
        section.ready = false;
        section.loading = false;
        section.error = "";
        if (section.root) section.root.querySelector("[data-ie-search]").value = "";
        render(key);
      });
    }
    mount();
    reset();
    return {
      load: async function () {
        active = true;
        await Promise.all(Object.keys(sections).map(reload));
      },
      reset: reset
    };
  };
}());
