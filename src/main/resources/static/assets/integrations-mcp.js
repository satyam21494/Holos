(function () {
  "use strict";
  window.HolosMcpIntegrations = function (ui) {
    var rows = [], epoch = 0, base = "/mcp/connectors", esc = ui.esc;
    var panel = document.createElement("section");
    panel.id = "integration-mcp";
    panel.innerHTML = '<div class="int-section-heading int-catalog-heading"><h2>MCP servers</h2>' + ui.button("mcp-new", "Connect server", "plus") + '</div><div id="mcp-body"></div>';
    document.getElementById("integration-connectors").appendChild(panel);
    function path(id, tail) { return base + "/" + encodeURIComponent(id) + (tail || ""); }
    function action(name, label, icon, id) { return ui.button("mcp-" + name, label, icon, 'data-mcp-id="' + esc(id) + '"'); }
    function field(name, label, value, extra) {
      return '<div class="int-field"><label for="mcp-' + name + '">' + esc(label) + '</label><input name="' + name + '" id="mcp-' + name + '" value="' + esc(value || "") + '" ' + (extra || '') + '></div>';
    }
    function footer(label) { return '<div class="int-actions"><button type="button" class="btn" data-dialog-close>Cancel</button><button class="btn btn-primary" type="submit">' + esc(label) + '</button></div>'; }
    function val(form, name) { return form.elements.namedItem(name).value.trim(); }
    async function load() {
      var version = ++epoch;
      try {
        var result = await ui.api(base);
        if (version !== epoch) return;
        if (!Array.isArray(result)) throw new Error("MCP server list could not be loaded.");
        rows = result;
        document.getElementById("mcp-body").innerHTML = ui.table(["Server", "Status", "Discovered tools", "Last discovery", "Actions"], rows.map(function (r) {
          return ['<strong>' + esc(r.name) + '</strong><small>' + esc(r.endpointUrl) + '</small>', ui.status(r.enabled ? r.lastTestStatus || "Not tested" : "Disabled"), esc(r.toolCount), esc(r.lastTestAt ? ui.when(r.lastTestAt) : "Not recorded"),
            '<div class="int-actions">' + action("edit", "Edit", "settings-2", r.id) + action("discover", "Discover", "refresh-cw", r.id) + action("tools", "Tools", "wrench", r.id) + action("history", "Activity", "history", r.id) + action("remove", "Remove", "unplug", r.id) + '</div>'];
        }), "No MCP servers connected.");
        ui.refreshIcons();
      } catch (e) { if (e.name !== "AbortError" && version === epoch) document.getElementById("mcp-body").innerHTML = ui.empty(e.message); }
    }
    function configure(row) {
      var r = row || {}, tenant = ui.tenant();
      ui.openDialog(r.id ? "Edit MCP server" : "Connect MCP server", field("name", "Server name", r.name, 'required maxlength="80"') + field("endpointUrl", "Streamable HTTP endpoint", r.endpointUrl, 'type="url" required placeholder="https://example.com/mcp"') +
        field("bearerToken", r.credentialConfigured ? "Replace bearer token (leave blank to keep)" : "Bearer token (optional)", "", 'type="password" autocomplete="new-password" maxlength="2000"') +
        (r.credentialConfigured ? '<label class="int-checkbox"><input type="checkbox" name="clearBearerToken">Remove the stored bearer token</label>' : '') +
        '<label class="int-checkbox"><input type="checkbox" name="enabled" ' + (r.enabled !== false ? 'checked' : '') + '>Enabled</label>' +
        '<p class="int-muted">Public HTTPS Streamable HTTP servers. No stdio, legacy SSE endpoints, or automatic graph import.</p>' + footer("Save server"), async function (form) {
          if (tenant !== ui.tenant()) throw new Error("Workspace changed. Reopen the editor.");
          var body = { name: val(form, "name"), endpointUrl: val(form, "endpointUrl"), bearerToken: val(form, "bearerToken") || null, clearBearerToken: Boolean(form.elements.namedItem("clearBearerToken") && form.elements.namedItem("clearBearerToken").checked), enabled: form.elements.namedItem("enabled").checked };
          await ui.api(r.id ? path(r.id) : base, body, r.id ? "PUT" : "POST");
          form.elements.namedItem("bearerToken").value = ""; ui.flash("MCP server saved. Discover tools to check connectivity."); await load();
        });
    }
    function discover(id) {
      var r = rows.find(function (x) { return x.id === id; });
      ui.openDialog("Discover MCP tools", '<p class="int-notice">This initializes a session and lists the tools exposed by ' + esc(r.name) + '. It does not execute a tool.</p>' + footer("Run discovery"), async function () {
        var response = await ui.api(path(id, "/test"), {});
        ui.detail("MCP discovery", response); await load(); return false;
      });
    }
    async function tools(id) {
      var list = await ui.api(path(id, "/tools"));
      var r = rows.find(function (x) { return x.id === id; });
      ui.openDialog(r.name + " tools", ui.table(["Tool", "Description", "Actions"], list.map(function (tool, index) {
        return [esc(tool.title || tool.name), esc(tool.description || "No description"), '<div class="int-actions">' + ui.button("mcp-tool-schema", "Schema", "braces", 'data-mcp-index="' + index + '"') + ui.button("mcp-tool-test", "Test", "play", 'data-mcp-index="' + index + '"') + '</div>'];
      }), "No cached tools. Run discovery first.") + '<p class="int-muted">MCP tools are available for explicit tests here. Graph runtime import is not enabled.</p>');
      var dialog = document.getElementById("integration-dialog");
      dialog.onclick = function (event) {
        var target = event.target.closest("[data-mcp-index]"); if (!target) return;
        var tool = list[Number(target.dataset.mcpIndex)]; if (!tool) return;
        if (target.dataset.action === "mcp-tool-schema") ui.detail(tool.name + " schema", tool);
        if (target.dataset.action === "mcp-tool-test") playground(id, tool);
      };
    }
    function playground(id, tool) {
      var tenant = ui.tenant();
      ui.openDialog("Test " + tool.name, '<div class="int-field"><label for="mcp-arguments">Arguments</label><textarea name="arguments" id="mcp-arguments" class="int-mono" rows="7" required>{}</textarea></div>' +
        '<details><summary>Input schema</summary><pre>' + esc(JSON.stringify(tool.inputSchema, null, 2)) + '</pre></details>' + footer("Review request"), async function (form) {
          if (tenant !== ui.tenant()) throw new Error("Workspace changed. Reopen the test.");
          var args = JSON.parse(val(form, "arguments"));
          if (!args || typeof args !== "object" || Array.isArray(args)) throw new Error("Arguments must be a JSON object.");
          var approval = await ui.api(path(id, "/approvals"), { toolName: tool.name, arguments: args });
          ui.openDialog("Confirm MCP execution", '<p class="int-notice">' + esc(approval.warning) + '</p><h3>' + esc(tool.name) + '</h3><pre>' + esc(JSON.stringify(args, null, 2)) + '</pre>' +
            '<label class="int-checkbox"><input type="checkbox" name="confirmed" required>I authorize this exact request, including any external changes it makes.</label>' + footer("Execute once"), async function () {
              if (tenant !== ui.tenant()) throw new Error("Workspace changed. Request a new approval.");
              var response = await ui.api(path(id, "/call"), { toolName: tool.name, arguments: args, approvalToken: approval.approvalToken, confirmed: true });
              args = {}; approval = null; ui.detail("MCP execution result", response); return false;
            });
          return false;
        });
    }
    async function remove(id) {
      var deps = await ui.api(path(id, "/dependencies"));
      ui.openDialog("Remove MCP server", '<p class="int-notice">Removing this connection prevents future discovery and tool tests. Audit records remain.</p><p class="int-muted">' + esc(deps.referenceCount) + ' graph references</p>' + footer("Remove server"), async function () {
        await ui.api(path(id), undefined, "DELETE"); ui.flash("MCP server removed."); await load();
      });
    }
    document.addEventListener("click", function (event) {
      var target = event.target.closest('[data-action^="mcp-"]'); if (!target) return;
      var id = target.dataset.mcpId, handlers = {
        "mcp-new": function () { return configure(); }, "mcp-edit": function () { return configure(rows.find(function (x) { return x.id === id; })); },
        "mcp-discover": function () { return discover(id); }, "mcp-tools": function () { return tools(id); }, "mcp-remove": function () { return remove(id); },
        "mcp-history": async function () { ui.detail("MCP activity", await ui.api(path(id, "/activity"))); }
      };
      if (handlers[target.dataset.action]) ui.task(target, handlers[target.dataset.action]);
    });
    return { load: load, configure: configure, reset: function () { epoch++; rows = []; document.getElementById("mcp-body").innerHTML = ui.empty("Loading..."); } };
  };
})();
