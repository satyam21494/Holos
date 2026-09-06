package com.holos.synthetic;

import com.holos.observability.OperationalMetrics;
import com.holos.provider.crm.CrmInteraction;
import com.holos.provider.crm.CrmSyncPort;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.provider.whatsapp.WhatsAppMessage;
import com.holos.provider.whatsapp.WhatsAppProviderPort;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * A6 in {@code docs/production-launch-roadmap.md}: "stand up a recurring synthetic-transaction
 * check against each live provider in use — one real SMS, one real WhatsApp send, one real CRM
 * write, checked automatically — so a vendor-side API change is caught before a customer hits it."
 *
 * <p>Everything Track F's own tests prove is wire-format correctness against a local fake HTTP
 * server (F1's own framing: "structurally missing... none of them prove behavior against a real
 * vendor account"). This job is the one thing that closes that gap on an ongoing basis, not just
 * once at integration time: a vendor rotating an API version, tightening a rate limit, or changing
 * a response envelope shows up here, on a schedule, before a real customer's call/message/CRM
 * write hits the same break.
 *
 * <p>Calls {@link SmsProviderPort}/{@link WhatsAppProviderPort}/{@link CrmSyncPort} directly —
 * whichever single implementation is actually wired via {@code agent.provider.sms/whatsapp/crm}
 * (mock, or a real vendor once A2 has flipped it) — deliberately bypassing any customer-facing
 * delivery-ledger/OTP-channel wrapper. This checks "does the underlying vendor call still work,"
 * not the full customer-facing business pipeline; those are two different, both real, questions,
 * and only the first one is this job's job.
 *
 * <p>Each of the three channels is independently configured, independently attempted, and
 * independently metered ({@link OperationalMetrics#recordSyntheticCheckResult}) — a channel whose
 * recipient property is left blank is silently skipped, and a failure on one channel never
 * prevents the other two from being attempted, the same "one bad item does not sink the sweep"
 * shape {@code BillingRenewalJob}/{@code KnowledgeBaseResyncScheduler} already use.
 *
 * <p><b>Disabled by default</b> — the same reasoning as every other real, cost- or
 * traffic-incurring scheduled job in this codebase ({@code BillingRenewalJob},
 * {@code CampaignDispatcher}, {@code KnowledgeBaseResyncScheduler}): this sends real messages
 * through a real vendor account and writes a real CRM record, and should not fire without an
 * operator deliberately configuring a canary tenant and opting in. While every provider is still
 * {@code mock} (the default), enabling this is harmless but also not meaningful yet — mock ports
 * never fail — so there's nothing to actually turn on until at least one provider from A2 is real.
 *
 * <p><b>Known limitation</b>, stated plainly rather than glossed over: the "dead man's switch" gauge
 * ({@code bank_voice_agent_synthetic_check_last_success_epoch_seconds}) only exists once a channel
 * has succeeded at least once (see that gauge's own javadoc for why). A channel that is configured
 * but has never once succeeded — broken from the very first sweep — produces failure-counter
 * increments but no stale-gauge alert; {@code HolosSyntheticCheckFailure} in
 * {@code infra/observability/alerts.yml} is what catches that case instead.
 */
@Component
@ConditionalOnProperty(prefix = "agent.synthetic-check", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(SyntheticCheckProperties.class)
public class SyntheticTransactionCheckJob {

    private static final Logger log = LoggerFactory.getLogger(SyntheticTransactionCheckJob.class);

    private final SyntheticCheckProperties properties;
    private final SmsProviderPort smsProviderPort;
    private final WhatsAppProviderPort whatsAppProviderPort;
    private final CrmSyncPort crmSyncPort;
    private final OperationalMetrics metrics;

    public SyntheticTransactionCheckJob(
            SyntheticCheckProperties properties,
            SmsProviderPort smsProviderPort,
            WhatsAppProviderPort whatsAppProviderPort,
            CrmSyncPort crmSyncPort,
            OperationalMetrics metrics
    ) {
        this.properties = properties;
        this.smsProviderPort = smsProviderPort;
        this.whatsAppProviderPort = whatsAppProviderPort;
        this.crmSyncPort = crmSyncPort;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${agent.synthetic-check.sweep-interval:P1D}")
    public void sweep() {
        checkSms();
        checkWhatsApp();
        checkCrm();
    }

    private void checkSms() {
        if (blank(properties.getSmsRecipient())) {
            log.debug("Synthetic SMS check skipped -- no recipient configured.");
            return;
        }
        try {
            smsProviderPort.send(new SmsMessage(
                    properties.getTenantId(),
                    properties.getSmsRecipient(),
                    "Holos synthetic check " + Instant.now() + " -- automated, no reply needed."
            ));
            metrics.recordSyntheticCheckResult("sms", true);
        } catch (RuntimeException ex) {
            log.warn("Synthetic SMS check failed: {}", ex.getMessage());
            metrics.recordSyntheticCheckResult("sms", false);
        }
    }

    private void checkWhatsApp() {
        if (blank(properties.getWhatsAppRecipient())) {
            log.debug("Synthetic WhatsApp check skipped -- no recipient configured.");
            return;
        }
        try {
            whatsAppProviderPort.send(WhatsAppMessage.text(
                    properties.getTenantId(),
                    properties.getWhatsAppRecipient(),
                    "Holos synthetic check " + Instant.now() + " -- automated, no reply needed."
            ));
            metrics.recordSyntheticCheckResult("whatsapp", true);
        } catch (RuntimeException ex) {
            log.warn("Synthetic WhatsApp check failed: {}", ex.getMessage());
            metrics.recordSyntheticCheckResult("whatsapp", false);
        }
    }

    private void checkCrm() {
        if (blank(properties.getCrmContactPhoneNumber())) {
            log.debug("Synthetic CRM check skipped -- no contact phone number configured.");
            return;
        }
        try {
            crmSyncPort.syncInteraction(new CrmInteraction(
                    properties.getTenantId(),
                    properties.getCrmContactPhoneNumber(),
                    properties.getCrmContactName(),
                    "Automated synthetic check -- confirms the real CRM write path is still working.",
                    Instant.now()
            ));
            metrics.recordSyntheticCheckResult("crm", true);
        } catch (RuntimeException ex) {
            log.warn("Synthetic CRM check failed: {}", ex.getMessage());
            metrics.recordSyntheticCheckResult("crm", false);
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
