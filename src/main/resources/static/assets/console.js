/* Tenant console.
 *
 * Calls only endpoints that already exist and are already tenant-scoped:
 *   GET  /api/v1/tenants/{t}/telephony-credentials
 *   PUT  /api/v1/tenants/{t}/telephony-credentials/{provider}
 *   GET  /api/v1/tenants/{t}/phone-numbers          (feature-flagged; may 404)
 *   PUT  /api/v1/tenants/{t}/phone-numbers/{id}/agent
 *   GET  /api/v1/tenants/{t}/agents
 *   GET  /api/v1/tenants/{t}/agents/{a}/versions
 *
 * The workspace id comes from the signed-in session when there is one, then ?tenant=, then the
 * last one used. A workspace sign-in (/signin) carries its tenant on the principal, so the bar in
 * the header becomes read-only and states where the value came from rather than asking for it.
 * A platform account has no single workspace and keeps the picker -- see holosResolveWorkspace.
 */
(function () {
  "use strict";

  var tenantInput = document.querySelector("#tenant-id");
  if (!tenantInput) return;

  var loadBtn = document.querySelector("#load-workspace");
  var verdict = document.querySelector("#call-path-verdict");
  var builderLink = document.querySelector("#open-builder");

  var onboardingSection = document.querySelector("#onboarding-checklist");
  var onboardingProgress = document.querySelector("#onboarding-progress");
  var onboardingStepsEl = document.querySelector("#onboarding-steps");
  var conductorSection = document.querySelector("#conductor-card");
  var conductorForm = document.querySelector("#conductor-form");
  var conductorSubmit = document.querySelector("#conductor-submit");
  var conductorResult = document.querySelector("#conductor-result");
  var conductorResultName = document.querySelector("#conductor-result-name");
  var conductorResultPrompt = document.querySelector("#conductor-result-prompt");
  var conductorResultLink = document.querySelector("#conductor-result-link");

  var state = { tenantId: "", credentials: [], numbers: [], agents: [], productionAgentIds: [] };

  /* ---------- plumbing ---------- */

  function api(path, options) {
    return fetch("/api/v1/tenants/" + encodeURIComponent(state.tenantId) + path,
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

  function setNote(scope, kind, message) {
    var el = scope.querySelector("[data-note]");
    if (!el) return;
    if (!message) { el.hidden = true; return; }
    el.hidden = false;
    el.className = "note is-" + kind;
    el.textContent = message;
  }

  function setStep(id, done, status) {
    var step = document.querySelector(id);
    if (!step) return;
    step.classList.toggle("is-done", Boolean(done));
    var slot = step.querySelector("[data-status]");
    if (slot) slot.textContent = status;
  }

  function setHop(name, value, note, ok) {
    var hop = document.querySelector('[data-hop="' + name + '"]');
    if (!hop) return;
    hop.querySelector("[data-hop-value]").textContent = value;
    hop.querySelector("[data-hop-note]").textContent = note;
    hop.classList.toggle("is-ok", ok === true);
    hop.classList.toggle("is-missing", ok === false);
  }

  function esc(value) {
    return String(value == null ? "" : value).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  /* ---------- carrier ---------- */

  var carrierForm = document.querySelector("#carrier-form");
  var providerSelect = carrierForm.elements.provider;

  // Only show the fields the selected carrier actually uses — Twilio has no API key or subdomain,
  // Exotel has no from-number. Showing all of them at once invites filling in fields that are
  // silently ignored.
  function syncProviderFields() {
    var provider = providerSelect.value;
    carrierForm.querySelectorAll("[data-only]").forEach(function (field) {
      field.hidden = field.getAttribute("data-only") !== provider;
    });
  }
  providerSelect.addEventListener("change", syncProviderFields);
  syncProviderFields();

  function requireField(name, message) {
    var wrap = carrierForm.querySelector('[data-field="' + name + '"]');
    var input = carrierForm.elements[name];
    var bad = !input.value.trim();
    wrap.classList.toggle("has-error", bad);
    var slot = wrap.querySelector(".error");
    if (slot) slot.textContent = bad ? message : "";
    return !bad;
  }

  ["accountSid", "authToken"].forEach(function (name) {
    carrierForm.elements[name].addEventListener("blur", function () {
      requireField(name, "This is required.");
    });
  });

  carrierForm.addEventListener("submit", function (event) {
    event.preventDefault();
    if (!state.tenantId) { setNote(carrierForm, "err", "Load a workspace first."); return; }

    var ok = requireField("accountSid", "Enter the account SID.") &
             requireField("authToken", "Enter the auth token.");
    if (!ok) { setNote(carrierForm, "err", "Fix the highlighted fields, then save."); return; }

    var provider = providerSelect.value;
    var payload = {
      accountSid: carrierForm.elements.accountSid.value.trim(),
      authToken: carrierForm.elements.authToken.value,
      apiKey: carrierForm.elements.apiKey.value.trim() || null,
      fromNumber: carrierForm.elements.fromNumber.value.trim() || null,
      subdomain: carrierForm.elements.subdomain.value.trim() || null,
      smsSenderId: null, smsDltEntityId: null, smsDltTemplateId: null
    };

    var button = carrierForm.querySelector("button[type=submit]");
    button.disabled = true;
    setNote(carrierForm, "busy", "Saving your " + provider + " credentials…");

    api("/telephony-credentials/" + provider, {
      method: "PUT",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify(payload)
    })
      .then(function () {
        setNote(carrierForm, "ok", provider + " connected. Calls now use your account.");
        carrierForm.elements.authToken.value = "";
        return refresh();
      })
      .catch(function (error) { setNote(carrierForm, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  /* ---------- numbers ---------- */

  var numbersStep = document.querySelector("#step-numbers");
  var numberRows = document.querySelector("#number-rows");

  function renderNumbers() {
    if (!state.numbers.length) {
      numberRows.innerHTML =
        '<div class="empty"><p>No numbers in this workspace yet.</p>' +
        '<p class="hint">Numbers are provisioned through your carrier, then bound to an agent here.</p></div>';
      return;
    }

    var options = state.agents.map(function (a) {
      return '<option value="' + esc(a.agentId) + '">' + esc(a.name) + "</option>";
    }).join("");

    numberRows.innerHTML = state.numbers.map(function (n) {
      var bound = Boolean(n.agentId);
      return '<div class="row" data-number-id="' + esc(n.id) + '">' +
        '<span class="row-mono">' + esc(n.phoneNumber) + "</span>" +
        '<span class="tag">' + esc(n.provider) + "</span>" +
        '<span class="tag ' + (bound ? "is-bound" : "is-unbound") + '">' +
          (bound ? "agent bound" : "no agent") + "</span>" +
        '<span class="row-spacer"></span>' +
        '<label class="sr-only" for="bind-' + esc(n.id) + '">Agent for ' + esc(n.phoneNumber) + "</label>" +
        '<select id="bind-' + esc(n.id) + '" data-bind>' +
          '<option value="">— choose an agent —</option>' + options +
        "</select>" +
        '<button class="btn" type="button" data-bind-save>Bind</button>' +
        "</div>";
    }).join("");

    state.numbers.forEach(function (n) {
      if (!n.agentId) return;
      var select = numberRows.querySelector('[data-number-id="' + n.id + '"] [data-bind]');
      if (select) select.value = n.agentId;
    });
  }

  numberRows.addEventListener("click", function (event) {
    var button = event.target.closest("[data-bind-save]");
    if (!button) return;
    var row = button.closest("[data-number-id]");
    var numberId = row.getAttribute("data-number-id");
    var agentId = row.querySelector("[data-bind]").value;
    if (!agentId) { setNote(numbersStep, "err", "Choose an agent to bind to this number."); return; }

    button.disabled = true;
    setNote(numbersStep, "busy", "Binding…");
    api("/phone-numbers/" + encodeURIComponent(numberId) + "/agent", {
      method: "PUT",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ agentId: agentId })
    })
      .then(function () {
        setNote(numbersStep, "ok", "Bound. Calls to this number now reach that agent.");
        return refresh();
      })
      .catch(function (error) { setNote(numbersStep, "err", error.message); })
      .then(function () { button.disabled = false; });
  });

  /* ---------- agents ---------- */

  var agentStep = document.querySelector("#step-agent");
  var agentRows = document.querySelector("#agent-rows");

  function renderAgents() {
    if (!state.agents.length) {
      agentRows.innerHTML =
        '<div class="empty"><p>No agents yet.</p>' +
        "<p class=\"hint\">Open the builder to create one and lay out its conversation flow.</p></div>";
      return;
    }
    agentRows.innerHTML = state.agents.map(function (a) {
      var live = state.productionAgentIds.indexOf(a.agentId) !== -1;
      return '<div class="row">' +
        "<span>" + esc(a.name) + "</span>" +
        '<span class="row-mono">' + esc(a.agentId) + "</span>" +
        '<span class="row-spacer"></span>' +
        '<span class="tag ' + (live ? "is-bound" : "is-unbound") + '">' +
          (live ? "production" : "no production version") + "</span>" +
        "</div>";
    }).join("");
  }

  /* ---------- call path ---------- */

  function renderCallPath() {
    var number = state.numbers.find(function (n) { return n.agentId; }) || state.numbers[0] || null;
    var connectedCarrier = state.credentials.filter(function (c) { return c.enabled; })[0] || null;
    var boundAgent = number && number.agentId
      ? state.agents.find(function (a) { return a.agentId === number.agentId; })
      : null;
    var hasProduction = boundAgent && state.productionAgentIds.indexOf(boundAgent.agentId) !== -1;

    setHop("number",
      number ? number.phoneNumber : "Not provisioned",
      number ? "The number a customer dials" : "Provision one through your carrier",
      Boolean(number));

    setHop("carrier",
      connectedCarrier ? connectedCarrier.provider : "Platform shared account",
      connectedCarrier ? "Your own account" : "Connect your account to bill usage to you",
      Boolean(connectedCarrier));

    setHop("agent",
      boundAgent ? boundAgent.name : "None bound",
      boundAgent ? "Answers this number" : "Calls fall back to the default script",
      Boolean(boundAgent));

    setHop("version",
      hasProduction ? "Production" : "Not promoted",
      hasProduction ? "Serving live calls" : "Promote a version to go live",
      Boolean(hasProduction));

    var live = Boolean(number && boundAgent && hasProduction);
    verdict.className = "call-path-verdict " + (live ? "is-live" : "is-blocked");
    verdict.textContent = live
      ? "Answering calls"
      : (number ? "Not answering yet" : "Nothing provisioned yet");

    setStep("#step-carrier", Boolean(connectedCarrier),
      connectedCarrier ? connectedCarrier.provider + " connected" : "Using shared test account");
    setStep("#step-numbers", Boolean(boundAgent),
      state.numbers.length
        ? (boundAgent ? "Bound" : state.numbers.length + " number(s), none bound")
        : "No numbers");
    setStep("#step-agent", Boolean(hasProduction),
      state.agents.length
        ? (hasProduction ? "Production version live" : state.agents.length + " agent(s), none promoted")
        : "No agents");
  }

  /* ---------- load ---------- */

  function loadNumbers() {
    return api("/phone-numbers")
      .then(function (list) { state.numbers = list || []; setNote(numbersStep, null); })
      .catch(function (error) {
        state.numbers = [];
        // The provisioning controller is @ConditionalOnProperty — absent unless
        // agent.telephony-provisioning.enabled=true. Say so plainly rather than showing a
        // generic failure the reader cannot act on.
        if (error.status === 404) {
          setNote(numbersStep, "busy",
            "Number provisioning is turned off in this environment. Set agent.telephony-provisioning.enabled=true to manage numbers here.");
        } else {
          setNote(numbersStep, "err", error.message);
        }
      });
  }

  function loadAgents() {
    return api("/agents")
      .then(function (list) {
        state.agents = list || [];
        return Promise.all(state.agents.map(function (a) {
          return api("/agents/" + encodeURIComponent(a.agentId) + "/versions")
            .then(function (versions) {
              var live = (versions || []).some(function (v) { return v.status === "PRODUCTION"; });
              return live ? a.agentId : null;
            })
            .catch(function () { return null; });
        }));
      })
      .then(function (ids) {
        state.productionAgentIds = ids.filter(Boolean);
        setNote(agentStep, null);
      })
      .catch(function (error) {
        state.agents = [];
        state.productionAgentIds = [];
        setNote(agentStep, "err", error.message);
      });
  }

  function loadCredentials() {
    return api("/telephony-credentials")
      .then(function (list) { state.credentials = list || []; })
      .catch(function () { state.credentials = []; });
  }

  function loadOnboarding() {
    return api("/onboarding")
      .then(function (status) { renderOnboarding(status); })
      .catch(function () { onboardingSection.hidden = true; });
  }

  function renderOnboarding(status) {
    if (!status || !status.steps) { onboardingSection.hidden = true; return; }
    onboardingSection.hidden = false;
    onboardingProgress.textContent = status.completedCount + " / " + status.applicableCount;
    onboardingStepsEl.innerHTML = "";
    status.steps.forEach(function (step) {
      if (!step.applicable) return; // an inapplicable step (DLT outside India) is not shown at all
      var li = document.createElement("li");
      li.className = "onboarding-step " + (step.complete ? "is-complete" : "is-incomplete");
      var mark = document.createElement("span");
      mark.className = "onboarding-step-mark";
      mark.textContent = step.complete ? "✓" : "○";
      var label = document.createElement("span");
      var labelText = document.createElement("span");
      labelText.className = "onboarding-step-label";
      labelText.textContent = step.label;
      var note = document.createElement("span");
      note.className = "onboarding-step-note";
      note.textContent = step.note;
      label.appendChild(labelText);
      label.appendChild(note);
      li.appendChild(mark);
      li.appendChild(label);
      onboardingStepsEl.appendChild(li);
    });
  }

  function refresh() {
    return Promise.all([loadCredentials(), loadAgents(), loadOnboarding()])
      .then(loadNumbers)
      .then(function () {
        renderAgents();
        renderNumbers();
        renderCallPath();
      });
  }

  function load(tenantId) {
    state.tenantId = (tenantId || "").trim();
    if (!state.tenantId) {
      verdict.className = "call-path-verdict is-blocked";
      verdict.textContent = "Enter a workspace to check";
      return;
    }
    try { localStorage.setItem("holos-tenant", state.tenantId); } catch (e) { /* storage off */ }
    if (builderLink) builderLink.setAttribute("href", "/graph-editor.html?tenant=" + encodeURIComponent(state.tenantId));
    if (conductorSection) conductorSection.hidden = false;
    if (conductorResultLink) conductorResultLink.setAttribute("href", "/graph-editor.html?tenant=" + encodeURIComponent(state.tenantId));
    verdict.textContent = "Checking…";
    refresh();
  }

  loadBtn.addEventListener("click", function () { load(tenantInput.value); });
  tenantInput.addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(tenantInput.value); }
  });

  /* ---------- conductor: draft your first agent ---------- */

  if (conductorForm) {
    conductorForm.addEventListener("submit", function (event) {
      event.preventDefault();
      if (!state.tenantId) { setNote(conductorForm, "err", "Load a workspace first."); return; }

      var urlWrap = conductorForm.querySelector('[data-field="websiteUrl"]');
      var urlInput = conductorForm.elements.websiteUrl;
      var url = urlInput.value.trim();
      if (!url) {
        urlWrap.classList.add("has-error");
        urlWrap.querySelector(".error").textContent = "Enter a website URL.";
        setNote(conductorForm, "err", "Fix the highlighted field, then draft.");
        return;
      }
      urlWrap.classList.remove("has-error");

      var payload = {
        websiteUrl: url,
        businessDescription: conductorForm.elements.businessDescription.value.trim() || null
      };

      conductorSubmit.disabled = true;
      conductorResult.hidden = true;
      // 20s+ is a real wait, not a stalled request -- Conductor reads a whole page and drafts a
      // full prompt in one model call. Said plainly so a builder does not assume it hung.
      setNote(conductorForm, "busy", "Reading your site and drafting an agent — this can take up to 30 seconds…");

      api("/conductor/draft-agent", {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify(payload)
      })
        .then(function (draft) {
          setNote(conductorForm, "ok", "Created " + draft.name + ".");
          conductorResultName.textContent = draft.name;
          conductorResultPrompt.textContent = draft.promptText;
          conductorResult.hidden = false;
          return loadOnboarding();
        })
        .catch(function (error) {
          // AgentDraftUnavailableException (503) and a UrlFetchException (400) both arrive here
          // with a message already written for a human, not a status code to translate.
          setNote(conductorForm, "err", error.message);
        })
        .then(function () { conductorSubmit.disabled = false; });
    });
  }

  // Session first, then ?tenant=, then the last one used. See holosResolveWorkspace in session.js:
  // a signed-in workspace fixes this bar, a platform account keeps it a picker.
  window.holosResolveWorkspace({ input: tenantInput, load: load });
})();
