/* Knowledge base UI.
 *
 * Calls KnowledgeBaseController, which shipped earlier with seven endpoints and no UI at all:
 *   GET  /api/v1/tenants/{t}/knowledge-bases
 *   POST /api/v1/tenants/{t}/knowledge-bases
 *   POST /api/v1/tenants/{t}/knowledge-bases/{id}/ingest/text
 *   POST /api/v1/tenants/{t}/knowledge-bases/{id}/ingest/url
 *   GET  /api/v1/tenants/{t}/knowledge-bases/{id}/search?query=&topK=
 *   POST /api/v1/tenants/{t}/knowledge-bases/{id}/sync-schedule
 *
 * Workspace resolution matches console.js — ?tenant= then localStorage — for the same reason: this
 * app has no tenant browser session yet, so the workspace is an explicit field rather than an
 * invisible assumption. See docs/frontend-gap-analysis.md §4.
 */
(function () {
  "use strict";

  var tenantInput = document.querySelector("#tenant-id");
  if (!tenantInput) return;

  var state = { tenantId: "", bases: [], selectedId: null };

  var rows = document.querySelector("#kb-rows");
  var detail = document.querySelector("#kb-detail");
  var detailName = document.querySelector("#kb-detail-name");
  var results = document.querySelector("#kb-results");
  var searchNote = document.querySelector("#kb-search-note");
  var urlStep = document.querySelector("#kb-ingest-url");

  /* ---------- plumbing ---------- */

  function api(path, options) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + "/knowledge-bases" + path,
      Object.assign({ headers: { Accept: "application/json" } }, options || {}))
      .then(function (response) {
        if (response.status === 204) return null;
        return response.json().catch(function () { return null; }).then(function (body) {
          if (!response.ok) {
            var err = new Error((body && (body.detail || body.message)) || ("Request failed (" + response.status + ")"));
            err.status = response.status;
            throw err;
          }
          return body;
        });
      });
  }

  function note(scope, kind, message) {
    var el = scope.querySelector ? scope.querySelector("[data-note]") : scope;
    if (!el) return;
    if (!message) { el.hidden = true; return; }
    el.hidden = false;
    el.className = "note is-" + kind;
    el.textContent = message;
  }

  function fieldError(form, name, message) {
    var wrap = form.querySelector("#" + name).closest(".field");
    wrap.classList.toggle("has-error", Boolean(message));
    var slot = wrap.querySelector(".error");
    if (slot) slot.textContent = message || "";
    return !message;
  }

  function esc(value) {
    return String(value == null ? "" : value).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function selected() {
    return state.bases.find(function (b) { return b.knowledgeBaseId === state.selectedId; }) || null;
  }

  /* ---------- list ---------- */

  function renderList() {
    if (!state.bases.length) {
      rows.innerHTML =
        '<div class="empty"><p>No knowledge bases yet.</p>' +
        '<span class="hint">Create one, then add the content your agent should answer from.</span></div>';
      return;
    }
    rows.innerHTML = state.bases.map(function (b) {
      var isSel = b.knowledgeBaseId === state.selectedId;
      var synced = b.lastSyncedAt ? "synced" : "empty";
      return '<button type="button" class="row kb-row' + (isSel ? " is-selected" : "") + '"' +
        ' data-kb="' + esc(b.knowledgeBaseId) + '">' +
        "<span>" + esc(b.name) + "</span>" +
        '<span class="tag">' + esc(b.sourceType) + "</span>" +
        '<span class="row-spacer"></span>' +
        '<span class="tag ' + (b.lastSyncedAt ? "is-bound" : "is-unbound") + '">' + synced + "</span>" +
        "</button>";
    }).join("");
  }

  rows.addEventListener("click", function (event) {
    var row = event.target.closest("[data-kb]");
    if (!row) return;
    select(row.getAttribute("data-kb"));
  });

  function select(id) {
    state.selectedId = id;
    var base = selected();
    renderList();
    detail.hidden = !base;
    if (!base) return;
    detailName.textContent = base.name;
    // Scheduled re-fetch only exists for URL sources — text was pasted in, so there is nothing to
    // re-fetch it from. Hiding the whole section is clearer than a control that always errors.
    urlStep.hidden = base.sourceType !== "URL";
    results.innerHTML = "";
    note(searchNote, null, null);
  }

  /* ---------- search: the page's point ---------- */

  function runSearch() {
    var base = selected();
    var query = document.querySelector("#kb-query").value.trim();
    if (!base) return;
    if (!query) { note(searchNote, "err", "Type a question to see what the agent would find."); return; }

    note(searchNote, "busy", "Searching…");
    results.innerHTML = "";
    api("/" + encodeURIComponent(base.knowledgeBaseId) + "/search?query=" +
        encodeURIComponent(query) + "&topK=5")
      .then(function (found) {
        note(searchNote, null, null);
        if (!found || !found.length) {
          results.innerHTML =
            '<div class="empty"><p>Nothing matched.</p>' +
            '<span class="hint">The agent would fall back to its standard reply. Add content covering this question.</span></div>';
          return;
        }
        results.innerHTML = found.map(function (r, i) {
          // The score is the whole point of showing this: a top hit that scores poorly means the
          // agent will technically "find" something and still answer badly.
          var pct = Math.round(r.score * 100);
          return '<div class="kb-result">' +
            '<div class="kb-result-head">' +
              '<span class="kb-rank">' + (i + 1) + "</span>" +
              '<span class="kb-score-bar"><span style="width:' + Math.max(2, pct) + '%"></span></span>' +
              '<span class="kb-score mono">' + pct + "%</span>" +
              (r.chunk.sourceRef ? '<span class="tag">' + esc(r.chunk.sourceRef) + "</span>" : "") +
            "</div>" +
            '<p class="kb-result-text">' + esc(r.chunk.content) + "</p>" +
            "</div>";
        }).join("");
      })
      .catch(function (error) { note(searchNote, "err", error.message); });
  }

  document.querySelector("#kb-search").addEventListener("click", runSearch);
  document.querySelector("#kb-query").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); runSearch(); }
  });

  /* ---------- create ---------- */

  var createForm = document.querySelector("#kb-create-form");
  createForm.addEventListener("submit", function (event) {
    event.preventDefault();
    if (!state.tenantId) { note(createForm, "err", "Load a workspace first."); return; }
    var name = createForm.elements.name.value.trim();
    if (!fieldError(createForm, "kb-name", name ? null : "Give it a name.")) return;

    var button = createForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(createForm, "busy", "Creating…");
    api("", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ name: name, sourceType: createForm.elements.sourceType.value })
    })
      .then(function (created) {
        note(createForm, "ok", "Created " + created.name + ".");
        createForm.elements.name.value = "";
        return refresh().then(function () { select(created.knowledgeBaseId); });
      })
      .catch(function (error) { note(createForm, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  /* ---------- ingest ---------- */

  var textForm = document.querySelector("#kb-text-form");
  textForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var base = selected();
    if (!base) return;
    var text = textForm.elements.text.value.trim();
    if (!fieldError(textForm, "kb-text", text ? null : "Paste the content to add.")) return;

    var button = textForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(textForm, "busy", "Adding…");
    api("/" + encodeURIComponent(base.knowledgeBaseId) + "/ingest/text", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ text: text, sourceRef: textForm.elements.sourceRef.value.trim() || null })
    })
      .then(function (chunks) {
        note(textForm, "ok", "Added — stored as " + (chunks ? chunks.length : 0) + " passage(s).");
        textForm.elements.text.value = "";
        return refresh();
      })
      .catch(function (error) { note(textForm, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  var urlForm = document.querySelector("#kb-url-form");
  urlForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var base = selected();
    if (!base) return;
    var url = urlForm.elements.url.value.trim();
    if (!fieldError(urlForm, "kb-url", url ? null : "Enter the page address to fetch.")) return;

    var button = urlForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(urlForm, "busy", "Fetching the page…");
    api("/" + encodeURIComponent(base.knowledgeBaseId) + "/ingest/url", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ url: url })
    })
      .then(function (chunks) {
        note(urlForm, "ok", "Fetched — stored as " + (chunks ? chunks.length : 0) + " passage(s).");
        return refresh();
      })
      .catch(function (error) { note(urlForm, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  var scheduleForm = document.querySelector("#kb-schedule-form");
  scheduleForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var base = selected();
    if (!base) return;
    var cron = scheduleForm.elements.cronSchedule.value.trim();
    if (!fieldError(scheduleForm, "kb-cron", cron ? null : "Enter a cron schedule.")) return;

    var button = scheduleForm.querySelector("button[type=submit]");
    button.disabled = true;
    note(scheduleForm, "busy", "Saving…");
    api("/" + encodeURIComponent(base.knowledgeBaseId) + "/sync-schedule", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ cronSchedule: cron })
    })
      .then(function () {
        note(scheduleForm, "ok", "Saved. The page will be re-fetched on that schedule.");
        return refresh();
      })
      .catch(function (error) { note(scheduleForm, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  /* ---------- load ---------- */

  function refresh() {
    return api("")
      .then(function (list) { state.bases = list || []; renderList(); })
      .catch(function (error) {
        state.bases = [];
        rows.innerHTML = '<div class="empty"><p>' + esc(error.message) + "</p></div>";
      });
  }

  function load(tenantId) {
    state.tenantId = (tenantId || "").trim();
    if (!state.tenantId) return;
    try { localStorage.setItem("holos-tenant", state.tenantId); } catch (e) { /* storage off */ }
    refresh();
  }

  document.querySelector("#load-workspace").addEventListener("click", function () { load(tenantInput.value); });
  tenantInput.addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(tenantInput.value); }
  });

  var fromQuery = new URLSearchParams(window.location.search).get("tenant");
  var remembered = null;
  try { remembered = localStorage.getItem("holos-tenant"); } catch (e) { /* storage off */ }
  var initial = fromQuery || remembered;
  if (initial) { tenantInput.value = initial; load(initial); }
})();
