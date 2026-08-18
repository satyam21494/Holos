package com.holos.provider.crm;

/**
 * Pushes one customer interaction to whichever CRM the tenant has connected — Zoho or LeadSquared
 * (India), HubSpot or Salesforce (Global). Deliberately push-only for this slice: a real "pull"
 * side (looking up a lead's CRM record before or during a call) would need a synchronous read path
 * wired into live orchestration, the same not-yet-built gap already named for
 * {@code com.holos.provider.sms.SmsProviderPort}'s {@code send_sms} — real, separate, deferred
 * work, not attempted here.
 */
public interface CrmSyncPort {

    void syncInteraction(CrmInteraction interaction);
}
