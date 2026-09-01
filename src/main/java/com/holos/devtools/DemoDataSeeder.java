package com.holos.devtools;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.AgentVersionStatus;
import com.holos.billing.BillingAccountService;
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
import com.holos.provider.telephony.TelephonyCredentialProvider;
import com.holos.provider.telephony.TenantTelephonyCredentialService;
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
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Populates 10 realistic tenants (one per {@link IndustryType}, minus one, cycled) with an agent,
 * a phone number, a telephony credential, ~1,000 completed calls each (~10,000 total) with real
 * transcripts across a spread of intents/outcomes, a campaign, and a knowledge base -- plus a
 * handful of platform-wide status incidents -- so every UI page built against real data (console,
 * operations, knowledge, billing, status, the admin compliance/incidents dashboard) has real
 * volume to render against, not just a handful of illustrative rows.
 *
 * <p>Deliberately goes through the same real services/entry points a live request would (
 * {@link SignupService}, {@link AgentVersionService}, {@link CallSessionPersistence#complete},
 * {@link CampaignService}, {@link KnowledgeBaseIngestService}, {@link SystemStatusService}) rather
 * than raw SQL or reflection -- every row this produces is exactly as valid as one a real tenant
 * would have created, just faster. Only runs under the {@code demo-seed} profile
 * ({@code --spring.profiles.active=demo-seed} or {@code SPRING_PROFILES_ACTIVE=demo-seed}); never
 * wired into any other profile, so it cannot run against a real deployment by accident.
 *
 * <p><b>Scope, honestly:</b> this covers the surfaces above. It does not seed CRM connections,
 * webhook subscriptions, QA rubric scores, post-call analysis results, SMS/WhatsApp delivery
 * history, or DLT registrations -- those are real gaps in this seeder, not claimed as covered.
 */
@Component
@Profile("demo-seed")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final int TENANT_COUNT = 10;
    /** ~10,000 calls total across the 10 tenants -- enough real call/transcript volume to check
     * call-history pagination, the dashboard's intent mix, and compliance counts under real load,
     * not just a handful of rows. Each call does a real {@link CallSessionPersistence#complete}
     * (a session upsert plus several transcript-line inserts), so seeding all of them is genuinely
     * slow -- budget a few minutes of startup time under this profile, not seconds. */
    private static final int CALLS_PER_TENANT = 1000;
    private static final int PROGRESS_LOG_EVERY = 100;

    private final SignupService signupService;
    private final BillingAccountService billingAccountService;
    private final AgentVersionService agentVersionService;
    private final TenantPhoneNumberRepository phoneNumberRepository;
    private final TenantTelephonyCredentialService telephonyCredentialService;
    private final CallSessionPersistence callSessionPersistence;
    private final CampaignService campaignService;
    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeBaseIngestService knowledgeBaseIngestService;
    private final SystemStatusService systemStatusService;

    private static final IndustryType[] INDUSTRIES = IndustryType.values();
    private static final BillingPlan[] PLANS = {BillingPlan.FREE, BillingPlan.STARTER, BillingPlan.GROWTH, BillingPlan.ENTERPRISE};
    private static final CallIntent[] INTENTS = CallIntent.values();
    private static final EscalationReason[] ESCALATION_REASONS = EscalationReason.values();

    public DemoDataSeeder(
            SignupService signupService,
            BillingAccountService billingAccountService,
            AgentVersionService agentVersionService,
            TenantPhoneNumberRepository phoneNumberRepository,
            TenantTelephonyCredentialService telephonyCredentialService,
            CallSessionPersistence callSessionPersistence,
            CampaignService campaignService,
            KnowledgeBaseService knowledgeBaseService,
            KnowledgeBaseIngestService knowledgeBaseIngestService,
            SystemStatusService systemStatusService
    ) {
        this.signupService = signupService;
        this.billingAccountService = billingAccountService;
        this.agentVersionService = agentVersionService;
        this.phoneNumberRepository = phoneNumberRepository;
        this.telephonyCredentialService = telephonyCredentialService;
        this.callSessionPersistence = callSessionPersistence;
        this.campaignService = campaignService;
        this.knowledgeBaseService = knowledgeBaseService;
        this.knowledgeBaseIngestService = knowledgeBaseIngestService;
        this.systemStatusService = systemStatusService;
    }

    @Override
    public void run(String... args) {
        log.info("demo-seed: populating {} tenants...", TENANT_COUNT);
        for (int i = 1; i <= TENANT_COUNT; i++) {
            String tenantId = "demo-tenant-%02d".formatted(i);
            try {
                seedTenant(tenantId, i);
            } catch (IllegalArgumentException alreadyExists) {
                log.info("demo-seed: {} already exists, skipping (safe to re-run)", tenantId);
            }
        }
        seedPlatformIncidents();
        log.info("demo-seed: done. Sign in at /signin.html with any demo-tenant-01..10 workspace id "
                + "and the API key logged above for it.");
    }

    private void seedTenant(String tenantId, int index) {
        IndustryType industry = INDUSTRIES[index % INDUSTRIES.length];
        String displayName = "%s Demo %02d".formatted(industry.displayName(), index);
        String ownerEmail = "owner+%s@demo.holos.example".formatted(tenantId);

        SignupResponse signup = signupService.signup(new SignupRequest(
                tenantId, displayName, industry, ownerEmail, null, null));
        log.info("demo-seed: {} created, apiKey={}", tenantId, signup.apiKey());

        BillingPlan plan = PLANS[index % PLANS.length];
        billingAccountService.ensureAccount(tenantId, plan, displayName, ownerEmail);

        AgentDefinition agent = agentVersionService.createAgent(tenantId, displayName + " Agent", industry.slug());
        AgentVersion version = agentVersionService.createSinglePromptVersion(agent,
                "You are the " + displayName + " voice agent. Be concise, verify identity before account actions, "
                        + "and hand off to a human whenever the caller asks for one.");
        agentVersionService.promote(version, AgentVersionStatus.PRODUCTION, "demo-seed");

        String phoneNumber = "+1415555%04d".formatted(1000 + index);
        TenantPhoneNumber number = new TenantPhoneNumber(
                tenantId, phoneNumber, PhoneNumberSeries.TRANSACTIONAL_1600, "twilio",
                "PN" + tenantId.replace("-", ""), displayName + " main line");
        number.bindAgent(agent.getId());
        phoneNumberRepository.save(number);

        telephonyCredentialService.connect(
                tenantId, TelephonyCredentialProvider.TWILIO,
                "AC" + tenantId.replace("-", "") + "0000000000000000".substring(0, 10),
                "demo-auth-token-" + tenantId, null, phoneNumber, null, null, null, null,
                null, "demo-seed");

        seedCalls(tenantId, phoneNumber, index);

        campaignService.create(tenantId, displayName + " Reactivation",
                List.of("+14155551201", "+14155551202", "+14155551203"), 2);

        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(tenantId, displayName + " Policies", KnowledgeBaseSourceType.TEXT);
        knowledgeBaseIngestService.ingestText(tenantId, kb.getKnowledgeBaseId(),
                "Our support hours are Monday to Saturday, 9am to 9pm. Refunds are processed within "
                        + "5-7 business days. A human agent can be requested at any point in the call.",
                "seed:policies.txt");
    }

    private void seedCalls(String tenantId, String tenantPhoneNumber, int tenantIndex) {
        long startedAt = System.currentTimeMillis();
        for (int c = 0; c < CALLS_PER_TENANT; c++) {
            String sessionId = "%s-call-%04d".formatted(tenantId, c + 1);
            CallIntent intent = INTENTS[(tenantIndex + c) % INTENTS.length];
            boolean escalate = c % 3 == 0;
            // 10,000 distinct caller numbers per tenant would overflow a plausible +1415555XXXX
            // range, so callers repeat across a realistic-sized pool instead of every call
            // inventing a brand-new never-again-seen number -- the same way a real support line
            // sees the same customers call back.
            String callerNumber = "+1415555%04d".formatted(2000 + tenantIndex * 100 + (c % 400));

            CallSession session = new CallSession(sessionId, callerNumber, tenantId);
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

            if ((c + 1) % PROGRESS_LOG_EVERY == 0) {
                log.info("demo-seed: {} -- {}/{} calls seeded", tenantId, c + 1, CALLS_PER_TENANT);
            }
        }
        long elapsedMs = System.currentTimeMillis() - startedAt;
        log.info("demo-seed: {} -- {} calls seeded in {}s", tenantId, CALLS_PER_TENANT, elapsedMs / 1000.0);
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
}
