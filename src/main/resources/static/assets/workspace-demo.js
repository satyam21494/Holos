/*
 * Holos local workspace preview
 *
 * This file is intentionally limited to localhost. It gives an ANONYMOUS visitor a coherent,
 * multi-industry workspace without changing a database, calling a carrier, or leaking into
 * holos.co.in. Append ?demo=0 to any local route to force the real local backend instead.
 *
 * A real signed-in session (workspace or platform) must never be silently swapped for this --
 * the whole point of a session is that it is real data for a real account, and someone testing
 * seeded data locally should never see fabricated "Sahyadri Group" rows instead of their own.
 * Before installing anything, this checks the real /api/session (via the native, unpatched
 * fetch) and skips activation entirely whenever a real session is already authenticated -- the
 * same effect as ?demo=0, decided automatically rather than requiring it on every single page
 * navigation (this is a static multi-page app, not an SPA, so a query param does not persist
 * across a clicked nav link).
 */
(function () {
  "use strict";

  var localHost = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
  var params = new URLSearchParams(window.location.search);
  if (!localHost) return;

  if (params.get("demo") === "0") {
    try {
      var priorTenant = window.sessionStorage.getItem("holos-preview-prior-tenant");
      if (priorTenant === "__empty__") window.localStorage.removeItem("holos-tenant");
      else if (priorTenant) window.localStorage.setItem("holos-tenant", priorTenant);
      window.sessionStorage.removeItem("holos-preview-prior-tenant");
    } catch (ignore) {
      // Storage is optional for preview mode.
    }
    return;
  }

  var nativeFetch = window.fetch.bind(window);

  // Real session check, via the UNPATCHED fetch, before this file decides whether to patch
  // window.fetch at all. Doing this any other way (e.g. checking after patching) would have the
  // patched /api/session handler answer its own question.
  nativeFetch("/api/session", { headers: { Accept: "application/json" } })
    .then(function (response) { return response.ok ? response.json() : { authenticated: false }; })
    .catch(function () { return { authenticated: false }; })
    .then(function (session) {
      if (session && session.authenticated) return; // real session: real backend, untouched.
      activatePreview();
    });

  function onReady(fn) {
    if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", fn);
    else fn();
  }

  function onLoad(fn) {
    if (document.readyState === "complete") fn();
    else window.addEventListener("load", fn);
  }

  function activatePreview() {
    var tenantId = "sahyadri-group";
    var now = new Date();
    var iso = function (minutesAgo) { return new Date(now.getTime() - minutesAgo * 60000).toISOString(); };
    var id = 9;

    var agents = [
      agent("card-safety", "Card safety", "FINANCIAL_SERVICES", "card_block", "#d77886"),
      agent("loan-guide", "Loan guide", "FINANCIAL_SERVICES", "loan_missed_payment_inquiry", "#d7a554"),
      agent("outage-desk", "Outage desk", "UTILITIES", "outage_report", "#69c4d3"),
      agent("policy-renewal", "Policy renewal", "INSURANCE", "claim_status_inquiry", "#b6c56e"),
      agent("guest-operations", "Guest operations", "HOTELS", "guest_service_request", "#9d8ade"),
      agent("care-navigator", "Care navigator", "HEALTHCARE", "appointment_scheduling", "#65c89e"),
      agent("retail-concierge", "Retail concierge", "RETAIL", "order_status", "#d7a554"),
      agent("table-host", "Table host", "RESTAURANTS", "reservation_change", "#d77886"),
      agent("network-care", "Network care", "TELECOM", "service_outage_inquiry", "#69c4d3"),
      agent("customer-care", "Customer care", "CONSUMER_SERVICES", "service_request", "#b6c56e")
    ];

    var versions = {};
    agents.forEach(function (item, index) {
      versions[item.agentId] = [version(item, "production", index + 3), version(item, "draft", index + 4)];
    });

    var calls = [
      call("sess-a34f", "+91 98** ***441", "card_block", "COMPLETED", 196, 3, false),
      call("sess-b209", "+91 97** ***830", "loan_missed_payment_inquiry", "ESCALATED", 282, 8, true, "SPECIALIST_REVIEW"),
      call("sess-c772", "+91 90** ***664", "meter_reading_submission", "COMPLETED", 104, 14, false),
      call("sess-d888", "+91 89** ***207", "claim_status_inquiry", "COMPLETED", 168, 22, false),
      call("sess-e533", "+91 99** ***518", "guest_service_request", "ACTIVE", 72, 1, false),
      call("sess-f941", "+91 96** ***702", "appointment_scheduling", "VERIFYING", 92, 5, false),
      call("sess-g221", "+91 94** ***193", "order_status", "COMPLETED", 134, 31, false),
      call("sess-h663", "+91 98** ***364", "reservation_change", "COMPLETED", 117, 37, false)
    ];

    var data = {
      keys: [
        { id: "key-01", label: "Production events", keyPrefix: "hl_live_4w7d", createdAt: iso(60 * 24 * 28), lastUsedAt: iso(4), revokedAt: null },
        { id: "key-02", label: "Warehouse reconciliation", keyPrefix: "hl_test_k2n8", createdAt: iso(60 * 24 * 12), lastUsedAt: iso(60 * 36), revokedAt: null },
        { id: "key-03", label: "Legacy evaluation", keyPrefix: "hl_live_p4x1", createdAt: iso(60 * 24 * 90), lastUsedAt: iso(60 * 24 * 18), revokedAt: iso(60 * 24 * 3) }
      ],
      roles: [
        { subject: "anjali.rao@sahyadri.example", role: "ADMIN", createdAt: iso(60 * 24 * 120) },
        { subject: "mira.iyer@sahyadri.example", role: "OPERATOR", createdAt: iso(60 * 24 * 72) },
        { subject: "qa@sahyadri.example", role: "ANALYST", createdAt: iso(60 * 24 * 19) }
      ],
      knowledgeBases: [
        { knowledgeBaseId: "kb-policy", name: "Policy and consent handbook", sourceType: "TEXT", lastSyncedAt: iso(60 * 24 * 1) },
        { knowledgeBaseId: "kb-product", name: "Product and service catalogue", sourceType: "URL", lastSyncedAt: iso(60 * 35) },
        { knowledgeBaseId: "kb-ops", name: "Escalation playbooks", sourceType: "TEXT", lastSyncedAt: iso(60 * 20) }
      ],
      customTools: [
        { toolName: "customer_profile", description: "Retrieve a verified customer summary", endpointUrl: "https://api.sahyadri.example/customer-profile", authLevel: "OAUTH2", piiClass: "RESTRICTED", enabled: true },
        { toolName: "case_create", description: "Create a governed service case", endpointUrl: "https://api.sahyadri.example/cases", authLevel: "MTLS", piiClass: "CONFIDENTIAL", enabled: true },
        { toolName: "appointment_slots", description: "Find the next available appointment", endpointUrl: "https://api.sahyadri.example/scheduling/slots", authLevel: "API_KEY", piiClass: "INTERNAL", enabled: true }
      ],
      schemas: [
        { name: "Service outcome", description: "Disposition, category, and whether a human took over.", webhookUrl: "https://events.sahyadri.example/holos/outcome", enabled: true, fields: [{ name: "disposition" }, { name: "handoff_reason" }, { name: "sentiment" }] },
        { name: "Follow-up commitment", description: "Record a promised follow-up and owner.", webhookUrl: "https://events.sahyadri.example/holos/follow-up", enabled: true, fields: [{ name: "follow_up_at" }, { name: "owner_queue" }] }
      ],
      extractions: [
        { sessionId: "sess-b209", evaluatedAt: iso(8), fieldValues: { disposition: "specialist_handoff", handoff_reason: "payment hardship", sentiment: "concerned" } },
        { sessionId: "sess-d888", evaluatedAt: iso(22), fieldValues: { disposition: "contained", claim_reference: "CLM-10294", sentiment: "neutral" } }
      ]
    };

    // Operations needs the same populated local preview as the setup surfaces. Keep this data
    // in-browser so an anonymous local visitor can inspect the full workflow without credentials;
    // a real authenticated session still bypasses this preview layer entirely.
    var operationPreview = buildOperationPreview();

    // Keep the preview catalogue aligned with ToolCatalogResponse. The builder renders this
    // response as an array, so returning the generic { ok: true } fallback here would make the
    // React surface fail before it can paint.
    var previewTools = [
      tool("customer_authentication", "Verify the caller before protected account data is shared.", "FUNCTION", "BUILT_IN", "customer_authentication", "VERIFIED", "CONTACT", "READ_ONLY", false, 5000, 2, ["FINANCIAL_SERVICES", "INSURANCE", "UTILITIES"]),
      tool("card_block", "Block a reported lost or stolen card after step-up confirmation.", "FUNCTION", "BUILT_IN", "card_block", "STEP_UP", "FINANCIAL", "IDEMPOTENT_KEYED", true, 7000, 3, ["FINANCIAL_SERVICES"]),
      tool("balance_inquiry", "Read the verified customer balance from the banking adapter.", "FUNCTION", "BUILT_IN", "balance_inquiry", "VERIFIED", "FINANCIAL", "READ_ONLY", false, 5000, 2, ["FINANCIAL_SERVICES"]),
      tool("loan_emi_inquiry", "Retrieve loan and EMI details for a verified customer.", "FUNCTION", "BUILT_IN", "loan_emi_inquiry", "VERIFIED", "FINANCIAL", "READ_ONLY", false, 6000, 2, ["FINANCIAL_SERVICES"]),
      tool("human_handoff", "Transfer the conversation with transcript and workflow context attached.", "FUNCTION", "BUILT_IN", "human_handoff", "IDENTIFIED", "CONTACT", "IDEMPOTENT_KEYED", true, 8000, 2, ["FINANCIAL_SERVICES", "HEALTHCARE", "HOTELS", "INSURANCE", "RETAIL", "UTILITIES"]),
      tool("customer_profile", "Retrieve a verified customer summary from the tenant CRM.", "CUSTOM", "WEBHOOK", null, "VERIFIED", "CONTACT", "READ_ONLY", false, 8000, 2, ["FINANCIAL_SERVICES", "CONSUMER_SERVICES"])
    ];

    try {
      if (window.sessionStorage.getItem("holos-preview-prior-tenant") === null) {
        var storedTenant = window.localStorage.getItem("holos-tenant");
        window.sessionStorage.setItem("holos-preview-prior-tenant", storedTenant || "__empty__");
      }
      window.localStorage.setItem("holos-tenant", tenantId);
    } catch (ignore) { }

    window.fetch = function (input, init) {
      var raw = typeof input === "string" ? input : input && input.url;
      var url = raw ? new URL(raw, window.location.origin) : null;
      if (!url || url.origin !== window.location.origin) return nativeFetch(input, init);

      var method = String((init && init.method) || (input && input.method) || "GET").toUpperCase();
      var body = readBody(init);
      var path = url.pathname;

      if (path === "/api/session") return json({ authenticated: true, kind: "workspace", tenantId: tenantId, account: "Sahyadri Group" });
      if (path === "/api/v1/admin/dashboard") return json(dashboard());
      if (path === "/api/v1/voice/twilio/demo-call") return json({ callSid: "preview-call-2048", status: "PREVIEW_ONLY" });
      var tenantPrefix = "/api/v1/tenants/";
      if (path.indexOf(tenantPrefix) !== 0) return nativeFetch(input, init);
      var tenantPath = path.slice(tenantPrefix.length);
      var separator = tenantPath.indexOf("/");
      if (separator < 0) return nativeFetch(input, init);

      // Agent Builder starts with its own placeholder tenant. In preview mode all
      // tenant-scoped reads intentionally resolve to the same in-memory workspace.
      return previewRequest(tenantPath.slice(separator), method, body, url);
    };

    function previewRequest(path, method, body, url) {
      if (path === "/phone-numbers") return json(phoneNumbers());
      if (path === "/tools" && method === "GET") return json(previewTools);
      if (path === "/telephony-credentials") return json([{ provider: "TWILIO", enabled: true, fromNumber: "+91 80 4567 9012" }]);
      if (path === "/onboarding") return json({ completedCount: 4, applicableCount: 5, steps: [
        { applicable: true, complete: true, label: "Connect a call provider", note: "Twilio sandbox connected" },
        { applicable: true, complete: true, label: "Bind a phone number", note: "+91 80 4567 9012 is routed" },
        { applicable: true, complete: true, label: "Publish an agent", note: "Card safety v3 is production" },
        { applicable: true, complete: true, label: "Add knowledge", note: "Three sources are searchable" },
        { applicable: true, complete: false, label: "Invite a reviewer", note: "Add a QA owner before going live" }
      ] });

      if (path === "/agents" && method === "GET") return json(agents);
      if (path === "/agents" && method === "POST") return createAgent(body);
      if (/^\/agents\/[^/]+\/tools$/.test(path) && method === "GET") return json(previewAgentTools());
      var agentMatch = path.match(/^\/agents\/([^/]+)(?:\/versions(?:\/([^/]+))?(?:\/(promote|test-sessions))?)?$/);
      if (agentMatch) return agentRequest(decodeURIComponent(agentMatch[1]), agentMatch[2] && decodeURIComponent(agentMatch[2]), agentMatch[3], method, body);
      if (/^\/test-sessions\/[^/]+\/turns$/.test(path) && method === "POST") {
        return json({
          status: "COMPLETED",
          flowComplete: true,
          message: "Preview response: identity confirmed, policy checked, and the selected workflow is ready for review."
        });
      }
      if (/^\/test-sessions\/[^/]+$/.test(path) && method === "DELETE") return new Response(null, { status: 204 });

      if (path === "/dlt-registration") return json({ status: "TEMPLATE_APPROVED", dltPlatform: "AIRTEL_SMARTPING", companyName: "Sahyadri Group Pvt Ltd", principalEntityId: "110200001234567890", desiredSenderId: "SAHYAD", approvedSenderId: "SAHYAD", dltTemplateId: "1107100000001234567", nextStepGuidance: "Everything is approved. Review your sender account, then activate SMS delivery." });

      if (path === "/knowledge-bases") return method === "GET" ? json(data.knowledgeBases) : json({ knowledgeBaseId: "kb-local-" + (++id), name: body.name || "New knowledge base", sourceType: body.sourceType || "TEXT", lastSyncedAt: iso(0) });
      var searchMatch = path.match(/^\/knowledge-bases\/([^/]+)\/search$/);
      if (searchMatch) return json(searchResults(decodeURIComponent(searchMatch[1]), url.searchParams.get("query") || ""));
      if (path.indexOf("/knowledge-bases/") === 0) return json({ ok: true });

      if (path === "/crm/connection") return json({ enabled: true, provider: "SALESFORCE", apiDomain: "https://sahyadri.my.salesforce.com" });
      if (path === "/custom-tools") return json(data.customTools);
      if (path === "/post-call-analysis/schemas") return json(data.schemas);
      if (path === "/post-call-analysis/results") return json(data.extractions);

      if (path === "/api-keys") return method === "GET" ? json(data.keys) : json({ apiKey: "hl_preview_only_8u2k1m", id: "key-" + (++id) });
      if (path === "/roles") return json(data.roles);
      if (path === "/sso/connection") return json({ enabled: true, protocol: "OIDC", oidcIssuerUri: "https://login.sahyadri.example", oidcClientId: "holos-operations" });
      if (path === "/webhooks") return json(operationPreview.webhooks);

      if (path === "/analytics/summary") return json(operationPreview.analytics);
      if (path === "/qa/portfolio") return json(operationPreview.qaPortfolio);
      if (path === "/qa/portfolio/flagged") return json(operationPreview.qaFlagged);
      if (path === "/qa/rubrics") return json(operationPreview.qaRubrics);
      if (path === "/alerting/events") return json(operationPreview.alertEvents);
      if (path === "/alerting/rules") return json(operationPreview.alertRules);
      if (path === "/contacts") return json(operationPreview.contacts);
      if (path === "/campaigns") return json(operationPreview.campaigns);
      var campaignSummaryMatch = path.match(/^\/campaigns\/([^/]+)\/summary$/);
      if (campaignSummaryMatch) return json(operationPreview.campaignSummaries[decodeURIComponent(campaignSummaryMatch[1])] || { totalTargets: 0, completedTargets: 0, conversionRate: 0 });
      if (path === "/billing/invoices") return json(operationPreview.invoices);
      if (path === "/billing/payments") return json(operationPreview.payments);
      if (path === "/sms/deliveries") return json(operationPreview.sms);
      if (path === "/whatsapp/deliveries") return json(operationPreview.whatsapp);
      if (path === "/webhooks/deliveries") return json(operationPreview.webhookDeliveries);
      if (path === "/simulation/personas") return json(operationPreview.simulationPersonas);
      if (path === "/simulation/test-cases") return json(operationPreview.simulationCases);
      if (path === "/simulation/runs") return json(operationPreview.simulationRuns);
      var simulationResultsMatch = path.match(/^\/simulation\/runs\/([^/]+)\/results$/);
      if (simulationResultsMatch) return json(operationPreview.simulationResults[decodeURIComponent(simulationResultsMatch[1])] || []);
      var simulationRegressionMatch = path.match(/^\/simulation\/runs\/([^/]+)\/regression$/);
      if (simulationRegressionMatch) return json(operationPreview.simulationRegression[decodeURIComponent(simulationRegressionMatch[1])] || { regressions: [], summary: "No regressions detected." });

      if (path.indexOf("/calls") === 0) return callRequest(path);
      if (path === "/billing/account") return json({ plan: "Scale", currency: "INR" });
      if (path === "/profile") return json({ industry: "FINANCIAL_SERVICES", displayName: "Sahyadri Group" });
      if (path === "/financial-services/requests") return json(operationPreview.requests);

      return json({ ok: true, preview: true });
    }

    function buildOperationPreview() {
      var analytics = {
        tenantId: tenantId,
        from: iso(60 * 24 * 30),
        to: iso(0),
        calls: 10000,
        escalations: 1240,
        containmentRate: 0.742,
        averageHandleTimeSeconds: 192,
        estimatedCost: 230400,
        qaAverage: 82.6,
        failureIntents: {
          kyc_document_update: 148,
          loan_missed_payment_inquiry: 121,
          disconnection_notice_inquiry: 96,
          claim_status_inquiry: 74,
          meter_reading_submission: 58
        }
      };
      var alertRules = [
        { ruleId: "preview-rule-pii", tenantId: tenantId, name: "PII redaction failure", metric: "PII_REDACTION_FAILURE", threshold: 0, severity: "CRITICAL", enabled: true, notificationChannelsJson: '["IN_APP","EMAIL"]', createdAt: iso(60 * 24 * 40), updatedAt: iso(12) },
        { ruleId: "preview-rule-qa", tenantId: tenantId, name: "QA below threshold", metric: "QA_SCORE", threshold: 70, severity: "CRITICAL", enabled: true, notificationChannelsJson: '["IN_APP"]', createdAt: iso(60 * 24 * 34), updatedAt: iso(18) },
        { ruleId: "preview-rule-escalation", tenantId: tenantId, name: "Escalation rate spike", metric: "ESCALATION_RATE", threshold: 1.8, severity: "WARNING", enabled: true, notificationChannelsJson: '["IN_APP","SLACK"]', createdAt: iso(60 * 24 * 28), updatedAt: iso(45) },
        { ruleId: "preview-rule-aht", tenantId: tenantId, name: "Handle time drift", metric: "AVERAGE_HANDLE_TIME", threshold: 240, severity: "INFO", enabled: true, notificationChannelsJson: '["IN_APP"]', createdAt: iso(60 * 24 * 22), updatedAt: iso(60) },
        { ruleId: "preview-rule-volume", tenantId: tenantId, name: "Call volume surge", metric: "CALL_VOLUME", threshold: 1800, severity: "WARNING", enabled: true, notificationChannelsJson: '["IN_APP"]', createdAt: iso(60 * 24 * 16), updatedAt: iso(90) }
      ];
      var alertEvents = [
        { eventId: "preview-alert-01", tenantId: tenantId, ruleId: "preview-rule-pii", incidentKey: "preview-rule-pii:PII_REDACTION_FAILURE", metric: "PII_REDACTION_FAILURE", observedValue: 41, threshold: 0, severity: "CRITICAL", status: "OPEN", summary: "PII redaction failure", firstSeenAt: iso(5), lastSeenAt: iso(1), acknowledgedAt: null, acknowledgedBy: null, resolvedAt: null, resolvedBy: null, assignedAt: iso(2), assignedTo: "Anjali Rao" },
        { eventId: "preview-alert-02", tenantId: tenantId, ruleId: "preview-rule-qa", incidentKey: "preview-rule-qa:QA_SCORE", metric: "QA_SCORE", observedValue: 64.1, threshold: 70, severity: "CRITICAL", status: "ACKNOWLEDGED", summary: "QA below threshold", firstSeenAt: iso(34), lastSeenAt: iso(8), acknowledgedAt: iso(6), acknowledgedBy: "Rohit Iyer", resolvedAt: null, resolvedBy: null, assignedAt: iso(6), assignedTo: "Rohit Iyer" },
        { eventId: "preview-alert-03", tenantId: tenantId, ruleId: "preview-rule-escalation", incidentKey: "preview-rule-escalation:ESCALATION_RATE", metric: "ESCALATION_RATE", observedValue: 2.1, threshold: 1.8, severity: "WARNING", status: "OPEN", summary: "Escalation rate spike", firstSeenAt: iso(52), lastSeenAt: iso(24), acknowledgedAt: null, acknowledgedBy: null, resolvedAt: null, resolvedBy: null, assignedAt: null, assignedTo: null },
        { eventId: "preview-alert-04", tenantId: tenantId, ruleId: "preview-rule-aht", incidentKey: "preview-rule-aht:AVERAGE_HANDLE_TIME", metric: "AVERAGE_HANDLE_TIME", observedValue: 268, threshold: 240, severity: "INFO", status: "RESOLVED", summary: "Provider latency recovered", firstSeenAt: iso(160), lastSeenAt: iso(120), acknowledgedAt: iso(130), acknowledgedBy: "auto", resolvedAt: iso(118), resolvedBy: "auto", assignedAt: null, assignedTo: null },
        { eventId: "preview-alert-05", tenantId: tenantId, ruleId: "preview-rule-volume", incidentKey: "preview-rule-volume:CALL_VOLUME", metric: "CALL_VOLUME", observedValue: 2040, threshold: 1800, severity: "WARNING", status: "RESOLVED", summary: "Call volume returned to baseline", firstSeenAt: iso(300), lastSeenAt: iso(280), acknowledgedAt: iso(285), acknowledgedBy: "Sneha Kulkarni", resolvedAt: iso(275), resolvedBy: "Sneha Kulkarni", assignedAt: iso(286), assignedTo: "Sneha Kulkarni" }
      ];
      var contacts = [];
      for (var contactIndex = 0; contactIndex < 48; contactIndex++) {
        var contactNumber = String(2000 + contactIndex).padStart(4, "0");
        contacts.push({
          id: contactIndex + 1,
          contactId: "preview-contact-" + String(contactIndex + 1).padStart(3, "0"),
          tenantId: tenantId,
          externalReference: "CRM-" + String(10000 + contactIndex),
          fullName: ["Priya Deshmukh", "Rohit Nair", "Aarti Iyer", "Vikram Bose", "Sneha Kulkarni", "Imran Qureshi"][contactIndex % 6],
          phoneNumber: "+91 98** **" + contactNumber,
          email: "contact" + (contactIndex + 1) + "@sahyadri.example",
          consentStatus: contactIndex % 7 === 0 ? "UNKNOWN" : contactIndex % 11 === 0 ? "WITHDRAWN" : "CONSENTED",
          consentSource: contactIndex % 7 === 0 ? null : "web_form",
          consentedAt: contactIndex % 7 === 0 ? null : iso(60 * 24 * (contactIndex + 1)),
          dncStatus: contactIndex % 13 === 0 ? "REGISTERED" : "CLEAR",
          tagsJson: '["priority","bfsI"]',
          attributesJson: JSON.stringify({ city: ["Pune", "Kochi", "Chennai", "Kolkata"][contactIndex % 4], customerTier: contactIndex % 3 === 0 ? "gold" : "standard" }),
          createdAt: iso(60 * 24 * (contactIndex + 2)),
          updatedAt: iso(contactIndex % 12)
        });
      }
      var campaigns = [];
      var campaignSummaries = {};
      for (var campaignIndex = 1; campaignIndex <= 6; campaignIndex++) {
        var campaignId = "preview-campaign-" + campaignIndex;
        campaigns.push({ id: campaignId, name: ["KYC re-verification", "Meter-read follow-up", "Policy renewal", "Card safety outreach", "Loan hardship review", "Service recovery"][campaignIndex - 1], status: campaignIndex < 4 ? "RUNNING" : "DRAFT", maxConcurrentCalls: 5, createdAt: iso(60 * 24 * (campaignIndex + 4)) });
        campaignSummaries[campaignId] = { campaignId: campaignId, totalTargets: 1000 + campaignIndex * 250, completedTargets: 420 + campaignIndex * 93, callingTargets: 60 + campaignIndex * 8, failedTargets: 18 + campaignIndex * 3, conversionRate: 0.14 + campaignIndex * 0.018, completionRate: 0.42 + campaignIndex * 0.055 };
      }
      var invoices = [];
      for (var invoiceIndex = 0; invoiceIndex < 12; invoiceIndex++) {
        invoices.push({ id: "preview-invoice-" + String(invoiceIndex + 1).padStart(3, "0"), invoiceId: "INV-" + String(2841 - invoiceIndex), status: invoiceIndex % 5 === 0 ? "OPEN" : "PAID", totalAmountPaise: 168000 + invoiceIndex * 18400, amountPaise: 168000 + invoiceIndex * 18400, currency: "INR", provider: "RAZORPAY", createdAt: iso(60 * 24 * invoiceIndex), periodStart: iso(60 * 24 * (invoiceIndex + 1)), periodEnd: iso(60 * 24 * invoiceIndex) });
      }
      var requests = [];
      var requestWorkflows = ["card_block", "loan_missed_payment_inquiry", "fraud_report", "transaction_dispute", "kyc_document_update", "account_details_inquiry"];
      for (var requestIndex = 0; requestIndex < 30; requestIndex++) {
        requests.push({ requestId: "preview-request-" + String(requestIndex + 1).padStart(3, "0"), tenantId: tenantId, industry: "FINANCIAL_SERVICES", workflowKey: requestWorkflows[requestIndex % requestWorkflows.length], customerReference: "+1415555" + String(2000 + requestIndex), summary: "Customer request " + (requestIndex + 1) + " is ready for operator review.", externalReference: "WF-PREVIEW-" + String(8800 + requestIndex), status: requestIndex % 6 === 0 ? "IN_PROGRESS" : "OPEN", createdAt: iso(60 * 24 * (requestIndex + 1)) });
      }
      var webhooks = [
        { id: "wh-01", targetUrl: "https://events.sahyadri.example/holos", eventTypes: ["CallCompleted", "HumanHandoff"], createdAt: iso(60 * 24 * 24) },
        { id: "wh-02", targetUrl: "https://qa.sahyadri.example/score", eventTypes: ["PostCallAnalysisCompleted"], createdAt: iso(60 * 24 * 6) },
        { id: "wh-03", targetUrl: "https://crm.sahyadri.example/contacts", eventTypes: ["ContactUpdated"], createdAt: iso(60 * 24 * 4) },
        { id: "wh-04", targetUrl: "https://audit.sahyadri.example/events", eventTypes: ["AlertRaised", "AlertResolved"], createdAt: iso(60 * 24 * 2) },
        { id: "wh-05", targetUrl: "https://billing.sahyadri.example/usage", eventTypes: ["UsageRecorded"], createdAt: iso(60 * 24) }
      ];
      var webhookDeliveries = [];
      for (var deliveryIndex = 0; deliveryIndex < 24; deliveryIndex++) {
        webhookDeliveries.push({ deliveryId: "preview-delivery-" + String(deliveryIndex + 1).padStart(3, "0"), subscriptionId: deliveryIndex % 2 ? "wh-02" : "wh-01", eventId: "preview-event-" + deliveryIndex, status: deliveryIndex % 7 === 0 ? "FAILED" : deliveryIndex % 5 === 0 ? "PENDING" : "DELIVERED", attempts: deliveryIndex % 7 === 0 ? 5 : 1, responseCode: deliveryIndex % 7 === 0 ? 503 : 200, createdAt: iso(deliveryIndex * 6) });
      }
      var sms = [];
      var whatsapp = [];
      for (var messageIndex = 0; messageIndex < 18; messageIndex++) {
        sms.push({ deliveryId: "preview-sms-" + messageIndex, toPhoneNumber: "+91 98** **" + String(2000 + messageIndex), status: messageIndex % 8 === 0 ? "FAILED" : "DELIVERED", templateName: "holos_otp", createdAt: iso(messageIndex * 12) });
        whatsapp.push({ deliveryId: "preview-wa-" + messageIndex, toPhoneNumber: "+91 98** **" + String(2100 + messageIndex), status: messageIndex % 9 === 0 ? "READ" : "DELIVERED", templateName: "call_summary_ready", createdAt: iso(messageIndex * 15) });
      }
      var qaRubrics = [{ rubricId: "preview-rubric-01", name: "BFSI collections quality", version: 6, status: "PUBLISHED", criteria: [
        { key: "identity_verified", label: "Identity verified before account data", description: "Verification completes before protected data is shared.", weight: 0.25 },
        { key: "intent_resolved", label: "Resolved the stated intent", description: "The agent reaches an outcome or explains the next step.", weight: 0.2 },
        { key: "fair_practice_tone", label: "Fair-practice tone on collections", description: "No coercion, threats, or misleading claims.", weight: 0.2 },
        { key: "transcript_redaction", label: "No unredacted identifier in transcript", description: "Sensitive identifiers are never repeated or stored in clear text.", weight: 0.15 },
        { key: "recording_consent", label: "Disclosed recording and consent", description: "Recording and purpose are disclosed at the right time.", weight: 0.2 }
      ] }];
      var qaFlagged = [];
      for (var qaIndex = 0; qaIndex < 24; qaIndex++) {
        var qaScore = 58 + (qaIndex * 7) % 13;
        qaFlagged.push({ resultId: "preview-qa-" + String(qaIndex + 1).padStart(3, "0"), sessionId: calls[qaIndex % calls.length].sessionId, overallScore: qaScore, evaluatedAt: iso(qaIndex * 17), criterionResults: { identity_verified: { score: qaScore + 5, evidence: "Verification gate completed." }, transcript_redaction: { score: qaIndex % 3 === 0 ? 45 : 68, evidence: qaIndex % 3 === 0 ? "Identifier-like sequence detected." : "Transcript redaction passed." }, fair_practice_tone: { score: 72, evidence: "Neutral, policy-aligned language." } }, transcript: transcript(calls[qaIndex % calls.length].sessionId) });
      }
      var simulationPersonas = [];
      var simulationCases = [];
      var simulationRuns = [];
      var simulationResults = {};
      var simulationRegression = {};
      for (var personaIndex = 0; personaIndex < 12; personaIndex++) simulationPersonas.push({ personaId: "preview-persona-" + String(personaIndex + 1).padStart(2, "0"), name: ["Evasive but genuine", "Urgent caller", "Low-bandwidth speaker", "Privacy-conscious customer"][personaIndex % 4], description: "Synthetic BFSI caller with a distinct verification and escalation pattern.", locale: personaIndex % 3 === 0 ? "en-IN" : "hi-IN" });
      for (var caseIndex = 0; caseIndex < 72; caseIndex++) simulationCases.push({ testCaseId: "preview-case-" + String(caseIndex + 1).padStart(3, "0"), name: "Case " + String(caseIndex + 1).padStart(2, "0") + " · " + ["KYC update", "Payment hardship", "Card block", "Account inquiry"][caseIndex % 4], personaId: simulationPersonas[caseIndex % simulationPersonas.length].personaId, expectedStatus: caseIndex % 5 === 0 ? "HANDED_OFF" : "COMPLETED", createdAt: iso(60 * 24 * (caseIndex % 30)) });
      for (var runIndex = 0; runIndex < 8; runIndex++) {
        var runId = "preview-run-" + String(runIndex + 1).padStart(2, "0");
        var runResults = [];
        for (var resultIndex = 0; resultIndex < 24; resultIndex++) {
          var passed = (resultIndex + runIndex) % 6 !== 0 && (resultIndex + runIndex) % 7 !== 0;
          var resultId = runId + "-result-" + String(resultIndex + 1).padStart(2, "0");
          runResults.push({ resultId: resultId, runId: runId, testCaseId: simulationCases[(runIndex * 24 + resultIndex) % simulationCases.length].testCaseId, candidateVersionId: "card-safety-v" + (4 + runIndex), baselineVersionId: "card-safety-v3", passed: passed, baselinePassed: true, regression: !passed && resultIndex % 2 === 0, expectedStatus: "COMPLETED", actualStatus: passed ? "COMPLETED" : "FAILED", failureReason: passed ? null : (resultIndex % 2 ? "Spoken identifier refusal failed" : "Transcript redaction expectation failed"), transcript: transcript(calls[resultIndex % calls.length].sessionId), baselineTranscript: transcript(calls[resultIndex % calls.length].sessionId), durationMs: 60000 + resultIndex * 1700, createdAt: iso(resultIndex * 4) });
        }
        simulationRuns.push({ runId: runId, agentId: "card-safety", candidateVersionId: "card-safety-v" + (4 + runIndex), baselineVersionId: "card-safety-v3", personaSet: "BFSI standard (12 personas)", conversationCount: 24, status: "COMPLETED", totalCases: 24, passedCases: runResults.filter(function (item) { return item.passed; }).length, failedCases: runResults.filter(function (item) { return !item.passed; }).length, startedAt: iso(runIndex * 180), completedAt: iso(runIndex * 180 - 4) });
        simulationResults[runId] = runResults;
        simulationRegression[runId] = { runId: runId, regressions: runResults.filter(function (item) { return item.regression; }), summary: runResults.filter(function (item) { return item.regression; }).length + " regressions versus baseline." };
      }
      return { analytics: analytics, alertRules: alertRules, alertEvents: alertEvents, contacts: contacts, campaigns: campaigns, campaignSummaries: campaignSummaries, invoices: invoices, payments: [], requests: requests, webhooks: webhooks, webhookDeliveries: webhookDeliveries, sms: sms, whatsapp: whatsapp, qaPortfolio: { tenantId: tenantId, totalResults: 10000, scoredResults: 10000, averageScore: 82.6, threshold: 70, flaggedCount: 3334 }, qaFlagged: qaFlagged, qaRubrics: qaRubrics, simulationPersonas: simulationPersonas, simulationCases: simulationCases, simulationRuns: simulationRuns, simulationResults: simulationResults, simulationRegression: simulationRegression };
    }

    function agentRequest(agentId, versionId, action, method, body) {
      var list = versions[agentId] || [];
      if (!versionId && method === "GET") return json(list.map(compactVersion));
      if (!versionId && method === "POST") {
        var created = version(findAgent(agentId), "draft", list.length + 1);
        created.versionId = agentId + "-v" + (list.length + 1);
        created.graph = body.graph || created.graph;
        list.unshift(created); versions[agentId] = list;
        return json(created);
      }
      var current = list.find(function (item) { return item.versionId === versionId; }) || list[0];
      if (!current) return json({ detail: "Preview agent version not found." }, 404);
      if (action === "promote" && method === "POST") { current.status = body.target || "STAGING"; current.promotedBy = body.promotedBy || "preview.operator"; return json(current); }
      if (action === "test-sessions" && method === "POST") return json({ testSessionId: "preview-test-" + agentId });
      if (method === "PUT") { current.graph = body.graph || current.graph; return json(current); }
      return json(current);
    }

    function createAgent(body) {
      var slug = String(body.name || "new-agent").trim().toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "") || "new-agent";
      var item = agent(slug + "-" + (++id), body.name || "New agent", body.industry || "CONSUMER_SERVICES", "service_request", "#69c4d3");
      agents.push(item); versions[item.agentId] = [version(item, "draft", 1)];
      return json(item);
    }

    function previewAgentTools() {
      return previewTools.filter(function (item) { return item.enabled; }).map(function (item) {
        return {
          name: item.toolName,
          description: item.description,
          source: item.source === "CUSTOM" ? "CUSTOM" : "BUILT_IN",
          workflowKey: item.workflowKey,
          authLevel: item.authLevel,
          piiClass: item.piiClass,
          idempotency: item.idempotency,
          confirmationRequired: item.confirmationRequired,
          timeoutMs: item.timeoutMs,
          maxAttempts: item.maxAttempts,
          auditEventType: item.toolName.toUpperCase() + "_EXECUTED",
          handoffOnFailure: item.toolName === "human_handoff" || item.toolName === "card_block",
          enabled: item.enabled
        };
      });
    }

    function callRequest(path) {
      var transcriptMatch = path.match(/^\/calls\/([^/]+)\/transcript$/);
      if (transcriptMatch) return json({ entries: transcript(decodeURIComponent(transcriptMatch[1])) });
      return json({ content: calls, totalElements: calls.length, totalPages: 1, number: 0 });
    }

    function json(body, status) {
      return Promise.resolve(new Response(body == null ? null : JSON.stringify(body), { status: status || 200, headers: { "Content-Type": "application/json" } }));
    }

    function readBody(init) {
      if (!init || !init.body || typeof init.body !== "string") return {};
      try { return JSON.parse(init.body); } catch (ignore) { return {}; }
    }

    function agent(agentId, name, industry, workflowKey, tone) {
      return { agentId: agentId, name: name, industry: industry, workflowKey: workflowKey, tone: tone, createdAt: iso(60 * 24 * 40) };
    }

    function tool(toolName, description, source, protocol, workflowKey, authLevel, piiClass, idempotency, confirmationRequired, timeoutMs, maxAttempts, industries) {
      return {
        toolName: toolName,
        description: description,
        source: source,
        protocol: protocol,
        workflowKey: workflowKey,
        authLevel: authLevel,
        piiClass: piiClass,
        idempotency: idempotency,
        confirmationRequired: confirmationRequired,
        timeoutMs: timeoutMs,
        maxAttempts: maxAttempts,
        industries: industries,
        customToolId: source === "CUSTOM" ? "preview-custom-tool-01" : null,
        enabled: true
      };
    }

    function version(item, status, number) {
      return {
        versionId: item.agentId + "-v" + number,
        versionNumber: "v" + number,
        status: status === "production" ? "PRODUCTION" : "DRAFT",
        agentType: "CONVERSATION_FLOW",
        graph: {
          nodes: [
            { id: "intake", phase: "INTAKE", workflowKey: item.workflowKey },
            { id: "verify", phase: "IDENTITY", workflowKey: "customer_authentication" },
            { id: "action", phase: "ACTION", workflowKey: item.workflowKey },
            { id: "handoff", phase: "HANDOFF", workflowKey: "human_handoff" }
          ],
          edges: [{ from: "intake", to: "verify" }, { from: "verify", to: "action" }, { from: "action", to: "handoff" }]
        },
        voiceId: "nova-operations", languageCode: "en-IN", llmModel: "gpt-4o-mini",
        welcomeMessage: "Hello, you are speaking with the " + item.name + " team. How can I help?",
        whoSpeaksFirst: "AGENT", pauseBeforeSpeakingMs: 350, interruptionSensitivity: 72,
        reminderIntervalSeconds: 12, reminderCount: 2, voicemailDetectionEnabled: true,
        ivrHangupEnabled: true, dataRetentionPolicy: "DAYS_90", piiHandling: "EVERYTHING_EXCEPT_PII",
        dynamicVariables: { customer_tier: "verified", operating_region: "IN" }
      };
    }

    function findAgent(agentId) { return agents.find(function (item) { return item.agentId === agentId; }) || agents[0]; }
    function compactVersion(item) { return { versionId: item.versionId, versionNumber: item.versionNumber, status: item.status, agentType: item.agentType }; }
    function call(sessionId, callerPhoneNumber, currentIntent, status, durationSeconds, minutesAgo, escalationRequired, escalationReason) {
      return { sessionId: sessionId, callerPhoneNumber: callerPhoneNumber, currentIntent: currentIntent, status: status, durationSeconds: durationSeconds, startedAt: iso(minutesAgo), escalationRequired: escalationRequired, escalationReason: escalationReason || null };
    }

    function phoneNumbers() {
      return [
        { id: "num-01", phoneNumber: "+91 80 4567 9012", provider: "TWILIO", agentId: "card-safety" },
        { id: "num-02", phoneNumber: "+91 80 4567 9013", provider: "TWILIO", agentId: "guest-operations" },
        { id: "num-03", phoneNumber: "+91 80 4567 9014", provider: "TWILIO", agentId: "outage-desk" }
      ];
    }

    function dashboard() {
      return {
        generatedAt: iso(0), activeCalls: 3, completedCalls: 125, totalCalls: 128, escalations: 7, blockedCardCases: 4, averageHandlingTimeSeconds: 192,
        intents: { CARD_BLOCK: 34, LOAN_MISSED_PAYMENT_INQUIRY: 29, OUTAGE_REPORT: 23, CLAIM_STATUS_INQUIRY: 19, ORDER_STATUS: 15, APPOINTMENT_SCHEDULING: 8 },
        calls: calls.map(function (item) { return { sessionId: item.sessionId, callerPhoneNumber: item.callerPhoneNumber, customerId: "cust-" + item.sessionId.slice(-4), intent: item.currentIntent, status: item.status, handlingTimeSeconds: item.durationSeconds, startedAt: item.startedAt, lastToolName: item.currentIntent === "card_block" ? "card_block" : "customer_profile", lastToolReference: "ref-" + item.sessionId.slice(-4), escalationRequired: item.escalationRequired, escalationReason: item.escalationReason }; }),
        blockedCardCaseRows: [
          { caseId: "CB-2048", callSessionId: "sess-a34f", customerId: "cust-a34f", status: "BLOCKED", maskedCardReference: "**** 4242", reason: "Card reported lost", createdAt: iso(3) },
          { caseId: "CB-2031", callSessionId: "sess-j124", customerId: "cust-j124", status: "REPLACEMENT_REQUESTED", maskedCardReference: "**** 1108", reason: "Unrecognised transaction", createdAt: iso(54) }
        ],
        auditLogs: [
          { eventId: "evt-9428", type: "CardBlocked", aggregateId: "sess-a34f", status: "PUBLISHED", occurredAt: iso(3), payloadJson: "{\"case\":\"CB-2048\",\"redacted\":true}" },
          { eventId: "evt-9427", type: "CustomerAuthenticated", aggregateId: "sess-b209", status: "PUBLISHED", occurredAt: iso(8), payloadJson: "{\"channel\":\"VOICE\",\"method\":\"OTP\"}" },
          { eventId: "evt-9426", type: "AgentTransferred", aggregateId: "sess-b209", status: "PUBLISHED", occurredAt: iso(8), payloadJson: "{\"queue\":\"loan-specialists\"}" },
          { eventId: "evt-9425", type: "OutcomePresented", aggregateId: "sess-d888", status: "PUBLISHED", occurredAt: iso(22), payloadJson: "{\"intent\":\"claim_status_inquiry\"}" }
        ]
      };
    }

    function transcript(sessionId) {
      var topic = sessionId === "sess-b209" ? "I need to review my EMI payment options." : "I need help with my current service request.";
      return [
        { speaker: "Customer", redactedText: topic },
        { speaker: "Agent", redactedText: "I can help. Before I access account details, I will verify your identity through the secure code sent to your registered number." },
        { speaker: "System", redactedText: "OTP verified. Policy boundary satisfied." },
        { speaker: "Agent", redactedText: sessionId === "sess-b209" ? "I have prepared the payment-plan options and am bringing in a loan specialist with the completed context." : "Your request is resolved and the outcome has been recorded." }
      ];
    }

    function searchResults(baseId, query) {
      return [
        { score: .94, chunk: { sourceRef: baseId === "kb-policy" ? "consent-playbook-7" : "operations-handbook", content: "Verify the caller before showing any account-specific information. If the request is outside the approved tool scope, explain the next step and offer a human handoff." } },
        { score: .81, chunk: { sourceRef: "service-standards", content: "Every customer outcome is written to the audit trail with the workflow key, the responsible tool, and the reason a specialist was involved." } }
      ];
    }

    function mountPreviewChrome() {
      document.body.dataset.illustrativePreview = "true";
      var meta = document.querySelector(".product-header-meta");
      if (meta && !meta.querySelector(".workspace-preview-badge")) {
        var badge = document.createElement("span");
        badge.className = "workspace-preview-badge";
        badge.innerHTML = "<i></i> Preview data <a href=\"" + cleanUrl() + "?demo=0\">Use live view</a>";
        meta.insertBefore(badge, meta.firstChild);
      }
    }

    function cleanUrl() {
      var url = new URL(window.location.href);
      url.search = "";
      return url.pathname + url.hash;
    }

    function mountKnowledgePreview() {
      if (window.location.pathname.replace(/\.html$/, "") !== "/knowledge") return;
      window.setTimeout(function () {
        var row = document.querySelector("#kb-rows [data-kb]");
        if (row) row.click();
      }, 100);
    }

    function mountVoicePreview() {
      if (window.location.pathname !== "/voice/demo" && window.location.pathname !== "/voice-demo.html") return;
      window.setTimeout(function () {
        try {
          var transcriptEl = document.querySelector("#transcript");
          var emptyEl = document.querySelector("#transcriptEmpty");
          if (!transcriptEl || !emptyEl || transcriptEl.querySelector(".message")) return;
          emptyEl.hidden = true;
          [
            ["System", "Illustrative session loaded. Secure verification and redaction are enabled."],
            ["Customer", "I need to block my card and request a replacement."],
            ["Agent", "I have verified your identity. I am blocking the card ending 4242 and opening a replacement request."],
            ["System", "Tool completed: card_block. Audit event published."],
            ["Agent", "The card is blocked. Your replacement request is recorded as CB-2048, and a specialist will only join if you need further help."]
          ].forEach(function (message, index) { transcriptEl.appendChild(voiceMessage(message[0], message[1], index + 1)); });
          document.body.dataset.voiceState = "connected";
          var status = document.querySelector("#status"); if (status) status.textContent = "Illustrative active session";
          var dot = document.querySelector("#voiceStatusDot"); if (dot) dot.style.background = "var(--product-green)";
          document.querySelectorAll("[data-voice-stage], [data-mobile-voice-stage]").forEach(function (item) { item.classList.toggle("is-complete", true); item.classList.toggle("is-active", item.getAttribute("data-voice-stage") === "act" || item.getAttribute("data-mobile-voice-stage") === "act"); });
        } finally {
          // Product motion intentionally begins hidden. The preview mounts after
          // it, but this prevents a failed browser animation from obscuring a
          // usable local example.
          document.querySelectorAll(".product-header-inner, [data-product-reveal]").forEach(function (element) {
            element.style.opacity = "1";
            element.style.transform = "none";
            element.style.filter = "none";
          });
        }
      }, 720);
    }

    function voiceMessage(speaker, text, number) {
      var article = document.createElement("article"); article.className = "message " + speaker.toLowerCase() + " is-visible";
      article.innerHTML = "<div class=\"message-meta\"><strong>" + speaker + "</strong><span>" + String(number).padStart(2, "0") + "</span></div><div class=\"message-body\"></div>";
      article.querySelector(".message-body").textContent = text;
      return article;
    }

    function mountAgentLibrary() {
      if (window.location.pathname !== "/graph-editor.html") return;
      var root = document.querySelector("#graph-editor-root");
      if (!root || document.querySelector(".demo-agent-library")) return;
      var section = document.createElement("section");
      section.className = "demo-agent-library";
      section.innerHTML = "<div class=\"demo-agent-library-copy\"><span class=\"product-kicker\">Local starter portfolio</span><h2>Ten ready-to-configure agents.</h2><p>Each example is isolated to this preview browser. Pick one to load its versioned conversation graph into Agent Builder.</p></div><div class=\"demo-agent-grid\"></div>";
      var grid = section.querySelector(".demo-agent-grid");
      agents.forEach(function (item) {
        var button = document.createElement("button");
        button.type = "button"; button.className = "demo-agent-card"; button.dataset.agentId = item.agentId; button.style.setProperty("--demo-agent-tone", item.tone);
        button.innerHTML = "<strong>" + item.name + "</strong><span>" + item.industry.replace(/_/g, " ") + "</span>";
        button.addEventListener("click", function () { selectDemoAgent(item.agentId, button); });
        grid.appendChild(button);
      });
      root.insertAdjacentElement("afterend", section);
      // The graph editor intentionally opens with a first-run explainer. In the
      // local preview, open its safe example graph so the populated builder is
      // visible immediately rather than obscured by onboarding.
      window.setTimeout(function () {
        var exampleButton = Array.prototype.slice.call(document.querySelectorAll(".graph-editor button")).find(function (candidate) {
          return candidate.textContent.trim() === "Load an example graph";
        });
        if (exampleButton) exampleButton.click();
      }, 90);
      window.setTimeout(function () { selectDemoAgent(agents[0].agentId, grid.querySelector("button")); }, 360);
    }

    function selectDemoAgent(agentId, button) {
      document.querySelectorAll(".demo-agent-card").forEach(function (card) { card.classList.toggle("is-selected", card === button); });
      var agentSelect = Array.prototype.slice.call(document.querySelectorAll(".graph-editor select")).find(function (select) { return Array.prototype.slice.call(select.options).some(function (option) { return option.value === agentId; }); });
      if (!agentSelect) {
        var sidebarExpand = document.querySelector(".graph-editor .sidebar-expand");
        if (sidebarExpand && !sidebarExpand.dataset.demoExpanded) {
          sidebarExpand.dataset.demoExpanded = "true";
          sidebarExpand.click();
          window.setTimeout(function () { selectDemoAgent(agentId, button); }, 180);
          return;
        }
        var tenantInput = document.querySelector(".graph-editor .agent-sidebar input");
        if (tenantInput && tenantInput.value !== tenantId) {
          setNativeValue(tenantInput, tenantId);
          window.setTimeout(function () { selectDemoAgent(agentId, button); }, 180);
          return;
        }
        var listButton = Array.prototype.slice.call(document.querySelectorAll(".graph-editor button")).find(function (candidate) { return candidate.textContent.trim() === "List"; });
        if (listButton && !listButton.dataset.demoListed) {
          listButton.dataset.demoListed = "true";
          listButton.click();
        }
        window.setTimeout(function () { selectDemoAgent(agentId, button); }, 180);
        return;
      }
      setNativeValue(agentSelect, agentId);
      window.setTimeout(function () {
        var version = versions[agentId] && versions[agentId][0];
        var versionSelect = Array.prototype.slice.call(document.querySelectorAll(".graph-editor select")).find(function (select) { return version && Array.prototype.slice.call(select.options).some(function (option) { return option.value === version.versionId; }); });
        if (!versionSelect) return;
        setNativeValue(versionSelect, version.versionId);
        // "Load version" is the real button's current label -- "Load into canvas"/"Load" were
        // whatever it was called when this demo script was first written; without the real label
        // here this whole "ready-to-configure agents" library silently does nothing past setting
        // the version dropdown.
        var load = Array.prototype.slice.call(document.querySelectorAll(".graph-editor button")).find(function (candidate) {
          var text = candidate.textContent.trim();
          return text === "Load version" || text === "Load into canvas" || text === "Load";
        });
        if (load) load.click();
      }, 220);
    }

    function setNativeValue(control, value) {
      var prototype = control instanceof HTMLSelectElement ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
      var descriptor = Object.getOwnPropertyDescriptor(prototype, "value");
      if (descriptor && descriptor.set) descriptor.set.call(control, value);
      else control.value = value;
      control.dispatchEvent(new Event("input", { bubbles: true }));
      control.dispatchEvent(new Event("change", { bubbles: true }));
    }

    onReady(function () { mountPreviewChrome(); mountKnowledgePreview(); mountAgentLibrary(); });
    onLoad(mountVoicePreview);
  }
})();
