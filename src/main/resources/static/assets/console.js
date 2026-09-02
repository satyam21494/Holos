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

  var state = {
    tenantId: "", credentials: [], numbers: [], agents: [], productionAgentIds: [],
    productionVersionByAgent: {}, versionsByAgent: {}
  };
  var NUMBERS_PAGE_SIZE = 25;
  var AGENTS_PAGE_SIZE = 10;
  var numbersRendered = 0;
  var agentsRendered = 0;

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

  /* Every provider console.js has ever connected for this tenant -- previously fetched into
     state.credentials and used only internally to pick one for the call-path hop, never shown.
     A tenant with several providers connected (a real, supported shape -- multiple credential
     rows per tenant, one per provider) had no way to see or manage any of them here. */
  var carrierRows = document.querySelector("#carrier-rows");

  function renderCredentials() {
    if (!state.credentials.length) {
      carrierRows.innerHTML =
        '<div class="empty"><p>No carrier connected yet.</p>' +
        '<p class="hint">Calls use the platform\'s shared test account until you connect one below.</p></div>';
      return;
    }
    carrierRows.innerHTML = state.credentials.map(function (c) {
      var identity = c.provider === "TWILIO" ? c.fromNumber : c.accountSid;
      var managed = c.credentialSource !== "TENANT_PROVIDED";
      return '<div class="row" data-provider="' + esc(c.provider) + '">' +
        "<span>" + esc(c.provider) + "</span>" +
        '<span class="tag ' + (c.enabled ? "is-bound" : "is-unbound") + '">' +
          (c.enabled ? "connected" : "disabled") + "</span>" +
        (managed ? '<span class="tag">platform-managed</span>' : "") +
        '<span class="row-mono">' + esc(identity || "—") + "</span>" +
        '<span class="row-spacer"></span>' +
        '<button class="btn btn-sm is-danger" type="button" data-disconnect="' + esc(c.provider) + '">Disconnect</button>' +
        "</div>";
    }).join("");
  }

  carrierRows.addEventListener("click", function (event) {
    var button = event.target.closest("[data-disconnect]");
    if (!button) return;
    var provider = button.getAttribute("data-disconnect");
    if (!window.confirm("Disconnect " + provider + "? Calls and SMS on this provider stop working immediately.")) {
      return;
    }
    button.disabled = true;
    api("/telephony-credentials/" + encodeURIComponent(provider), { method: "DELETE" })
      .then(function () {
        setNote(carrierForm, "ok", provider + " disconnected.");
        return refresh();
      })
      .catch(function (error) {
        setNote(carrierForm, "err", error.message);
        button.disabled = false;
      });
  });

  /* ---------- numbers ---------- */

  var numbersStep = document.querySelector("#step-numbers");
  var numberRows = document.querySelector("#number-rows");

  var numbersLoadMore = document.querySelector("#numbers-load-more");
  var numbersCount = document.querySelector("#numbers-count");

  // Paged client-side: GET /phone-numbers still returns the tenant's whole list in one response
  // (confirmed live against this codebase's own demo-seed tenant: 10,000 rows) -- real server-side
  // pagination is the more complete fix but changes that endpoint's response shape, which the
  // existing NumberProvisioningApiTest assertions (a plain JSON array) depend on. Paging the render
  // only is the contained fix that stops a five-figure tenant from freezing the tab, without an
  // API contract change; a real Page<> response is a natural follow-up, not done here.
  function renderNumbers(reset) {
    if (reset) numbersRendered = 0;
    if (!state.numbers.length) {
      numberRows.innerHTML =
        '<div class="empty"><p>No numbers in this workspace yet.</p>' +
        '<p class="hint">Numbers are provisioned through your carrier, then bound to an agent here.</p></div>';
      numbersLoadMore.hidden = true;
      numbersCount.textContent = "";
      return;
    }

    var options = state.agents.map(function (a) {
      return '<option value="' + esc(a.agentId) + '">' + esc(a.name) + "</option>";
    }).join("");

    numbersRendered = Math.min(state.numbers.length, Math.max(numbersRendered, NUMBERS_PAGE_SIZE));
    var visible = state.numbers.slice(0, numbersRendered);

    numberRows.innerHTML = visible.map(function (n) {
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

    visible.forEach(function (n) {
      if (!n.agentId) return;
      var select = numberRows.querySelector('[data-number-id="' + n.id + '"] [data-bind]');
      if (select) select.value = n.agentId;
    });

    numbersLoadMore.hidden = numbersRendered >= state.numbers.length;
    numbersCount.textContent = numbersRendered + " of " + state.numbers.length + " shown";
  }

  numbersLoadMore.addEventListener("click", function () {
    numbersRendered += NUMBERS_PAGE_SIZE;
    renderNumbers(false);
  });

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

  var agentsLoadMore = document.querySelector("#agents-load-more");
  var agentsCount = document.querySelector("#agents-count");

  function renderAgents(reset) {
    if (reset) agentsRendered = 0;
    if (!state.agents.length) {
      agentRows.innerHTML =
        '<div class="empty"><p>No agents yet.</p>' +
        "<p class=\"hint\">Open the builder to create one and lay out its conversation flow.</p></div>";
      agentsLoadMore.hidden = true;
      agentsCount.textContent = "";
      return;
    }

    agentsRendered = Math.min(state.agents.length, Math.max(agentsRendered, AGENTS_PAGE_SIZE));
    var visible = state.agents.slice(0, agentsRendered);

    agentRows.innerHTML = visible.map(function (a) {
      var live = state.productionAgentIds.indexOf(a.agentId) !== -1;
      var production = state.productionVersionByAgent[a.agentId];
      var testable = live && production && production.testable;
      return '<div class="row" data-agent-id="' + esc(a.agentId) + '" tabindex="0">' +
        "<span>" + esc(a.name) + "</span>" +
        '<span class="row-mono">' + esc(a.agentId) + "</span>" +
        '<span class="row-spacer"></span>' +
        '<span class="tag ' + (live ? "is-bound" : "is-unbound") + '">' +
          (live ? "production" : "no production version") + "</span>" +
        (testable ? '<button class="btn btn-sm" type="button" data-test-agent="' + esc(a.agentId) + '" data-test-agent-name="' + esc(a.name) + '">Test</button>' : "") +
        "</div>";
    }).join("");

    agentsLoadMore.hidden = agentsRendered >= state.agents.length;
    agentsCount.textContent = agentsRendered + " of " + state.agents.length + " shown";
  }

  agentsLoadMore.addEventListener("click", function () {
    agentsRendered += AGENTS_PAGE_SIZE;
    renderAgents(false);
  });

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
              var production = (versions || []).find(function (v) { return v.status === "PRODUCTION"; });
              // Quick test only works for a CONVERSATION_FLOW version -- FlowTestSessionService
              // rejects a SINGLE_PROMPT one outright (no execution path outside a real call), which
              // is what Conductor's "Draft your first agent" above actually produces. Recorded here
              // so the Test button only ever appears where it can really work.
              state.versionsByAgent[a.agentId] = versions || [];
              if (production) {
                state.productionVersionByAgent[a.agentId] = {
                  versionId: production.versionId,
                  testable: production.agentType === "CONVERSATION_FLOW"
                };
              }
              return production ? a.agentId : null;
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
      .then(function (list) { state.credentials = list || []; renderCredentials(); })
      .catch(function () { state.credentials = []; renderCredentials(); });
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
        renderAgents(true);
        renderNumbers(true);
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

  /* ---------- quick test: a real test-session chat, right on this page ---------- */
  // Previously the "Test it" checklist step could only ever say "open the builder and click Test
  // agent" -- there was no way to try an agent without leaving Setup. Reuses the exact same
  // FlowTestSessionController the graph editor's own test panel calls; CONVERSATION_FLOW versions
  // only (see loadAgents' own comment for why), which is also why this button only appears on
  // rows where it will actually work rather than failing on click.

  var testPanel = document.querySelector("#agent-test-panel");
  var testPanelTitle = document.querySelector("#test-panel-title");
  var testPanelTranscript = document.querySelector("#test-panel-transcript");
  var testPanelForm = document.querySelector("#test-panel-form");
  var testPanelInput = document.querySelector("#test-panel-input");
  var testPanelSend = document.querySelector("#test-panel-send");
  var testPanelClose = document.querySelector("#test-panel-close");
  var activeTestSessionId = null;

  agentRows.addEventListener("click", function (event) {
    var button = event.target.closest("[data-test-agent]");
    if (!button) return;
    var agentId = button.getAttribute("data-test-agent");
    var agentName = button.getAttribute("data-test-agent-name");
    var production = state.productionVersionByAgent[agentId];
    if (!production) return;
    startTest(agentId, production.versionId, agentName);
  });

  /* ---------- agent detail: versions + flow diagram ---------- */
  // The Test button (above) already owns clicks on its own element; this listener owns every
  // other click on a row, so opening details and running a quick test never fight over the
  // same click the way they would if both were bound to the whole row.

  agentRows.addEventListener("click", function (event) {
    if (event.target.closest("button")) return;
    var row = event.target.closest("[data-agent-id]");
    if (row) openAgentDetail(row.getAttribute("data-agent-id"));
  });
  agentRows.addEventListener("keydown", function (event) {
    if (event.key !== "Enter" && event.key !== " ") return;
    if (event.target.closest("button")) return;
    var row = event.target.closest("[data-agent-id]");
    if (!row) return;
    event.preventDefault();
    openAgentDetail(row.getAttribute("data-agent-id"));
  });

  var agentDetailOverlay = document.querySelector("#agentDetailOverlay");
  var agentDetailTitle = document.querySelector("#agentDetailTitle");
  var agentDetailId = document.querySelector("#agentDetailId");
  var agentDetailVersionRows = document.querySelector("#agentDetailVersionRows");
  var agentDetailFlowHeading = document.querySelector("#agentDetailFlowHeading");
  var agentDetailFlowBody = document.querySelector("#agentDetailFlowBody");
  document.querySelector("#agentDetailClose").addEventListener("click", closeAgentDetail);
  agentDetailOverlay.addEventListener("click", function (event) {
    if (event.target === agentDetailOverlay) closeAgentDetail();
  });
  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape" && !agentDetailOverlay.hidden) closeAgentDetail();
  });

  function closeAgentDetail() {
    agentDetailOverlay.hidden = true;
  }

  function openAgentDetail(agentId) {
    var agent = state.agents.find(function (a) { return a.agentId === agentId; });
    var versions = (state.versionsByAgent[agentId] || []).slice()
      .sort(function (x, y) { return y.versionNumber - x.versionNumber; });
    if (!agent || !versions.length) return;

    agentDetailTitle.textContent = agent.name;
    agentDetailId.textContent = agent.agentId + " · " + (agent.industry || "no industry set");

    agentDetailVersionRows.innerHTML = versions.map(function (v) {
      return '<div class="row" data-version-id="' + esc(v.versionId) + '">' +
        '<div class="row-head">' +
          "<strong>v" + v.versionNumber + "</strong>" +
          '<span class="tag ' + (v.status === "PRODUCTION" ? "is-bound" : "is-unbound") + '">' +
            esc(v.status.toLowerCase().replace("_", " ")) + "</span>" +
          '<span class="row-spacer"></span>' +
          '<span class="tag">' + esc(v.agentType.replace("_", " ").toLowerCase()) + "</span>" +
        "</div>" +
        '<span class="row-meta">Created ' + formatDate(v.createdAt) +
          (v.promotedAt ? " · promoted " + formatDate(v.promotedAt) + (v.promotedBy ? " by " + esc(v.promotedBy) : "") : "") +
        "</span>" +
      "</div>";
    }).join("");

    var defaultVersion = versions.find(function (v) { return v.status === "PRODUCTION"; }) || versions[0];
    selectAgentVersion(defaultVersion, agentDetailVersionRows);

    agentDetailVersionRows.onclick = function (event) {
      var row = event.target.closest("[data-version-id]");
      if (!row) return;
      var version = versions.find(function (v) { return v.versionId === row.getAttribute("data-version-id"); });
      if (version) selectAgentVersion(version, agentDetailVersionRows);
    };

    agentDetailOverlay.hidden = false;
  }

  function selectAgentVersion(version, container) {
    Array.prototype.forEach.call(container.querySelectorAll("[data-version-id]"), function (row) {
      row.classList.toggle("is-selected", row.getAttribute("data-version-id") === version.versionId);
    });
    agentDetailFlowHeading.textContent = "v" + version.versionNumber + " (" + version.status.toLowerCase().replace("_", " ") + ")";
    agentDetailFlowBody.innerHTML = "";

    if (version.agentType === "CONVERSATION_FLOW" && version.graph && version.graph.nodes && version.graph.nodes.length) {
      var wrap = document.createElement("div");
      wrap.className = "flow-diagram-wrap";
      wrap.appendChild(buildFlowDiagram(version.graph));
      agentDetailFlowBody.appendChild(wrap);
      return;
    }
    if (version.promptText) {
      var pre = document.createElement("pre");
      pre.className = "prompt-text";
      pre.textContent = version.promptText;
      agentDetailFlowBody.appendChild(pre);
      return;
    }
    var empty = document.createElement("div");
    empty.className = "flow-empty";
    empty.textContent = "This version has no prompt or flow graph yet.";
    agentDetailFlowBody.appendChild(empty);
  }

  /* Renders a real FlowGraph (the same nodes/edges the graph editor's own canvas authors) as an
     inline SVG: uses each node's own x/y when the graph carries a saved layout, otherwise lays
     nodes out left to right in array order -- the same fallback FlowNode's own javadoc says the
     editor itself uses for a graph authored without one. */
  var SVG_NS = "http://www.w3.org/2000/svg";
  var NODE_W = 132, NODE_H = 52, GRID_X = 190, GRID_Y = 90, PAD = 24;

  function buildFlowDiagram(graph) {
    var nodes = graph.nodes;
    var edges = graph.edges || [];
    var hasLayout = nodes.every(function (n) { return n.x != null && n.y != null; });
    var positions = {};
    nodes.forEach(function (n, index) {
      positions[n.id] = hasLayout
        ? { x: n.x, y: n.y }
        : { x: index * GRID_X, y: (index % 2) * GRID_Y };
    });

    var maxX = Math.max.apply(null, nodes.map(function (n) { return positions[n.id].x; })) + NODE_W;
    var maxY = Math.max.apply(null, nodes.map(function (n) { return positions[n.id].y; })) + NODE_H;

    var svg = document.createElementNS(SVG_NS, "svg");
    svg.setAttribute("viewBox", "0 0 " + (maxX + PAD * 2) + " " + (maxY + PAD * 2));
    svg.setAttribute("width", Math.min(760, maxX + PAD * 2));
    svg.setAttribute("height", Math.min(420, maxY + PAD * 2));

    var defs = document.createElementNS(SVG_NS, "defs");
    var marker = document.createElementNS(SVG_NS, "marker");
    marker.setAttribute("id", "flowArrow");
    marker.setAttribute("viewBox", "0 0 10 10");
    marker.setAttribute("refX", "9");
    marker.setAttribute("refY", "5");
    marker.setAttribute("markerWidth", "7");
    marker.setAttribute("markerHeight", "7");
    marker.setAttribute("orient", "auto-start-reverse");
    var arrowPath = document.createElementNS(SVG_NS, "path");
    arrowPath.setAttribute("d", "M0,0 L10,5 L0,10 z");
    arrowPath.setAttribute("fill", "var(--product-line-strong, rgba(255,255,255,0.5))");
    marker.appendChild(arrowPath);
    defs.appendChild(marker);
    svg.appendChild(defs);

    var g = document.createElementNS(SVG_NS, "g");
    g.setAttribute("transform", "translate(" + PAD + "," + PAD + ")");
    svg.appendChild(g);

    edges.forEach(function (edge) {
      var from = positions[edge.from], to = positions[edge.to];
      if (!from || !to) return;
      var x1 = from.x + NODE_W, y1 = from.y + NODE_H / 2;
      var x2 = to.x, y2 = to.y + NODE_H / 2;
      var line = document.createElementNS(SVG_NS, "path");
      var midX = (x1 + x2) / 2;
      line.setAttribute("d", "M" + x1 + "," + y1 + " C" + midX + "," + y1 + " " + midX + "," + y2 + " " + x2 + "," + y2);
      line.setAttribute("class", "flow-edge-line");
      line.setAttribute("marker-end", "url(#flowArrow)");
      g.appendChild(line);
      if (edge.when) {
        var label = document.createElementNS(SVG_NS, "text");
        label.setAttribute("class", "flow-edge-label");
        label.setAttribute("x", midX);
        label.setAttribute("y", (y1 + y2) / 2 - 4);
        label.setAttribute("text-anchor", "middle");
        label.textContent = edge.when;
        g.appendChild(label);
      }
    });

    nodes.forEach(function (node) {
      var pos = positions[node.id];
      var nodeGroup = document.createElementNS(SVG_NS, "g");
      nodeGroup.setAttribute("transform", "translate(" + pos.x + "," + pos.y + ")");

      var rect = document.createElementNS(SVG_NS, "rect");
      rect.setAttribute("class", "flow-node-rect" + (node.toolName ? " is-tool" : ""));
      rect.setAttribute("width", NODE_W);
      rect.setAttribute("height", NODE_H);
      rect.setAttribute("rx", 8);
      nodeGroup.appendChild(rect);

      var label = document.createElementNS(SVG_NS, "text");
      label.setAttribute("class", "flow-node-label");
      label.setAttribute("x", 10);
      label.setAttribute("y", 22);
      label.textContent = truncateLabel(node.workflowKey || node.toolName || node.id);
      nodeGroup.appendChild(label);

      var phase = document.createElementNS(SVG_NS, "text");
      phase.setAttribute("class", "flow-node-phase");
      phase.setAttribute("x", 10);
      phase.setAttribute("y", 38);
      phase.textContent = node.phase;
      nodeGroup.appendChild(phase);

      g.appendChild(nodeGroup);
    });

    return svg;
  }

  function truncateLabel(text) {
    return text.length > 18 ? text.slice(0, 17) + "…" : text;
  }

  function formatDate(value) {
    if (!value) return "—";
    var date = new Date(value);
    return date.toLocaleDateString(undefined, { day: "2-digit", month: "short", year: "numeric" });
  }

  function startTest(agentId, versionId, agentName) {
    endTest(); // one test session open at a time -- starting a new one always closes the last.
    testPanelTitle.textContent = "Testing " + agentName;
    testPanelTranscript.innerHTML = "";
    testPanel.hidden = false;
    testPanelInput.value = "";
    testPanelInput.disabled = true;
    testPanelSend.disabled = true;
    testPanel.scrollIntoView({ behavior: "smooth", block: "nearest" });

    api("/agents/" + encodeURIComponent(agentId) + "/versions/" + encodeURIComponent(versionId) + "/test-sessions", {
      method: "POST"
    })
      .then(function (session) {
        activeTestSessionId = session.testSessionId;
        testPanelInput.disabled = false;
        testPanelSend.disabled = false;
        testPanelInput.focus();
      })
      .catch(function (error) {
        appendTurn("agent", "Couldn't start a test session: " + error.message);
      });
  }

  function endTest() {
    if (!activeTestSessionId) return;
    var sessionId = activeTestSessionId;
    activeTestSessionId = null;
    api("/test-sessions/" + encodeURIComponent(sessionId), { method: "DELETE" }).catch(function () {
      // Best-effort cleanup -- the session expires on its own either way.
    });
  }

  testPanelClose.addEventListener("click", function () {
    endTest();
    testPanel.hidden = true;
  });

  testPanelForm.addEventListener("submit", function (event) {
    event.preventDefault();
    var text = testPanelInput.value.trim();
    if (!text || !activeTestSessionId) return;
    appendTurn("user", text);
    testPanelInput.value = "";
    testPanelInput.disabled = true;
    testPanelSend.disabled = true;

    api("/test-sessions/" + encodeURIComponent(activeTestSessionId) + "/turns", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ text: text })
    })
      .then(function (turn) {
        appendTurn("agent", turn.message);
        if (turn.flowComplete) {
          appendTurn("agent", "— test complete —");
          activeTestSessionId = null;
        }
      })
      .catch(function (error) { appendTurn("agent", "Error: " + error.message); })
      .then(function () {
        var stillOpen = Boolean(activeTestSessionId);
        testPanelInput.disabled = !stillOpen;
        testPanelSend.disabled = !stillOpen;
        if (stillOpen) testPanelInput.focus();
      });
  });

  function appendTurn(role, text) {
    var bubble = document.createElement("div");
    bubble.className = "test-panel-turn is-" + role;
    bubble.textContent = text;
    testPanelTranscript.appendChild(bubble);
    testPanelTranscript.scrollTop = testPanelTranscript.scrollHeight;
  }

  window.addEventListener("beforeunload", endTest);

  // Session first, then ?tenant=, then the last one used. See holosResolveWorkspace in session.js:
  // a signed-in workspace fixes this bar, a platform account keeps it a picker.
  window.holosResolveWorkspace({ input: tenantInput, load: load });
})();
