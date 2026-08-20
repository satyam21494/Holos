/* Operations console — calls, quality, campaigns, billing.
 *
 * Endpoints, all pre-existing and all previously without any UI:
 *   GET  /calls?status=&page=&size=   GET /calls/{id}/transcript
 *   GET  /qa/portfolio?threshold=     GET /qa/portfolio/flagged?threshold=
 *   GET  /campaigns                   GET /campaigns/{id}/summary
 *   POST /campaigns/{id}/start        POST /campaigns/{id}/pause
 *   GET  /billing/account             GET /billing/invoices
 *   GET  /profile                     GET /{industry}/requests
 *
 * `GET /campaigns` did not exist before this page: CampaignController offered only get-by-id, so
 * no client could discover the ids every other campaign endpoint is addressed by.
 */
(function () {
  "use strict";

  var tenantInput = document.querySelector("#tenant-id");
  if (!tenantInput) return;

  var state = { tenantId: "", callPage: 0, calls: null, flagged: [], campaigns: [], invoices: [], industry: null };

  // Every industry exposes the same three endpoints under its own slug, and a tenant has exactly
  // one industry — so this resolves to one list, not eight tabs of which seven would always be
  // empty. Mirrors IndustryType's own slugs.
  var INDUSTRY_SLUGS = {
    CONSUMER_SERVICES: "consumer-services", FINANCIAL_SERVICES: "financial-services",
    HEALTHCARE: "healthcare", HOTELS: "hotels", INSURANCE: "insurance",
    RESTAURANTS: "restaurants", RETAIL: "retail", TELECOM: "telecom", UTILITIES: "utilities"
  };

  function api(path) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + path,
      { headers: { Accept: "application/json" } })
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

  function post(path) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + path,
      { method: "POST", headers: { Accept: "application/json" } })
      .then(function (r) {
        return r.json().catch(function () { return null; }).then(function (b) {
          if (!r.ok) throw new Error((b && b.detail) || ("Request failed (" + r.status + ")"));
          return b;
        });
      });
  }

  function esc(v) {
    return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function note(id, kind, message) {
    var el = document.querySelector(id);
    if (!el) return;
    if (!message) { el.hidden = true; return; }
    el.hidden = false;
    el.className = "note is-" + kind;
    el.textContent = message;
  }

  function when(iso) {
    if (!iso) return "—";
    var d = new Date(iso);
    return d.toLocaleDateString(undefined, { month: "short", day: "numeric" }) + " " +
      d.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
  }

  function duration(seconds) {
    if (seconds == null) return "—";
    var m = Math.floor(seconds / 60), s = seconds % 60;
    return m + ":" + String(s).padStart(2, "0");
  }

  function money(paise, currency) {
    return (currency || "INR") + " " + (paise / 100).toLocaleString(undefined, { minimumFractionDigits: 2 });
  }

  function skeleton(body, cols) {
    document.querySelector(body).innerHTML =
      '<tr><td colspan="' + cols + '"><span class="skeleton"></span></td></tr>';
  }

  function emptyRow(body, cols, message, hint) {
    document.querySelector(body).innerHTML =
      '<tr><td colspan="' + cols + '"><div class="empty"><p>' + esc(message) + "</p>" +
      (hint ? '<span class="hint">' + esc(hint) + "</span>" : "") + "</div></td></tr>";
  }

  /* ---------- tabs ---------- */

  function showTab(name) {
    document.querySelectorAll(".tab").forEach(function (t) {
      var on = t.getAttribute("data-tab") === name;
      t.classList.toggle("is-active", on);
      t.setAttribute("aria-selected", on ? "true" : "false");
    });
    document.querySelectorAll(".tab-panel").forEach(function (p) {
      var on = p.getAttribute("data-panel") === name;
      p.classList.toggle("is-active", on);
      p.hidden = !on;
    });
  }
  document.querySelectorAll(".tab").forEach(function (t) {
    t.addEventListener("click", function () { showTab(t.getAttribute("data-tab")); });
  });

  /* ---------- attention: the point of the page ---------- */

  function renderAttention() {
    var row = document.querySelector("#attention-row");
    var escalated = state.calls
      ? state.calls.content.filter(function (c) { return c.escalationRequired; }).length
      : 0;
    var unpaid = state.invoices.filter(function (i) { return i.status !== "PAID"; }).length;

    var items = [
      { n: escalated, label: escalated === 1 ? "call escalated" : "calls escalated", tab: "calls", tone: "warn" },
      { n: state.flagged.length, label: "scored below threshold", tab: "quality", tone: "bad" },
      { n: unpaid, label: unpaid === 1 ? "invoice unpaid" : "invoices unpaid", tab: "billing", tone: "warn" }
    ].filter(function (i) { return i.n > 0; });

    if (!items.length) {
      row.innerHTML = '<p class="attention-clear">Nothing needs attention right now.</p>';
      return;
    }
    row.innerHTML = items.map(function (i) {
      return '<button type="button" class="attention-item is-' + i.tone + '" data-goto="' + i.tab + '">' +
        '<span class="attention-n">' + i.n + "</span>" +
        '<span class="attention-label">' + esc(i.label) + "</span></button>";
    }).join("");
  }

  document.querySelector("#attention-row").addEventListener("click", function (event) {
    var btn = event.target.closest("[data-goto]");
    if (btn) showTab(btn.getAttribute("data-goto"));
  });

  /* ---------- calls ---------- */

  function loadCalls() {
    var status = document.querySelector("#call-status").value;
    skeleton("#calls-body", 7);
    note("#calls-note", null, null);
    return api("/calls?page=" + state.callPage + "&size=20" + (status ? "&status=" + status : ""))
      .then(function (page) {
        state.calls = page;
        renderCalls(page);
        renderAttention();
      })
      .catch(function (e) {
        emptyRow("#calls-body", 7, "Could not load calls.");
        note("#calls-note", "err", e.message);
      });
  }

  function renderCalls(page) {
    document.querySelector("#calls-meta").textContent =
      page.totalElements + " call" + (page.totalElements === 1 ? "" : "s");

    if (!page.content.length) {
      emptyRow("#calls-body", 7, "No calls yet.",
        "Calls appear here once a number routes to your agent.");
      document.querySelector("#calls-pager").innerHTML = "";
      return;
    }

    document.querySelector("#calls-body").innerHTML = page.content.map(function (c) {
      var outcome = c.escalationRequired
        ? '<span class="chip is-bad">' + esc(c.escalationReason || "escalated") + "</span>"
        : '<span class="chip is-ok">handled</span>';
      return "<tr>" +
        "<td>" + when(c.startedAt) + "</td>" +
        '<td class="mono">' + esc(c.callerPhoneNumber) + "</td>" +
        "<td>" + esc(c.currentIntent || "—") + "</td>" +
        '<td><span class="chip is-' + (c.status === "ESCALATED" ? "bad" : "neutral") + '">' + esc(c.status) + "</span></td>" +
        '<td class="num mono">' + duration(c.durationSeconds) + "</td>" +
        "<td>" + outcome + "</td>" +
        '<td><button type="button" class="btn btn-sm" data-transcript="' + esc(c.sessionId) + '">Transcript</button></td>' +
        "</tr>";
    }).join("");

    var pager = document.querySelector("#calls-pager");
    pager.innerHTML = page.totalPages > 1
      ? '<button type="button" class="btn btn-sm" data-page="prev"' + (page.page === 0 ? " disabled" : "") + ">Previous</button>" +
        '<span class="pager-meta">Page ' + (page.page + 1) + " of " + page.totalPages + "</span>" +
        '<button type="button" class="btn btn-sm" data-page="next"' + (page.page + 1 >= page.totalPages ? " disabled" : "") + ">Next</button>"
      : "";
  }

  document.querySelector("#calls-pager").addEventListener("click", function (event) {
    var b = event.target.closest("[data-page]");
    if (!b || b.disabled) return;
    state.callPage += b.getAttribute("data-page") === "next" ? 1 : -1;
    loadCalls();
  });

  document.querySelector("#calls-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-transcript]");
    if (!b) return;
    var sessionId = b.getAttribute("data-transcript");
    var panel = document.querySelector("#transcript");
    panel.hidden = false;
    panel.innerHTML = '<span class="skeleton"></span>';
    api("/calls/" + encodeURIComponent(sessionId) + "/transcript")
      .then(function (t) {
        if (!t || !t.entries || !t.entries.length) {
          panel.innerHTML = '<div class="empty"><p>No transcript stored for this call.</p></div>';
          return;
        }
        panel.innerHTML =
          '<div class="transcript-head"><span class="panel-title">Transcript</span>' +
          '<span class="mono">' + esc(sessionId) + "</span>" +
          '<button type="button" class="btn btn-sm" id="close-transcript">Close</button></div>' +
          t.entries.map(function (e) {
            return '<div class="turn is-' + esc((e.speaker || "agent").toLowerCase()) + '">' +
              '<span class="turn-who">' + esc(e.speaker || "—") + "</span>" +
              "<p>" + esc(e.text || e.redactedText || "") + "</p></div>";
          }).join("");
        document.querySelector("#close-transcript").addEventListener("click", function () {
          panel.hidden = true;
        });
      })
      .catch(function (e) {
        panel.innerHTML = '<div class="empty"><p>' + esc(e.message) + "</p></div>";
      });
  });

  document.querySelector("#call-status").addEventListener("change", function () {
    state.callPage = 0;
    loadCalls();
  });

  /* ---------- quality ---------- */

  function loadQuality() {
    var threshold = document.querySelector("#qa-threshold").value || 70;
    skeleton("#qa-body", 4);
    note("#qa-note", null, null);
    return Promise.all([
      api("/qa/portfolio?threshold=" + threshold),
      api("/qa/portfolio/flagged?threshold=" + threshold)
    ])
      .then(function (r) {
        var p = r[0];
        state.flagged = r[1] || [];
        document.querySelector("#qa-metrics").innerHTML =
          metric("Average score", p.averageScore == null ? "—" : Math.round(p.averageScore) + "%") +
          metric("Scored", p.scoredResults + " of " + p.totalResults) +
          metric("Below threshold", String(p.flaggedCount), p.flaggedCount > 0 ? "bad" : "ok");
        renderFlagged();
        renderAttention();
      })
      .catch(function (e) {
        document.querySelector("#qa-metrics").innerHTML = "";
        emptyRow("#qa-body", 4, "Could not load quality scores.");
        note("#qa-note", "err", e.message);
      });
  }

  function renderFlagged() {
    if (!state.flagged.length) {
      emptyRow("#qa-body", 4, "Nothing below the threshold.",
        "Either every scored call passed, or no rubric is running yet.");
      return;
    }
    document.querySelector("#qa-body").innerHTML = state.flagged.map(function (r) {
      var weakest = "—";
      if (r.criterionResults) {
        var lowest = null;
        Object.keys(r.criterionResults).forEach(function (k) {
          var c = r.criterionResults[k];
          var v = typeof c === "object" && c !== null ? c.score : c;
          if (typeof v === "number" && (lowest === null || v < lowest.v)) lowest = { k: k, v: v };
        });
        if (lowest) weakest = lowest.k + " (" + Math.round(lowest.v) + ")";
      }
      var score = r.overallScore == null ? "—" : Math.round(r.overallScore);
      return "<tr>" +
        "<td>" + when(r.evaluatedAt) + "</td>" +
        '<td class="mono">' + esc(r.sessionId) + "</td>" +
        '<td class="num mono"><span class="chip is-bad">' + score + "</span></td>" +
        "<td>" + esc(weakest) + "</td>" +
        "</tr>";
    }).join("");
  }

  document.querySelector("#qa-threshold").addEventListener("change", loadQuality);

  /* ---------- campaigns ---------- */

  function loadCampaigns() {
    skeleton("#campaign-body", 6);
    note("#campaign-note", null, null);
    return api("/campaigns")
      .then(function (list) {
        state.campaigns = list || [];
        if (!state.campaigns.length) {
          emptyRow("#campaign-body", 6, "No campaigns yet.",
            "Campaigns dial a list of numbers with one of your agents.");
          return;
        }
        // Each campaign's conversion numbers come from its own summary endpoint.
        return Promise.all(state.campaigns.map(function (c) {
          return api("/campaigns/" + c.id + "/summary")
            .then(function (s) { return { c: c, s: s }; })
            .catch(function () { return { c: c, s: null }; });
        })).then(renderCampaigns);
      })
      .catch(function (e) {
        emptyRow("#campaign-body", 6, "Could not load campaigns.");
        note("#campaign-note", "err", e.message);
      });
  }

  function renderCampaigns(items) {
    document.querySelector("#campaign-body").innerHTML = items.map(function (i) {
      var s = i.s || {};
      var running = i.c.status === "RUNNING";
      return "<tr>" +
        "<td>" + esc(i.c.name) + "</td>" +
        '<td><span class="chip is-' + (running ? "ok" : "neutral") + '">' + esc(i.c.status) + "</span></td>" +
        '<td class="num mono">' + (s.totalTargets == null ? "—" : s.totalTargets) + "</td>" +
        '<td class="num mono">' + (s.completedTargets == null ? "—" : s.completedTargets) + "</td>" +
        '<td class="num mono">' + (s.convertedTargets == null ? "—" : s.convertedTargets) +
          (s.conversionRate != null ? ' <span class="muted">' + Math.round(s.conversionRate * 100) + "%</span>" : "") + "</td>" +
        '<td><button type="button" class="btn btn-sm" data-campaign="' + i.c.id + '" data-action="' +
          (running ? "pause" : "start") + '">' + (running ? "Pause" : "Start") + "</button></td>" +
        "</tr>";
    }).join("");
  }

  document.querySelector("#campaign-body").addEventListener("click", function (event) {
    var b = event.target.closest("[data-campaign]");
    if (!b) return;
    b.disabled = true;
    note("#campaign-note", "busy", b.getAttribute("data-action") === "start" ? "Starting…" : "Pausing…");
    post("/campaigns/" + b.getAttribute("data-campaign") + "/" + b.getAttribute("data-action"))
      .then(function () { note("#campaign-note", null, null); return loadCampaigns(); })
      .catch(function (e) { note("#campaign-note", "err", e.message); b.disabled = false; });
  });

  /* ---------- industry requests ---------- */

  function loadRequests() {
    skeleton("#requests-body", 5);
    note("#requests-note", null, null);
    // The workspace record is the only place the industry is recorded, so resolve it first.
    // /profile rather than /api/v1/platform/tenants/{id}: that one is platform-gated, so a tenant
    // admin cannot read their own record through it.
    return api("/profile").catch(function () { return null; })
      .then(function (tenant) {
        var slug = tenant && INDUSTRY_SLUGS[tenant.industry];
        state.industry = tenant ? tenant.industry : null;
        if (!slug) {
          emptyRow("#requests-body", 5, "No industry set for this workspace.",
            "Requests are grouped by the industry chosen at signup.");
          return null;
        }
        document.querySelector("#requests-meta").textContent = tenant.industry.replace(/_/g, " ").toLowerCase();
        return api("/" + slug + "/requests");
      })
      .then(function (list) {
        if (list === null) return;
        if (!list.length) {
          emptyRow("#requests-body", 5, "No requests yet.",
            "A request is raised when a caller asks for something your workflows track.");
          return;
        }
        document.querySelector("#requests-body").innerHTML = list.map(function (q) {
          return "<tr>" +
            "<td>" + when(q.createdAt || q.raisedAt) + "</td>" +
            '<td class="mono">' + esc(q.workflowKey) + "</td>" +
            '<td class="mono">' + esc(q.customerReference) + "</td>" +
            "<td>" + esc(q.summary) + "</td>" +
            '<td class="mono">' + esc(q.externalReference || "—") + "</td>" +
            "</tr>";
        }).join("");
      })
      .catch(function (e) {
        emptyRow("#requests-body", 5, "Could not load requests.");
        note("#requests-note", "err", e.message);
      });
  }

  /* ---------- billing ---------- */

  function metric(label, value, tone) {
    return '<div class="metric' + (tone ? " is-" + tone : "") + '">' +
      '<span class="metric-value">' + esc(value) + "</span>" +
      '<span class="metric-label">' + esc(label) + "</span></div>";
  }

  function loadBilling() {
    skeleton("#billing-body", 4);
    note("#billing-note", null, null);
    return Promise.all([
      api("/billing/account").catch(function () { return null; }),
      api("/billing/invoices").catch(function () { return []; })
    ])
      .then(function (r) {
        var acct = r[0];
        state.invoices = r[1] || [];
        var unpaid = state.invoices.filter(function (i) { return i.status !== "PAID"; });
        document.querySelector("#billing-metrics").innerHTML =
          metric("Plan", acct ? acct.plan : "—") +
          metric("Account", acct ? acct.status : "—", acct && acct.status === "ACTIVE" ? "ok" : undefined) +
          metric("Unpaid", String(unpaid.length), unpaid.length ? "warn" : "ok");

        if (!state.invoices.length) {
          emptyRow("#billing-body", 4, "No invoices yet.",
            "An invoice is generated per billing period once usage is recorded.");
        } else {
          document.querySelector("#billing-body").innerHTML = state.invoices.map(function (i) {
            var paid = i.status === "PAID";
            return "<tr>" +
              "<td>" + when(i.periodStart) + " – " + when(i.periodEnd) + "</td>" +
              '<td class="num mono">' + money(i.amountPaise, i.currency) + "</td>" +
              '<td><span class="chip is-' + (paid ? "ok" : "warn") + '">' + esc(i.status) + "</span></td>" +
              "<td>" + (i.razorpayShortUrl
                ? '<a class="btn btn-sm" href="' + esc(i.razorpayShortUrl) + '" target="_blank" rel="noopener">Open</a>'
                : "") + "</td>" +
              "</tr>";
          }).join("");
        }
        renderAttention();
      })
      .catch(function (e) {
        emptyRow("#billing-body", 4, "Could not load billing.");
        note("#billing-note", "err", e.message);
      });
  }

  /* ---------- load ---------- */

  function refresh() {
    if (!state.tenantId) return Promise.resolve();
    return Promise.all([loadCalls(), loadQuality(), loadCampaigns(), loadBilling(), loadRequests()]);
  }

  function load(tenantId) {
    state.tenantId = (tenantId || "").trim();
    if (!state.tenantId) return;
    try { localStorage.setItem("holos-tenant", state.tenantId); } catch (e) { /* storage off */ }
    state.callPage = 0;
    refresh();
  }

  document.querySelector("#load-workspace").addEventListener("click", function () { load(tenantInput.value); });
  document.querySelector("#refresh").addEventListener("click", function () { refresh(); });
  tenantInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); load(tenantInput.value); }
  });

  var fromQuery = new URLSearchParams(window.location.search).get("tenant");
  var remembered = null;
  try { remembered = localStorage.getItem("holos-tenant"); } catch (e) { /* storage off */ }
  var initial = fromQuery || remembered;
  if (initial) { tenantInput.value = initial; load(initial); }
})();
