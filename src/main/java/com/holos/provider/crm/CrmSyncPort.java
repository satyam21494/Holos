package com.holos.provider.crm;

/**
 * Pushes one customer interaction to whichever CRM or support desk the tenant has connected — Zoho
 * or LeadSquared (India CRM), HubSpot or Salesforce (Global CRM), Zendesk or Freshdesk (support
 * desk ticketing — a materially different object model, a ticket rather than a lead/contact+note,
 * reusing this same port; see the L5 finding in docs/post-pr60-production-readiness-review.md for
 * why the naming here still says "CRM" alone). Deliberately push-only for this slice: a real "pull"
 * side (looking up a lead's CRM record before or during a call) would need a synchronous read path
 * wired into live orchestration, the same not-yet-built gap already named for
 * {@code com.holos.provider.sms.SmsProviderPort}'s {@code send_sms} — real, separate, deferred
 * work, not attempted here.
 */
public interface CrmSyncPort {

    void syncInteraction(CrmInteraction interaction);
}
