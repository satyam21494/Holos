package com.holos.provider.crm;

/** {@code secondaryCredential} is LeadSquared's secretKey; unused for Zoho/HubSpot/Salesforce (all
 * three resolve existing records by searching/querying a standard phone field instead of an
 * upsert-by-special-field call — see {@link CrmConnection}'s own javadoc) and for Zendesk/Freshdesk.
 * {@code apiDomain} is unused for HubSpot (fixed API host). {@code activityConfig} is currently
 * LeadSquared-only: the numeric {@code ActivityEvent} code to post interaction summaries under (see
 * {@link CrmConnection#getActivityConfig()}); leave it null to upsert leads without activity
 * logging, or for every other provider. Every field beyond {@code provider}/{@code accessToken} is
 * optional now that Zoho/HubSpot/Salesforce/LeadSquared all work from an access token alone. */
public record ConnectCrmRequest(
        CrmProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain,
        String activityConfig,
        // C4: only used as the rotation-audit actor when no real authenticated principal is
        // present (agent.security.enabled=false deployments/tests) -- AuthenticatedActor always
        // prefers the real one. Optional; a real deployment never needs to set this.
        String rotatedBy
) {
}
