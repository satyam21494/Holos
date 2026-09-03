(function () {
  "use strict";
  var tenant = "", generation = 0, pending = new Set(), returnFocus = null, dialogVersion = 0;
  var dialog = document.getElementById("integration-dialog");
  var form = document.getElementById("integration-dialog-form");
  if (!dialog || !form) return;

  function esc(value) {
    return String(value == null ? "" : value).replace(/[&<>"']/g, function (char) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char];
    });
  }
  function icon(name) { return '<i data-lucide="' + esc(name) + '" aria-hidden="true"></i>'; }
  function refreshIcons() { if (window.lucide) window.lucide.createIcons(); }
  function button(action, label, name, attrs) {
    return '<button type="button" class="btn" data-action="' + esc(action) + '" ' + (attrs || "") + '>' +
      (name ? icon(name) : "") + '<span>' + esc(label) + '</span></button>';
  }
  function empty(message) { return '<p class="int-empty">' + esc(message) + '</p>'; }
  function table(headers, rows, emptyMessage) {
    if (!rows.length) return empty(emptyMessage || "No records found.");
    return '<div class="int-table-wrap" tabindex="0" role="region" aria-label="' + esc(headers.join(", ")) + '"><table class="int-table"><thead><tr>' +
      headers.map(function (h) { return '<th scope="col">' + esc(h) + '</th>'; }).join("") + '</tr></thead><tbody>' +
      rows.map(function (row) { return '<tr>' + row.map(function (cell) { return '<td>' + cell + '</td>'; }).join("") + '</tr>'; }).join("") + '</tbody></table></div>';
  }
  function status(value) {
    var raw = String(value || "Not checked"), normalized = raw.toUpperCase();
    var good = /^(SUCCESS|SUCCEEDED|HEALTHY|CONNECTED|ACTIVE|ENABLED|VALID|OK)$/.test(normalized);
    var bad = /FAIL|ERROR|DENIED|EXPIRED|BLOCKED|REVOKED|REQUIRED/.test(normalized);
    return '<span class="int-status' + (good ? ' is-success' : bad ? ' is-error' : '') + '">' +
      icon(good ? "circle-check" : bad ? "circle-alert" : "circle-dashed") + esc(raw.replace(/_/g, " ").toLowerCase()) + '</span>';
  }
  function when(value) {
    if (!value) return "Not recorded";
    var date = new Date(value);
    return Number.isNaN(date.getTime()) ? "Not recorded" : date.toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });
  }
  function flash(message, isError) {
    var slot = document.getElementById("integration-notice");
    slot.hidden = !message; slot.textContent = message || "";
    slot.className = "int-notice" + (isError ? " is-error" : "");
  }
  function staleError() { var error = new Error("Workspace changed. Reload this view."); error.name = "AbortError"; return error; }
  async function api(path, body, method) {
    if (!tenant) throw new Error("Select a workspace first.");
    if (path.charAt(0) !== "/" || path.indexOf("//") === 0) throw new Error("Invalid API path.");
    var current = generation, controller = new AbortController();
    pending.add(controller);
    var timeout = setTimeout(function () { controller.abort(); }, /\/test|\/sync-jobs|\/discover|\/call/.test(path) ? 180000 : 30000);
    try {
      var response = await fetch("/api/v1/tenants/" + encodeURIComponent(tenant) + path, {
        method: method || (body === undefined ? "GET" : "POST"), credentials: "same-origin", signal: controller.signal,
        headers: body === undefined ? { Accept: "application/json" } : { Accept: "application/json", "Content-Type": "application/json" },
        body: body === undefined ? undefined : JSON.stringify(body)
      });
      if (generation !== current) throw staleError();
      var data = response.status === 204 ? null : await response.json().catch(function () { return null; });
      if (generation !== current) throw staleError();
      if (!response.ok) {
        var message = response.status === 401 ? "Your session expired. Sign in again." :
          response.status === 403 ? "Workspace administrator access is required." :
            data && (data.detail || data.message || data.error) || "Request failed (" + response.status + ").";
        var error = new Error(message); error.status = response.status; throw error;
      }
      if (data && data.preview) throw new Error("This action requires a real signed-in workspace, not preview data.");
      return data;
    } catch (error) {
      if (error.name === "AbortError" && generation === current) throw new Error("The request timed out. Check activity before retrying an action.");
      throw error;
    } finally { clearTimeout(timeout); pending.delete(controller); }
  }
  function closeDialog() {
    dialogVersion++;
    if (dialog.open) dialog.close();
    dialog.onclick = null;
    form.onsubmit = null;
    document.getElementById("integration-dialog-content").replaceChildren();
    if (returnFocus && returnFocus.isConnected) returnFocus.focus();
  }
  function openDialog(title, html, onSubmit) {
    if (!dialog.open) returnFocus = document.activeElement;
    dialog.onclick = null;
    var version = ++dialogVersion;
    delete form.dataset.busy;
    document.getElementById("integration-dialog-title").textContent = title;
    document.getElementById("integration-dialog-content").innerHTML = html;
    var errorSlot = document.getElementById("integration-dialog-error"); errorSlot.hidden = true;
    form.onsubmit = async function (event) {
      event.preventDefault();
      if (!onSubmit || form.dataset.busy === "true" || !form.reportValidity()) return;
      form.dataset.busy = "true"; errorSlot.hidden = true;
      var buttons = Array.from(form.querySelectorAll('button[type="submit"]'));
      buttons.forEach(function (b) { b.disabled = true; });
      try { var result = await onSubmit(form, dialog); if (version === dialogVersion && result !== false) closeDialog(); }
      catch (error) { if (error.name !== "AbortError" && version === dialogVersion) { errorSlot.textContent = error.message; errorSlot.hidden = false; } }
      finally { delete form.dataset.busy; buttons.forEach(function (b) { b.disabled = false; }); refreshIcons(); }
    };
    if (!dialog.open) dialog.showModal();
    dialog.scrollTop = 0;
    refreshIcons();
    var focus = form.querySelector('input:not([type="hidden"]), select, textarea');
    (focus || document.getElementById("integration-dialog-close")).focus();
    return dialog;
  }
  function detail(title, object) {
    return openDialog(title, '<pre>' + esc(JSON.stringify(object, null, 2)) + '</pre>');
  }
  async function task(buttonEl, fn) {
    if (buttonEl) buttonEl.disabled = true;
    try { return await fn(); }
    catch (error) { if (error.name !== "AbortError") flash(error.message, true); }
    finally { if (buttonEl) buttonEl.disabled = false; refreshIcons(); }
  }
  document.getElementById("integration-dialog-close").addEventListener("click", closeDialog);
  dialog.addEventListener("cancel", function (event) { event.preventDefault(); closeDialog(); });
  dialog.addEventListener("click", function (event) { if (event.target.closest("[data-dialog-close]")) closeDialog(); });
  window.HolosIntegrationsUI = {
    api: api, esc: esc, icon: icon, button: button, table: table, status: status, when: when, empty: empty,
    refreshIcons: refreshIcons, openDialog: openDialog, closeDialog: closeDialog, detail: detail, flash: flash, task: task,
    setTenant: function (id) { generation++; pending.forEach(function (controller) { controller.abort(); }); pending.clear(); tenant = id; closeDialog(); flash(""); },
    tenant: function () { return tenant; }
  };
})();
