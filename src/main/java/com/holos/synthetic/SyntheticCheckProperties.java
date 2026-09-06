package com.holos.synthetic;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link SyntheticTransactionCheckJob}. See that class's own javadoc for the reasoning
 * behind each field; this is deliberately its own {@code @ConfigurationProperties} class rather
 * than more nesting inside the already-large {@code AgentProperties}, the same choice
 * {@code KnowledgeBaseResyncProperties} made for the same reason. */
@ConfigurationProperties(prefix = "agent.synthetic-check")
public class SyntheticCheckProperties {

    private boolean enabled = false;

    /** Which tenant's provider routing to exercise -- {@code MarketRoutedSmsProviderPort} and
     * {@code MarketRoutedWhatsAppProviderPort} both key their India/Global vendor choice off this
     * tenant id's own {@code TenantMarketProfile}, and {@code TenantRoutedCrmSyncPort} keys off
     * this tenant's own connected {@code CrmConnection}. A real tenant with real provider
     * credentials already connected -- an internal canary account, not a customer's. */
    private String tenantId = "";

    /** Real phone number the synthetic SMS is sent to. Blank (default) skips the SMS check
     * entirely -- deliberate, so a partial rollout (SMS flipped to real, WhatsApp still mock) does
     * not have to configure a check for a channel not worth checking yet. */
    private String smsRecipient = "";

    /** Real phone number the synthetic WhatsApp message is sent to. Same blank-skips reasoning as
     * {@link #smsRecipient}. */
    private String whatsAppRecipient = "";

    /** Real phone number the synthetic CRM interaction is logged against (upserted as a
     * contact/lead by phone, per {@code CrmSyncPort}'s own javadoc). Blank skips the CRM check. */
    private String crmContactPhoneNumber = "";

    /** Display name attached to the synthetic CRM contact -- cosmetic only, but a recognizable one
     * (not a random string) makes the canary record obvious to anyone who stumbles on it in the
     * real CRM. */
    private String crmContactName = "Holos Synthetic Check";

    /** How often the sweep runs. Default daily: frequent enough that a vendor-side break is caught
     * within a day, infrequent enough not to spam a real canary phone number or WhatsApp inbox
     * hourly for months. A6 itself frames weekly or per-deploy as equally reasonable -- tune this,
     * or trigger {@link SyntheticTransactionCheckJob#sweep} from a CI post-deploy step instead of
     * this scheduler, per that same framing. */
    private Duration sweepInterval = Duration.ofDays(1);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getSmsRecipient() {
        return smsRecipient;
    }

    public void setSmsRecipient(String smsRecipient) {
        this.smsRecipient = smsRecipient;
    }

    public String getWhatsAppRecipient() {
        return whatsAppRecipient;
    }

    public void setWhatsAppRecipient(String whatsAppRecipient) {
        this.whatsAppRecipient = whatsAppRecipient;
    }

    public String getCrmContactPhoneNumber() {
        return crmContactPhoneNumber;
    }

    public void setCrmContactPhoneNumber(String crmContactPhoneNumber) {
        this.crmContactPhoneNumber = crmContactPhoneNumber;
    }

    public String getCrmContactName() {
        return crmContactName;
    }

    public void setCrmContactName(String crmContactName) {
        this.crmContactName = crmContactName;
    }

    public Duration getSweepInterval() {
        return sweepInterval;
    }

    public void setSweepInterval(Duration sweepInterval) {
        this.sweepInterval = sweepInterval;
    }
}
