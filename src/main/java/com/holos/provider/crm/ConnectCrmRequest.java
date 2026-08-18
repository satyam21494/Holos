package com.holos.provider.crm;

/** {@code secondaryCredential} is LeadSquared's secretKey or Salesforce's required External ID
 * field API name; unused for HubSpot. {@code apiDomain} is unused for HubSpot (fixed API host). */
public record ConnectCrmRequest(
        CrmProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain
) {
}
