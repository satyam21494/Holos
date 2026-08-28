package com.holos.provider.crm;

/** {@code secondaryCredential} is LeadSquared's secretKey or Salesforce's required External ID
 * field API name; unused for HubSpot. {@code apiDomain} is unused for HubSpot (fixed API host).
 * {@code activityConfig} is currently LeadSquared-only: the numeric {@code ActivityEvent} code to
 * post interaction summaries under (see {@link CrmConnection#getActivityConfig()}); leave it null
 * to upsert leads without activity logging, or for every other provider. */
public record ConnectCrmRequest(
        CrmProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain,
        String activityConfig
) {
}
