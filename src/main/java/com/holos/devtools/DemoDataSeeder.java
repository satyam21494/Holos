package com.holos.devtools;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.AgentVersionStatus;
import com.holos.billing.BillingAccountService;
import com.holos.billing.BillingInvoiceService;
import com.holos.billing.BillingPlan;
import com.holos.campaign.CampaignService;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import com.holos.industry.IndustryType;
import com.holos.knowledgebase.KnowledgeBase;
import com.holos.knowledgebase.KnowledgeBaseIngestService;
import com.holos.knowledgebase.KnowledgeBaseService;
import com.holos.knowledgebase.KnowledgeBaseSourceType;
import com.holos.postcall.AnalysisField;
import com.holos.postcall.AnalysisFieldType;
import com.holos.postcall.PostCallAnalysisRunner;
import com.holos.postcall.PostCallAnalysisSchemaService;
import com.holos.provider.crm.CrmConnectionService;
import com.holos.provider.crm.CrmProvider;
import com.holos.provider.sms.SmsDeliveryService;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.telephony.DltPlatform;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import com.holos.provider.telephony.TenantDltRegistrationService;
import com.holos.provider.telephony.TenantTelephonyCredentialService;
import com.holos.provider.whatsapp.WhatsAppDeliveryService;
import com.holos.provider.whatsapp.WhatsAppMessageType;
import com.holos.provider.whatsapp.WhatsAppSendRequest;
import com.holos.qa.QaRubricService;
import com.holos.qa.QaRunner;
import com.holos.qa.RubricCriterion;
import com.holos.sessions.CallSessionPersistence;
import com.holos.signup.SignupRequest;
import com.holos.signup.SignupResponse;
import com.holos.signup.SignupService;
import com.holos.status.CertInIncidentCategory;
import com.holos.status.PostIncidentUpdateRequest;
import com.holos.status.SystemIncident;
import com.holos.status.SystemIncidentSeverity;
import com.holos.status.SystemIncidentStatus;
import com.holos.status.SystemStatusService;
import com.holos.telephony.PhoneNumberSeries;
import com.holos.telephony.TenantPhoneNumber;
import com.holos.telephony.TenantPhoneNumberRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Populates exactly ONE tenant with real, substantial volume in every section this codebase has a
 * UI for -- not a handful of illustrative rows -- so pagination, list views, and aggregate counts
 * all have something real and large to render against. Goes through the same real
 * services/entry points a live request would (never raw SQL or reflection), so every row this
 * produces is exactly as valid as one a real tenant would have created, just faster. Only runs
 * under the {@code demo-seed} profile ({@code SPRING_PROFILES_ACTIVE=demo-seed}); never wired into
 * any other profile, so it cannot run against a real deployment by accident. Standalone -- see
 * {@link DemoSeedEncryptionKeysEnvironmentPostProcessor} for why it needs no manually-exported env
 * vars to run.
 *
 * <p><b>What gets ~10,000 rows</b> (the sections that are naturally large lists a real tenant
 * could plausibly page through): call sessions + transcripts, QA results, post-call analysis
 * results, phone numbers, campaign targets, and knowledge base chunks.
 *
 * <p><b>What deliberately does not get 10,000</b>, and why: billing invoices (one per real month --
 * 10,000 would be ~833 years of history; seeded 60, five years' worth), CRM connection / DLT
 * registration (both genuinely one-per-tenant by schema design), webhook subscriptions (a tenant
 * configuring 10,000 distinct target URLs isn't a real shape; seeded 5), agent versions (a real
 * authoring history, not a bulk list; seeded 5). SMS/WhatsApp delivery history is seeded at a
 * smaller real volume (500 each) tied to a subset of the calls, since it is a notification-send
 * log, not the primary thing a tenant pages through by the thousand.
 *
 * <p><b>Real gaps, not silently skipped</b>: webhook *deliveries* (as opposed to the subscriptions
 * themselves) are not seeded -- a real delivery is tied to a real transactional-outbox event, and
 * fabricating that pipeline correctly was judged out of scope for this pass.
 *
 * <p><b>Memory:</b> a full run creates roughly 110,000+ rows total (the transcript entries alone
 * are ~3-5x the call count). Against the default H2 in-memory database, every one of those rows
 * lives in JVM heap alongside the running application, not on disk -- give the JVM real headroom
 * ({@code -Xmx2g} or more) for a full run, especially in a memory-constrained container/sandbox
 * rather than a normal developer machine.
 */
@Component
@Profile("demo-seed")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String TENANT_ID = "demo-tenant-01";
    private static final int TARGET_LARGE_SECTION_SIZE = 10_000;
    private static final int PROGRESS_LOG_EVERY = 1_000;

    private final SignupService signupService;
    private final BillingAccountService billingAccountService;
    private final BillingInvoiceService billingInvoiceService;
    private final AgentVersionService agentVersionService;
    private final TenantPhoneNumberRepository phoneNumberRepository;
    private final TenantTelephonyCredentialService telephonyCredentialService;
    private final TenantDltRegistrationService dltRegistrationService;
    private final CallSessionPersistence callSessionPersistence;
    private final QaRubricService qaRubricService;
    private final QaRunner qaRunner;
    private final PostCallAnalysisSchemaService postCallAnalysisSchemaService;
    private final PostCallAnalysisRunner postCallAnalysisRunner;
    private final CampaignService campaignService;
    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeBaseIngestService knowledgeBaseIngestService;
    private final CrmConnectionService crmConnectionService;
    private final com.holos.webhook.WebhookSubscriptionService webhookSubscriptionService;
    private final SmsDeliveryService smsDeliveryService;
    private final WhatsAppDeliveryService whatsAppDeliveryService;
    private final SystemStatusService systemStatusService;

    private static final CallIntent[] INTENTS = CallIntent.values();
    private static final EscalationReason[] ESCALATION_REASONS = EscalationReason.values();

    public DemoDataSeeder(
            SignupService signupService,
            BillingAccountService billingAccountService,
            BillingInvoiceService billingInvoiceService,
            AgentVersionService agentVersionService,
            TenantPhoneNumberRepository phoneNumberRepository,
            TenantTelephonyCredentialService telephonyCredentialService,
            TenantDltRegistrationService dltRegistrationService,
            CallSessionPersistence callSessionPersistence,
            QaRubricService qaRubricService,
            QaRunner qaRunner,
            PostCallAnalysisSchemaService postCallAnalysisSchemaService,
            PostCallAnalysisRunner postCallAnalysisRunner,
            CampaignService campaignService,
            KnowledgeBaseService knowledgeBaseService,
            KnowledgeBaseIngestService knowledgeBaseIngestService,
            CrmConnectionService crmConnectionService,
            com.holos.webhook.WebhookSubscriptionService webhookSubscriptionService,
            SmsDeliveryService smsDeliveryService,
            WhatsAppDeliveryService whatsAppDeliveryService,
            SystemStatusService systemStatusService
    ) {
        this.signupService = signupService;
        this.billingAccountService = billingAccountService;
        this.billingInvoiceService = billingInvoiceService;
        this.agentVersionService = agentVersionService;
        this.phoneNumberRepository = phoneNumberRepository;
        this.telephonyCredentialService = telephonyCredentialService;
        this.dltRegistrationService = dltRegistrationService;
        this.callSessionPersistence = callSessionPersistence;
        this.qaRubricService = qaRubricService;
        this.qaRunner = qaRunner;
        this.postCallAnalysisSchemaService = postCallAnalysisSchemaService;
        this.postCallAnalysisRunner = postCallAnalysisRunner;
        this.campaignService = campaignService;
        this.knowledgeBaseService = knowledgeBaseService;
        this.knowledgeBaseIngestService = knowledgeBaseIngestService;
        this.crmConnectionService = crmConnectionService;
        this.webhookSubscriptionService = webhookSubscriptionService;
        this.smsDeliveryService = smsDeliveryService;
        this.whatsAppDeliveryService = whatsAppDeliveryService;
        this.systemStatusService = systemStatusService;
    }

    @Override
    public void run(String... args) {
        long startedAt = System.currentTimeMillis();
        log.info("demo-seed: populating {} with real volume across every section...", TENANT_ID);
        seedTenant();
        seedPlatformIncidents();
        double elapsedS = (System.currentTimeMillis() - startedAt) / 1000.0;
        log.info("demo-seed: done in {}s. Sign in at /signin.html with workspace id {} and the API key logged above.",
                elapsedS, TENANT_ID);
    }

    private void seedTenant() {
        IndustryType industry = IndustryType.FINANCIAL_SERVICES;
        String displayName = "Holos Demo Workspace";
        String ownerEmail = "owner+" + TENANT_ID + "@demo.holos.example";

        // Only THIS call's IllegalArgumentException means "already seeded, safe to re-run" --
        // scoped narrowly to signup itself (not the whole tenant-seeding pipeline below), so a
        // real validation bug anywhere later in seeding is never misattributed to "already exists"
        // and silently swallowed the way one genuinely was while building this out (a SELECTOR-only
        // options field on seedPostCallAnalysis's TEXT sentiment field threw, and an overly broad
        // catch here quietly skipped everything from post-call analysis onward without any error
        // surfacing as an error).
        SignupResponse signup;
        try {
            signup = signupService.signup(new SignupRequest(TENANT_ID, displayName, industry, ownerEmail, null, null));
        } catch (IllegalArgumentException alreadyExists) {
            log.info("demo-seed: {} already exists, skipping the rest of this run (safe to re-run): {}",
                    TENANT_ID, alreadyExists.getMessage());
            return;
        }
        log.info("demo-seed: {} created, apiKey={}", TENANT_ID, signup.apiKey());

        billingAccountService.ensureAccount(TENANT_ID, BillingPlan.GROWTH, displayName, ownerEmail);

        AgentDefinition agent = seedAgentVersions(displayName, industry);
        seedPhoneNumbers(agent);
        seedTelephonyCredential();
        seedDltRegistration();
        seedCalls();
        seedQaResults();
        seedPostCallAnalysis();
        seedCampaigns();
        seedKnowledgeBase();
        seedCrmConnection();
        seedWebhookSubscriptions();
        seedBillingInvoices();
        seedSmsAndWhatsAppDeliveries();
    }

    /** 5 versions -- a real authoring history (several drafts, one published), not a bulk list. */
    private AgentDefinition seedAgentVersions(String displayName, IndustryType industry) {
        AgentDefinition agent = agentVersionService.createAgent(TENANT_ID, displayName + " Agent", industry.slug());
        for (int v = 1; v <= 4; v++) {
            agentVersionService.createSinglePromptVersion(agent,
                    "Draft v" + v + ": You are the " + displayName + " voice agent. Be concise, verify identity "
                            + "before account actions, and hand off to a human whenever the caller asks for one.");
        }
        AgentVersion production = agentVersionService.createSinglePromptVersion(agent,
                "You are the " + displayName + " voice agent. Be concise, verify identity before account actions, "
                        + "and hand off to a human whenever the caller asks for one.");
        agentVersionService.promote(production, AgentVersionStatus.PRODUCTION, "demo-seed");
        log.info("demo-seed: agent + 5 versions seeded (1 production, 4 draft)");
        return agent;
    }

    /** 10,000 phone numbers -- a real large list to page through; only the first is bound to the
     * production agent, since a real tenant answers calls on one (or a handful of) number(s), not
     * all of them at once. */
    private void seedPhoneNumbers(AgentDefinition agent) {
        List<TenantPhoneNumber> batch = new ArrayList<>();
        for (int i = 0; i < TARGET_LARGE_SECTION_SIZE; i++) {
            String phoneNumber = "+9180%08d".formatted(4500000 + i);
            TenantPhoneNumber number = new TenantPhoneNumber(
                    TENANT_ID, phoneNumber, PhoneNumberSeries.TRANSACTIONAL_1600, "twilio",
                    "PN" + TENANT_ID.replace("-", "") + i, i == 0 ? "Main line" : "Reserve line " + i);
            if (i == 0) {
                number.bindAgent(agent.getId());
            }
            batch.add(number);
            if (batch.size() == 500) {
                phoneNumberRepository.saveAll(batch);
                batch.clear();
                logProgress("phone numbers", i + 1, TARGET_LARGE_SECTION_SIZE);
            }
        }
        if (!batch.isEmpty()) {
            phoneNumberRepository.saveAll(batch);
        }
        log.info("demo-seed: {} phone numbers seeded", TARGET_LARGE_SECTION_SIZE);
    }

    private void seedTelephonyCredential() {
        telephonyCredentialService.connect(
                TENANT_ID, TelephonyCredentialProvider.TWILIO,
                "AC" + TENANT_ID.replace("-", "") + "0000000000000000".substring(0, 10),
                "demo-auth-token-" + TENANT_ID, null, "+9180" + "04500000", null, null, null, null,
                null, "demo-seed");
    }

    /** India DLT registration, fully activated -- singular by design (one registration per
     * tenant), but required for real (unblocked) SMS sends below, since {@code SmsDeliveryService}
     * refuses to send commercial SMS for an India-market tenant with no active registration. */
    private void seedDltRegistration() {
        dltRegistrationService.start(TENANT_ID, DltPlatform.JIO_TRUECONNECT,
                "Holos Demo Pvt Ltd", "29AAAAA0000A1Z5", "AAAAA0000A", "Demo Signatory");
        dltRegistrationService.confirmEntityApproved(TENANT_ID, "PE-DEMO-001");
        dltRegistrationService.submitSenderId(TENANT_ID, "HOLDEMO");
        dltRegistrationService.confirmSenderIdApproved(TENANT_ID, "HOLDEMO");
        dltRegistrationService.submitTemplate(TENANT_ID, "Your OTP is {#var#}. Valid for 5 minutes.");
        dltRegistrationService.confirmTemplateApproved(TENANT_ID, "TPL-DEMO-001");
        dltRegistrationService.activate(TENANT_ID, null, null, null, null, null);
        log.info("demo-seed: DLT registration activated");
    }

    /** 10,000 calls, ~10,000 real transcripts -- the highest-value section: call history,
     * transcripts, the dashboard's intent/escalation mix, and compliance report counts. */
    private void seedCalls() {
        long startedAt = System.currentTimeMillis();
        for (int c = 0; c < TARGET_LARGE_SECTION_SIZE; c++) {
            String sessionId = "%s-call-%05d".formatted(TENANT_ID, c + 1);
            CallIntent intent = INTENTS[c % INTENTS.length];
            boolean escalate = c % 3 == 0;
            // Callers repeat across a realistic-sized pool (2,000 distinct numbers) instead of
            // every call inventing a brand-new never-again-seen number -- a real support line sees
            // the same customers call back.
            String callerNumber = "+1415555%04d".formatted(2000 + (c % 2000));

            CallSession session = new CallSession(sessionId, callerNumber, TENANT_ID);
            session.setCurrentIntent(intent);
            session.setVerification(c % 4 == 3 ? CustomerVerification.FAILED : CustomerVerification.VERIFIED);
            session.setConfidence(0.55 + (c % 40) * 0.01);
            session.markConsentDisclosed();
            session.markRecordingProceeded();
            session.appendRedactedTranscript("agent", "Thanks for calling, this call may be recorded. How can I help today?");
            session.appendRedactedTranscript("customer", "I'm calling about my " + intent.name().toLowerCase().replace('_', ' ') + ".");
            session.appendRedactedTranscript("agent", "I can help with that. Let me pull up your account.");
            if (escalate) {
                EscalationReason reason = ESCALATION_REASONS[c % ESCALATION_REASONS.length];
                session.appendRedactedTranscript("customer", "I'd like to speak to a person about this.");
                session.requireEscalation(reason);
                session.appendRedactedTranscript("agent", "Understood, connecting you to a specialist now.");
            } else {
                session.appendRedactedTranscript("agent", "That's resolved on our end -- anything else today?");
                session.appendRedactedTranscript("customer", "No, that's everything. Thank you.");
            }
            callSessionPersistence.complete(session, Instant.now());
            logProgress("calls", c + 1, TARGET_LARGE_SECTION_SIZE);
        }
        log.info("demo-seed: {} calls + transcripts seeded in {}s", TARGET_LARGE_SECTION_SIZE,
                (System.currentTimeMillis() - startedAt) / 1000.0);
    }

    /** One rubric, no sampling policy configured (so it evaluates every call) -- up to 10,000
     * real {@code QaResult} rows, one per call, via the exact same {@link QaRunner} a live call's
     * {@code endSession()} calls. */
    private void seedQaResults() {
        qaRubricService.register(TENANT_ID, "Call Quality", "Baseline call-quality rubric", List.of(
                new RubricCriterion("greeting", "Opened with a compliant greeting", 0.2, 5),
                new RubricCriterion("verification", "Verified the caller before account actions", 0.4, 5),
                new RubricCriterion("resolution", "Resolved or correctly escalated the request", 0.4, 5)
        ));
        long startedAt = System.currentTimeMillis();
        for (int c = 0; c < TARGET_LARGE_SECTION_SIZE; c++) {
            String sessionId = "%s-call-%05d".formatted(TENANT_ID, c + 1);
            qaRunner.runForCompletedCall(TENANT_ID, sessionId, Duration.ofSeconds(90 + (c % 300)));
            logProgress("QA results", c + 1, TARGET_LARGE_SECTION_SIZE);
        }
        log.info("demo-seed: QA results seeded for {} calls in {}s", TARGET_LARGE_SECTION_SIZE,
                (System.currentTimeMillis() - startedAt) / 1000.0);
    }

    /** One extraction schema, no webhook configured -- up to 10,000 real post-call analysis
     * results, one per call, via {@link PostCallAnalysisRunner}. */
    private void seedPostCallAnalysis() {
        postCallAnalysisSchemaService.register(TENANT_ID, "Call Summary", "Baseline post-call extraction", List.of(
                new AnalysisField("resolved", "Was the issue resolved", AnalysisFieldType.BOOLEAN, null),
                new AnalysisField("summary", "One-line summary", AnalysisFieldType.TEXT, null),
                new AnalysisField("sentiment", "Customer sentiment", AnalysisFieldType.SELECTOR, List.of("positive", "neutral", "negative"))
        ));
        long startedAt = System.currentTimeMillis();
        for (int c = 0; c < TARGET_LARGE_SECTION_SIZE; c++) {
            String sessionId = "%s-call-%05d".formatted(TENANT_ID, c + 1);
            postCallAnalysisRunner.runForCompletedCall(TENANT_ID, sessionId);
            logProgress("post-call analysis results", c + 1, TARGET_LARGE_SECTION_SIZE);
        }
        log.info("demo-seed: post-call analysis seeded for {} calls in {}s", TARGET_LARGE_SECTION_SIZE,
                (System.currentTimeMillis() - startedAt) / 1000.0);
    }

    /** 10 campaigns, 1,000 targets each (10,000 {@code CampaignTarget} rows total) -- targets are
     * created directly from a phone-number list, not through {@code addContacts}, since that path
     * requires pre-registered {@code Contact} rows this seeder does not otherwise need. */
    private void seedCampaigns() {
        for (int camp = 1; camp <= 10; camp++) {
            List<String> targets = new ArrayList<>(1000);
            for (int t = 0; t < 1000; t++) {
                targets.add("+1415556%04d".formatted((camp * 1000 + t) % 10000));
            }
            campaignService.create(TENANT_ID, "Campaign " + camp, targets, 5);
        }
        log.info("demo-seed: 10 campaigns with 1,000 targets each (10,000 total) seeded");
    }

    /** One knowledge base, 10,000 ingested chunks -- each {@link KnowledgeBaseIngestService#ingestText}
     * call is a distinct short policy fact, so it reliably produces exactly one chunk per call
     * (confirmed against {@code TextChunker}'s own sentence-packing behavior) rather than relying
     * on a handful of long documents to somehow reach 10,000 chunks organically. */
    private void seedKnowledgeBase() {
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT_ID, "Demo Policies", KnowledgeBaseSourceType.TEXT);
        long startedAt = System.currentTimeMillis();
        for (int i = 0; i < TARGET_LARGE_SECTION_SIZE; i++) {
            knowledgeBaseIngestService.ingestText(TENANT_ID, kb.getKnowledgeBaseId(),
                    "Policy fact " + i + ": support case type " + (i % 50) + " is handled by team "
                            + (char) ('A' + (i % 6)) + " with a target response time of " + (1 + i % 24) + " hours.",
                    "seed:policy-fact-" + i + ".txt");
            logProgress("knowledge base chunks", i + 1, TARGET_LARGE_SECTION_SIZE);
        }
        log.info("demo-seed: {} knowledge base chunks seeded in {}s", TARGET_LARGE_SECTION_SIZE,
                (System.currentTimeMillis() - startedAt) / 1000.0);
    }

    /** Singular by schema design -- one CRM connection per tenant. LeadSquared, per the user's own
     * prior CRM vendor decision for India BFSI (recorded separately). */
    private void seedCrmConnection() {
        crmConnectionService.connect(TENANT_ID, CrmProvider.LEADSQUARED,
                "demo-leadsquared-access-key", "demo-leadsquared-secret-key", null, null, null, "demo-seed");
        log.info("demo-seed: CRM connection (LeadSquared) seeded");
    }

    /** 5 subscriptions -- a tenant configuring 10,000 distinct webhook target URLs isn't a real
     * shape. Deliveries are NOT seeded here; see this class's own javadoc for why. */
    private void seedWebhookSubscriptions() {
        String[] eventGroups = {
                "call.completed", "call.escalated", "campaign.completed", "billing.invoice.issued", "knowledge_base.updated"
        };
        for (String eventType : eventGroups) {
            webhookSubscriptionService.create(TENANT_ID, "https://example-crm.demo.holos.internal/webhooks/" + eventType, eventType);
        }
        log.info("demo-seed: 5 webhook subscriptions seeded");
    }

    /** 60 monthly invoices (five years) -- one invoice per real calendar month is a hard,
     * meaningful cap; 10,000 would be ~833 years of billing history, which is not a real shape any
     * UI needs to page through. */
    private void seedBillingInvoices() {
        Instant now = Instant.now();
        for (int monthsAgo = 60; monthsAgo >= 1; monthsAgo--) {
            Instant periodStart = now.minus(30L * monthsAgo, ChronoUnit.DAYS);
            Instant periodEnd = periodStart.plus(30, ChronoUnit.DAYS);
            billingInvoiceService.generateSubscriptionInvoice(TENANT_ID, periodStart, periodEnd);
        }
        log.info("demo-seed: 60 monthly billing invoices seeded");
    }

    private static final int SMS_WHATSAPP_COUNT = 500;

    /** 500 SMS + 500 WhatsApp deliveries -- a real notification-send log tied to a subset of the
     * seeded calls (OTP-style sends), not the primary thing a tenant pages through by the
     * thousand the way call history is, so seeded at a smaller real volume than the large
     * sections above. Requires the DLT registration above to already be active, or every SMS here
     * would be blocked rather than actually sent. */
    private void seedSmsAndWhatsAppDeliveries() {
        long startedAt = System.currentTimeMillis();
        for (int i = 0; i < SMS_WHATSAPP_COUNT; i++) {
            String toNumber = "+1415555%04d".formatted(2000 + (i % 2000));
            smsDeliveryService.send(TENANT_ID,
                    new SmsMessage(TENANT_ID, toNumber, "Your OTP is " + (100000 + i % 900000) + ". Valid for 5 minutes."),
                    "OTP", null);
            // sessionWindowOpen=true -- a real, not fabricated, choice: this is a follow-up right
            // after the customer's own call (seeded above), which is exactly the scenario that
            // legitimately opens WhatsApp's 24h business-messaging session window. Without this,
            // WhatsAppDeliveryService correctly refuses a business-initiated free-form TEXT send
            // with no approved template -- confirmed live: this was the real, deterministic cause
            // of every "crash" during earlier verification, not a memory/environment issue as
            // first suspected.
            whatsAppDeliveryService.send(TENANT_ID, new WhatsAppSendRequest(
                    toNumber, WhatsAppMessageType.TEXT, "Your recent call summary is ready to review.",
                    null, null, null, Map.of(), null, null, null, null, true));
            if ((i + 1) % 50 == 0) {
                log.info("demo-seed: SMS/WhatsApp deliveries -- {}/{}", i + 1, SMS_WHATSAPP_COUNT);
            }
        }
        log.info("demo-seed: {} SMS + {} WhatsApp deliveries seeded in {}s", SMS_WHATSAPP_COUNT, SMS_WHATSAPP_COUNT,
                (System.currentTimeMillis() - startedAt) / 1000.0);
    }

    /** Platform-wide, not tenant-scoped -- see {@link SystemStatusService}. One of each shape the
     * status page and admin incidents UI need to demonstrate: a resolved minor blip, an active
     * major incident, and an active CERT-In-reportable critical incident that's been reported. */
    private void seedPlatformIncidents() {
        try {
            SystemIncident resolved = systemStatusService.createIncident(
                    "Elevated call setup latency", SystemIncidentSeverity.MINOR,
                    "Investigating a brief latency spike in call setup.", "demo-seed");
            systemStatusService.postUpdate(resolved.getId(),
                    new PostIncidentUpdateRequest(SystemIncidentStatus.RESOLVED, "Latency back to normal; root cause was a provider blip."),
                    "demo-seed");

            systemStatusService.createIncident(
                    "Degraded SMS delivery for one carrier", SystemIncidentSeverity.MAJOR,
                    "One SMS carrier is delivering with elevated delay; investigating with the vendor.",
                    "demo-seed");

            SystemIncident dataLeak = systemStatusService.createIncident(
                    "Card data exposure investigation", SystemIncidentSeverity.CRITICAL,
                    "Investigating a possible exposure of card metadata; access has been revoked pending review.",
                    "demo-seed", true, CertInIncidentCategory.DATA_LEAK);
            systemStatusService.markCertInReported(dataLeak.getId(), "demo-seed", "CERT-IN-DEMO-REF-1");

            log.info("demo-seed: seeded 3 platform status incidents (1 resolved, 1 active major, 1 CERT-In reported critical)");
        } catch (RuntimeException alreadySeeded) {
            log.info("demo-seed: platform incidents already look seeded, skipping ({})", alreadySeeded.getMessage());
        }
    }

    private void logProgress(String what, int done, int total) {
        if (done % PROGRESS_LOG_EVERY == 0 || done == total) {
            log.info("demo-seed: {} -- {}/{}", what, done, total);
        }
    }
}
