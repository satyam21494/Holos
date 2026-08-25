package com.holos.provider.crm;

/** Zoho and LeadSquared first (India); HubSpot and Salesforce second (Global) — matching the plan
 * doc's own build order for this checklist item. Which CRM a tenant uses is their own choice, not
 * something inferred from their {@code TenantMarketProfile} the way SMS/WhatsApp carrier selection
 * is. */
public enum CrmProvider {
    ZOHO,
    LEADSQUARED,
    HUBSPOT,
    SALESFORCE,
    ZENDESK,
    FRESHDESK
}
