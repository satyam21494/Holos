package com.holos.provider.whatsapp;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credentials for talking to Meta's WhatsApp Cloud API directly — no BSP in the middle.
 * {@code phoneNumberId} and {@code businessAccountId} come from the tenant's own Meta Business
 * Manager (WhatsApp Manager → Phone numbers); {@code accessToken} is a permanent token for a
 * System User with {@code whatsapp_business_messaging} permission, not a short-lived user token.
 *
 * <p>This is deliberately platform-level config, matching {@link GupshupProperties}'s own shape —
 * one Meta Business Manager account serving every tenant, not a per-tenant WhatsApp Business
 * Account. Per-tenant WABAs (a tenant bringing their own Meta account) is real, separate,
 * deferred work if a partner ever needs their own sender identity rather than sharing Holos's.
 */
@ConfigurationProperties(prefix = "agent.meta-whatsapp")
public class MetaWhatsAppCloudApiProperties {

    private String accessToken = "";
    private String phoneNumberId = "";
    private String businessAccountId = "";
    /** WhatsApp Cloud API is versioned like the rest of the Graph API; pin a version explicitly
     * rather than trusting an "unversioned" default, which Meta does not actually offer. */
    private String apiVersion = "v20.0";

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getPhoneNumberId() {
        return phoneNumberId;
    }

    public void setPhoneNumberId(String phoneNumberId) {
        this.phoneNumberId = phoneNumberId;
    }

    public String getBusinessAccountId() {
        return businessAccountId;
    }

    public void setBusinessAccountId(String businessAccountId) {
        this.businessAccountId = businessAccountId;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
        this.apiVersion = apiVersion;
    }
}
