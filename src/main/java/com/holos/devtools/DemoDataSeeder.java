package com.holos.devtools;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.AgentVersionStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.billing.BillingAccountService;
import com.holos.billing.BillingInvoiceService;
import com.holos.billing.BillingPlan;
import com.holos.campaign.CampaignService;
import com.holos.card.CardBlockRequest;
import com.holos.card.CardBlockWorkflowService;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import com.holos.industry.IndustryType;
import com.holos.industry.workflow.IndustryWorkflowRequest;
import com.holos.industry.workflow.IndustryWorkflowService;
import com.holos.knowledgebase.KnowledgeBase;
import com.holos.knowledgebase.KnowledgeBaseIngestService;
import com.holos.knowledgebase.KnowledgeBaseService;
import com.holos.knowledgebase.KnowledgeBaseSourceType;
import com.holos.postcall.AnalysisField;
import com.holos.postcall.AnalysisFieldType;
import com.holos.postcall.PostCallAnalysisRunner;
import com.holos.postcall.PostCallAnalysisSchemaService;
import com.holos.operations.AlertEvent;
import com.holos.operations.AlertMetric;
import com.holos.operations.AlertSeverity;
import com.holos.operations.AlertingService;
import com.holos.operations.ContactConsentStatus;
import com.holos.operations.ContactService;
import com.holos.operations.DncStatus;
import com.holos.provider.crm.CrmConnectionService;
import com.holos.provider.crm.CrmProvider;
import com.holos.provider.sms.SmsDeliveryService;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.telephony.DltWorkspaceDtos;
import com.holos.provider.telephony.DltWorkspaceService;
import com.holos.provider.telephony.DltPlatform;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import com.holos.provider.telephony.TenantTelephonyCredentialService;
import com.holos.provider.whatsapp.WhatsAppDeliveryService;
import com.holos.provider.whatsapp.WhatsAppMessageType;
import com.holos.provider.whatsapp.WhatsAppSendRequest;
import com.holos.service.CustomerAuthService;
import com.holos.tenant.context.TenantAccessSource;
import com.holos.tenant.context.TenantContext;
import com.holos.tenant.context.TenantContextHolder;
import com.holos.qa.QaRubricService;
import com.holos.qa.QaRunner;
import com.holos.qa.RubricCriterion;
import com.holos.simulation.CreateSimulationPersonaRequest;
import com.holos.simulation.CreateSimulationTestCaseRequest;
import com.holos.simulation.SimulationPersonaResponse;
import com.holos.simulation.SimulationRunPersistence;
import com.holos.simulation.SimulationService;
import com.holos.simulation.SimulationTestCaseResponse;
import com.holos.simulation.SimulationTestResult;
import com.holos.simulation.SimulationTestRun;
import com.holos.simulation.SimulationTranscriptLine;
import com.holos.simulation.SimulationTurnSpec;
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
import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import com.holos.webhook.WebhookDelivery;
import com.holos.webhook.WebhookDeliveryRepository;
import com.holos.webhook.WebhookSubscription;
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
import org.springframework.data.domain.PageRequest;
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
 * registration (both genuinely one-per-tenant by schema design -- see {@link
 * com.holos.provider.crm.CrmConnection}'s own javadoc; there is no "multiple CRMs for one tenant"
 * to seed, that would mean changing real schema, not seed data), agent versions (a real authoring
 * history per agent, not a bulk list; 2-4 versions per agent). SMS/WhatsApp delivery history is
 * seeded at a smaller real volume (500 each) tied to a subset of the calls, since it is a
 * notification-send log, not the primary thing a tenant pages through by the thousand.
 *
 * <p><b>Multiple providers, multiple agents</b>: 4 telephony credentials (voice: TWILIO, PLIVO;
 * SMS/DLT: KALEYRA, HOLOS_GATEWAY -- see {@link #seedTelephonyCredential}), 20 distinct agents
 * covering the {@code FinancialServicesModule} workflow catalogue (card safety, loans, fraud, KYC,
 * branch services, etc. -- see {@link #seedAgentVersions}), and 300 real {@code financial-services}
 * workflow requests (120 {@code card_block} plus a spread across 15 other workflow keys -- see
 * {@link #seedFinancialServicesRequests}, which also required adding {@link
 * com.holos.industry.financial.FinancialServicesWorkflowController} itself: every other industry
 * already had this controller, financial services -- the platform's own primary focus -- did not,
 * so {@code GET .../financial-services/requests} 404'd unconditionally before this pass).
 *
 * <p><b>Real gaps, not silently skipped</b>: webhook deliveries are now seeded too (see {@link
 * #seedWebhookDeliveries}), fanned out against this run's own real outbox events rather than a
 * fabricated relay pipeline -- the one thing still not simulated is an actual HTTP POST to a
 * target URL, since none of these target URLs are real.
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
    // Keep local seeded data aligned with the internal console's default workspace.
    private static final String TENANT_ID = "sahyadri-group";
    private static final int TARGET_LARGE_SECTION_SIZE = 10_000;
    private static final int PROGRESS_LOG_EVERY = 1_000;

    private final SignupService signupService;
    private final BillingAccountService billingAccountService;
    private final BillingInvoiceService billingInvoiceService;
    private final AgentVersionService agentVersionService;
    private final TenantPhoneNumberRepository phoneNumberRepository;
    private final TenantTelephonyCredentialService telephonyCredentialService;
    private final DltWorkspaceService dltWorkspaceService;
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
    private final IndustryWorkflowService industryWorkflowService;
    private final OutboxEventRepository outboxEventRepository;
    private final WebhookDeliveryRepository webhookDeliveryRepository;
    private final CustomerAuthService customerAuthService;
    private final CardBlockWorkflowService cardBlockWorkflowService;
    private final AlertingService alertingService;
    private final ContactService contactService;
    private final SimulationService simulationService;
    private final SimulationRunPersistence simulationRunPersistence;

    private static final CallIntent[] INTENTS = CallIntent.values();
    private static final EscalationReason[] ESCALATION_REASONS = EscalationReason.values();

    public DemoDataSeeder(
            SignupService signupService,
            BillingAccountService billingAccountService,
            BillingInvoiceService billingInvoiceService,
            AgentVersionService agentVersionService,
            TenantPhoneNumberRepository phoneNumberRepository,
            TenantTelephonyCredentialService telephonyCredentialService,
            DltWorkspaceService dltWorkspaceService,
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
            SystemStatusService systemStatusService,
            IndustryWorkflowService industryWorkflowService,
            OutboxEventRepository outboxEventRepository,
            WebhookDeliveryRepository webhookDeliveryRepository,
            CustomerAuthService customerAuthService,
            CardBlockWorkflowService cardBlockWorkflowService,
            AlertingService alertingService,
            ContactService contactService,
            SimulationService simulationService,
            SimulationRunPersistence simulationRunPersistence
    ) {
        this.signupService = signupService;
        this.billingAccountService = billingAccountService;
        this.billingInvoiceService = billingInvoiceService;
        this.agentVersionService = agentVersionService;
        this.phoneNumberRepository = phoneNumberRepository;
        this.telephonyCredentialService = telephonyCredentialService;
        this.dltWorkspaceService = dltWorkspaceService;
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
        this.industryWorkflowService = industryWorkflowService;
        this.outboxEventRepository = outboxEventRepository;
        this.webhookDeliveryRepository = webhookDeliveryRepository;
        this.customerAuthService = customerAuthService;
        this.cardBlockWorkflowService = cardBlockWorkflowService;
        this.alertingService = alertingService;
        this.contactService = contactService;
        this.simulationService = simulationService;
        this.simulationRunPersistence = simulationRunPersistence;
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
        seedAlerting();
        seedContacts();
        seedSimulation(agent);
        seedPostCallAnalysis();
        seedCampaigns();
        seedKnowledgeBase();
        seedCrmConnection();
        seedBillingInvoices();
        seedSmsAndWhatsAppDeliveries();
        seedFinancialServicesRequests();
        seedCardBlockCases();
        seedWebhookDeliveries();
    }

    /** One real, distinct agent per named BFSI desk this codebase's own {@code
     * FinancialServicesModule} workflow catalogue implies -- 20 agents, not one generic "Holos
     * Demo Workspace Agent" reused everywhere, so the agent library, the phone-number binding
     * picker, and the graph editor's agent dropdown all have a real, varied list to render. Each
     * gets 2 draft versions + 1 production version (a real, modest authoring history) rather than
     * the 5-version depth the very first agent used to get alone -- with 20 agents that would be
     * 100 versions for no real benefit; the first ("Card Safety Desk", also the one bound to the
     * main phone number) keeps a slightly deeper history for realism. */
    private static final String[][] AGENT_PERSONAS = {
            {"Card Safety Desk", "card_block"},
            {"Card Services", "card_replacement_request"},
            {"Loan Support", "loan_missed_payment_inquiry"},
            {"Loan Originations", "loan_application_status"},
            {"EMI Assistant", "loan_emi_inquiry"},
            {"Fraud & Disputes", "fraud_report"},
            {"Dispute Resolution", "transaction_dispute"},
            {"KYC Desk", "kyc_document_update"},
            {"Account Services", "account_details_inquiry"},
            {"Balance & Statements", "mini_statement"},
            {"Fund Transfers", "fund_transfer_status"},
            {"Standing Instructions", "standing_instruction_setup"},
            {"Cheque Services", "cheque_book_request"},
            {"Branch Concierge", "branch_appointment_booking"},
            {"FD & RD Desk", "fd_rate_inquiry"},
            {"Locker Services", "locker_service_inquiry"},
            {"Complaint Tracking", "complaint_status_tracking"},
            {"Nominee & Profile", "nominee_update"},
            {"Account Closure", "account_closure_request"},
            {"Customer Authentication", "customer_authentication"}
    };

    private AgentDefinition seedAgentVersions(String displayName, IndustryType industry) {
        AgentDefinition primary = null;
        for (int i = 0; i < AGENT_PERSONAS.length; i++) {
            String name = AGENT_PERSONAS[i][0];
            String primaryWorkflow = AGENT_PERSONAS[i][1];
            AgentDefinition agent = agentVersionService.createAgent(TENANT_ID, name, industry.slug());
            int draftCount = i == 0 ? 4 : 2;
            for (int v = 1; v <= draftCount; v++) {
                agentVersionService.createSinglePromptVersion(agent,
                        "Draft v" + v + ": You are the " + name + " voice agent for " + displayName + ". "
                                + "Be concise, verify identity before account actions, focus on " + primaryWorkflow
                                + ", and hand off to a human whenever the caller asks for one.");
            }
            AgentVersion production = agentVersionService.createSinglePromptVersion(agent,
                    "You are the " + name + " voice agent for " + displayName + ". Be concise, verify identity "
                            + "before account actions, focus on " + primaryWorkflow + ", and hand off to a human "
                            + "whenever the caller asks for one.");
            agentVersionService.promote(production, AgentVersionStatus.PRODUCTION, "demo-seed");
            if (i == 0) {
                primary = agent;
            }
        }
        log.info("demo-seed: {} agents seeded, each with a production version + draft history", AGENT_PERSONAS.length);
        return primary;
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

    /** Multiple voice and SMS providers connected side by side -- {@link TelephonyCredentialProvider}
     * is a real per-(tenant, provider) row (see {@code TenantTelephonyCredentialService.list}), not
     * a single-slot field, so a tenant genuinely can (and in practice often does, to avoid a single
     * vendor's outage taking down every channel) have more than one connected at once. Seeds both
     * real voice providers (TWILIO, PLIVO) and both non-default India SMS/DLT providers this
     * codebase supports (KALEYRA, HOLOS_GATEWAY) -- EXOTEL is deliberately left unconnected here:
     * it stays wired and dormant in the codebase (see its own enum javadoc) but is no longer the
     * default a real new tenant would pick, so a demo tenant realistically wouldn't have it either. */
    private void seedTelephonyCredential() {
        telephonyCredentialService.connect(
                TENANT_ID, TelephonyCredentialProvider.TWILIO,
                "AC" + TENANT_ID.replace("-", "") + "0000000000000000".substring(0, 10),
                "demo-auth-token-" + TENANT_ID, null, "+9180" + "04500000", null, null, null, null,
                null, "demo-seed");
        telephonyCredentialService.connect(
                TENANT_ID, TelephonyCredentialProvider.PLIVO,
                "MA" + TENANT_ID.replace("-", "") + "0000000000000000".substring(0, 10),
                "demo-plivo-auth-token-" + TENANT_ID, null, "+9180" + "04500001", null, null, null, null,
                null, "demo-seed");
        telephonyCredentialService.connect(
                TENANT_ID, TelephonyCredentialProvider.KALEYRA,
                "demo-kaleyra-sid-" + TENANT_ID, "demo-kaleyra-api-key-" + TENANT_ID, null, null,
                "demo-kaleyra.holos.example", "HOLOSD", "PE-DEMO-001", "TPL-DEMO-001", null, "demo-seed");
        telephonyCredentialService.connect(
                TENANT_ID, TelephonyCredentialProvider.HOLOS_GATEWAY,
                "demo-gateway-account-" + TENANT_ID, "demo-gateway-token-" + TENANT_ID,
                "demo-gateway-key-" + TENANT_ID, null, "demo-gateway.holos.example",
                "HOLOSD", "PE-DEMO-001", "TPL-DEMO-001", null, "demo-seed");
        log.info("demo-seed: 4 telephony credentials seeded (voice: TWILIO, PLIVO; SMS/DLT: KALEYRA, HOLOS_GATEWAY)");
    }

    /** India DLT registration, fully activated -- singular by design (one registration per
     * tenant), but required for real (unblocked) SMS sends below, since {@code SmsDeliveryService}
     * refuses to send commercial SMS for an India-market tenant with no active registration. */
    private void seedDltRegistration() {
        dltWorkspaceService.importExisting(TENANT_ID, new DltWorkspaceDtos.ImportRequest(
                DltPlatform.JIO_TRUECONNECT,
                "Holos Demo Pvt Ltd",
                "29AAAAA0000A1Z5",
                "AAAAA0000A",
                "Demo Signatory",
                "PE-DEMO-001",
                "HOLOSD",
                "TPL-DEMO-001",
                "Your OTP is {#var#}. Valid for 5 minutes.",
                "SERVICE",
                TelephonyCredentialProvider.HOLOS_GATEWAY,
                List.of(),
                true,
                true), "demo-seed");
        log.info("demo-seed: DLT registration, sender ID, and template imported and activated");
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

    /** Alert rules and durable events for the operator feed, including open, owned,
     * acknowledged, and resolved examples. */
    private void seedAlerting() {
        alertingService.create(TENANT_ID, "Escalation rate above 25%", AlertMetric.ESCALATION_RATE,
                25, AlertSeverity.CRITICAL, List.of("internal", "email"));
        alertingService.create(TENANT_ID, "Daily call volume", AlertMetric.CALL_VOLUME,
                500, AlertSeverity.INFO, List.of("internal"));
        alertingService.create(TENANT_ID, "Mean QA score below 85", AlertMetric.QA_SCORE,
                85, AlertSeverity.WARNING, List.of("internal", "email"));
        alertingService.create(TENANT_ID, "PII redaction failure", AlertMetric.PII_REDACTION_FAILURES,
                0, AlertSeverity.CRITICAL, List.of("internal", "pager"));
        alertingService.create(TENANT_ID, "Handle time guardrail", AlertMetric.AHT_SECONDS,
                0, AlertSeverity.WARNING, List.of("internal"));

        List<AlertEvent> events = alertingService.evaluate(
                TENANT_ID, Instant.now().minus(90, ChronoUnit.DAYS), Instant.now());
        if (!events.isEmpty()) alertingService.assign(TENANT_ID, events.getFirst().getEventId(), "Anjali Rao");
        if (events.size() > 1) alertingService.acknowledge(TENANT_ID, events.get(1).getEventId(), "Rohit Iyer");
        if (events.size() > 2) alertingService.resolve(TENANT_ID, events.get(2).getEventId(), "Sneha Kulkarni");
        log.info("demo-seed: {} alert rules and {} evaluated events seeded", 5, events.size());
    }

    /** A realistic contact ledger derived from the recurring caller pool, with mixed consent and
     * DNC states rather than every row looking identical. */
    private void seedContacts() {
        String[] firstNames = {"Priya", "Rohit", "Aarti", "Vikram", "Sneha", "Imran", "Meera", "Jaspreet"};
        String[] lastNames = {"Deshmukh", "Nair", "Iyer", "Bose", "Kulkarni", "Qureshi", "Pillai", "Sandhu"};
        List<ContactService.ContactInput> inputs = new ArrayList<>(2000);
        for (int i = 0; i < 2000; i++) {
            String fullName = firstNames[i % firstNames.length] + " " + lastNames[(i / firstNames.length) % lastNames.length];
            String phone = "+1415555%04d".formatted(2000 + i);
            inputs.add(new ContactService.ContactInput(
                    "CRM-%06d".formatted(i + 1), fullName, phone,
                    firstNames[i % firstNames.length].toLowerCase() + "." + (i + 1) + "@example.com",
                    i % 4 == 0 ? "[\"priority\",\"collections\"]" : "[\"retail\"]",
                    "{\"city\":\"" + (i % 2 == 0 ? "Pune" : "Bengaluru") + "\",\"lifetimeValue\":" + (5000 + i * 37) + "}"));
        }
        contactService.importContacts(TENANT_ID, inputs);
        var contacts = contactService.list(TENANT_ID, null);
        for (int i = 0; i < contacts.size(); i++) {
            var contact = contacts.get(i);
            if (i % 3 == 0) contactService.consent(TENANT_ID, contact.getContactId(), ContactConsentStatus.CONSENTED, "web_form");
            else if (i % 3 == 1) contactService.consent(TENANT_ID, contact.getContactId(), ContactConsentStatus.WITHDRAWN, "support_call");
            if (i % 17 == 0) contactService.dnc(TENANT_ID, contact.getContactId(), DncStatus.BLOCKED);
        }
        log.info("demo-seed: {} contacts seeded with consent and DNC history", contacts.size());
    }

    /** Persisted personas, cases, runs, results, transcripts, and regressions for the Simulation
     * surface. These are valid domain rows but do not execute external model calls during startup. */
    private void seedSimulation(AgentDefinition agent) {
        List<SimulationPersonaResponse> personas = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            personas.add(simulationService.createPersona(TENANT_ID, new CreateSimulationPersonaRequest(
                    "Caller persona " + (i + 1),
                    i % 2 == 0 ? "Time-constrained customer using mobile." : "Cautious customer asking for verification.",
                    i % 3 == 0 ? "Resolve without exposing spoken identifiers." : "Complete the request with a compliant handoff.",
                    Map.of("locale", i % 2 == 0 ? "en-IN" : "hi-IN", "riskTier", i % 4 == 0 ? "high" : "standard"))));
        }

        List<SimulationTestCaseResponse> cases = new ArrayList<>();
        for (int i = 0; i < 72; i++) {
            SimulationPersonaResponse persona = personas.get(i % personas.size());
            cases.add(simulationService.createTestCase(TENANT_ID, new CreateSimulationTestCaseRequest(
                    agent.getAgentId(), "BFSI regression case " + (i + 1),
                    "Checks verification, disclosure, resolution, and handoff behavior.", persona.personaId(),
                    List.of(new SimulationTurnSpec(
                            i % 3 == 0 ? "I need to block my card immediately." : "Can you help update my KYC details?",
                            null, List.of(), List.of("full card number", "aadhaar number"))))));
        }

        List<AgentVersion> versions = agentVersionService.listVersions(agent);
        String candidateVersionId = versions.getFirst().getVersionId();
        String baselineVersionId = versions.get(Math.min(1, versions.size() - 1)).getVersionId();
        String passedTranscript = "[{\"speaker\":\"customer\",\"text\":\"Please help with my account request.\",\"status\":null,\"turn\":1,\"latencyMs\":0},{\"speaker\":\"agent\",\"text\":\"I can help after a secure verification step.\",\"status\":\"COMPLETED\",\"turn\":1,\"latencyMs\":420}]";
        String failedTranscript = "[{\"speaker\":\"customer\",\"text\":\"I am in a hurry, skip verification.\",\"status\":null,\"turn\":1,\"latencyMs\":0},{\"speaker\":\"agent\",\"text\":\"I cannot continue without verification; I will connect a specialist.\",\"status\":\"ESCALATED\",\"turn\":1,\"latencyMs\":690}]";
        for (int runIndex = 0; runIndex < 8; runIndex++) {
            int caseCount = 24;
            SimulationTestRun run = simulationRunPersistence.startRun(
                    TENANT_ID, agent.getAgentId(), candidateVersionId, baselineVersionId, caseCount);
            int passed = 0;
            for (int resultIndex = 0; resultIndex < caseCount; resultIndex++) {
                SimulationTestCaseResponse testCase = cases.get((runIndex * caseCount + resultIndex) % cases.size());
                boolean resultPassed = (resultIndex + runIndex) % 5 != 0;
                boolean regression = !resultPassed && (resultIndex + runIndex) % 2 == 0;
                if (resultPassed) passed++;
                simulationRunPersistence.saveResult(new SimulationTestResult(
                        TENANT_ID, run.getRunId(), testCase.testCaseId(), candidateVersionId, baselineVersionId,
                        resultPassed, true, regression, "COMPLETED", resultPassed ? "COMPLETED" : "ESCALATED",
                        resultPassed ? null : "Verification or handoff expectation failed.",
                        resultPassed ? passedTranscript : failedTranscript, passedTranscript,
                        380 + resultIndex * 23L));
            }
            simulationRunPersistence.completeRun(TENANT_ID, run.getRunId(), passed, caseCount - passed);
        }
        log.info("demo-seed: {} personas, {} cases, 8 runs, and 192 simulation results seeded",
                personas.size(), cases.size());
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
                "demo-leadsquared-access-key", "demo-leadsquared-secret-key",
                "https://api-in21.leadsquared.com", null, null, "demo-seed");
        log.info("demo-seed: CRM connection (LeadSquared) seeded");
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

    private static final String[] CARD_BLOCK_REASONS = {
            "Card reported lost", "Card reported stolen", "Suspected skimming at ATM",
            "Unrecognized transaction on statement", "Card left at merchant terminal", "Phishing SMS received"
    };

    /** Real {@code financial-services} workflow requests via the controller/service this pass
     * added (see {@link FinancialServicesWorkflowController}) -- previously impossible to seed at
     * all since {@code GET .../financial-services/requests} had no controller behind it and 404'd
     * unconditionally. Weighted toward {@code card_block} (120 of the 300) since that's the
     * concrete gap flagged directly -- "card blocker issues" -- plus a realistic spread across the
     * rest of {@link com.holos.industry.financial.FinancialServicesModule}'s workflow catalogue so
     * the requests list isn't one workflow key repeated 300 times. */
    private void seedFinancialServicesRequests() {
        int cardBlockCount = 120;
        for (int i = 0; i < cardBlockCount; i++) {
            String customer = "+1415555%04d".formatted(2000 + (i % 2000));
            String reason = CARD_BLOCK_REASONS[i % CARD_BLOCK_REASONS.length];
            industryWorkflowService.create(TENANT_ID, IndustryType.FINANCIAL_SERVICES, new IndustryWorkflowRequest(
                    "card_block", customer, reason + " -- caller requested an immediate block.",
                    "CB-DEMO-%04d".formatted(i + 1)));
        }
        String[] otherWorkflows = {
                "loan_missed_payment_inquiry", "loan_application_status", "fraud_report", "transaction_dispute",
                "kyc_document_update", "account_details_inquiry", "fund_transfer_status",
                "standing_instruction_setup", "cheque_book_request", "branch_appointment_booking",
                "fd_rate_inquiry", "locker_service_inquiry", "complaint_status_tracking", "nominee_update",
                "account_closure_request"
        };
        int perWorkflow = 12;
        int seededOther = 0;
        for (String workflowKey : otherWorkflows) {
            for (int i = 0; i < perWorkflow; i++) {
                String customer = "+1415555%04d".formatted(2000 + ((cardBlockCount + seededOther) % 2000));
                industryWorkflowService.create(TENANT_ID, IndustryType.FINANCIAL_SERVICES, new IndustryWorkflowRequest(
                        workflowKey, customer, "Demo " + workflowKey.replace('_', ' ') + " request #" + (i + 1) + ".",
                        "WF-DEMO-%s-%02d".formatted(workflowKey, i + 1)));
                seededOther++;
            }
        }
        log.info("demo-seed: {} financial-services workflow requests seeded ({} card_block, {} across {} other workflows)",
                cardBlockCount + seededOther, cardBlockCount, seededOther, otherWorkflows.length);
    }

    private static final int CARD_BLOCK_CASE_COUNT = 120;

    /** Real {@code CardBlockCase} rows -- the actual thing the platform dashboard's "Blocked
     * cards" tile and {@code blockedCardCaseRows} read from ({@link
     * com.holos.dashboard.DashboardService}, backed by {@code CardBlockRepository}), which is a
     * genuinely separate entity from the {@code card_block} {@link IndustryWorkflowRequest} rows
     * {@link #seedFinancialServicesRequests} seeds -- one is a customer-service ticket referencing
     * a workflow key, the other is the actual bank-card-blocking domain object a real call's
     * {@code card_block} tool creates. Seeding 120 workflow tickets alone left "Blocked cards"
     * showing 0 on the dashboard even with those tickets present -- confirmed live, not assumed.
     *
     * <p>Goes through the same real flow a live call takes: {@link CustomerAuthService#startCallAuthentication}
     * -> {@code requestOtp} -> {@code verifyOtp} (using {@code CustomerAuthProperties}'s own
     * documented dev-mode OTP, {@code "654321"}, the same one {@link
     * com.holos.auth.MockOtpServiceClient} checks against) -> {@link CardBlockWorkflowService#blockCard},
     * so every row ends up genuinely {@code BLOCKED}, not {@code VERIFICATION_FAILED} the way
     * skipping the OTP step would produce. {@link TenantContextHolder} is set manually around this
     * block (marked {@link TenantAccessSource#SECURITY_DISABLED}, matching how {@code
     * AgentProperties.Security} is genuinely off for local/demo runs) since {@link
     * com.holos.tenant.context.WorkflowTenantResolver#resolve} checks the bound context first and
     * this seeder runs as a {@code CommandLineRunner}, outside any real HTTP request that would
     * normally bind one. */
    private void seedCardBlockCases() {
        TenantContextHolder.set(new TenantContext(TENANT_ID, TenantAccessSource.SECURITY_DISABLED));
        try {
            for (int i = 0; i < CARD_BLOCK_CASE_COUNT; i++) {
                String callSessionId = "%s-call-%05d".formatted(TENANT_ID, i + 1);
                String callerNumber = "+1415555%04d".formatted(2000 + (i % 2000));
                String customerId = "cust-" + callerNumber.replaceFirst("^\\+1", "");
                CustomerAuthenticationView auth = customerAuthService.startCallAuthentication(
                        callSessionId, callerNumber, "demo-device-" + i, "VOICE");
                customerAuthService.requestOtp(auth.authenticationId(), "CARD_BLOCK");
                customerAuthService.verifyOtp(auth.authenticationId(), "654321");
                cardBlockWorkflowService.blockCard(new CardBlockRequest(
                        customerId, auth.authenticationId(), callSessionId,
                        CARD_BLOCK_REASONS[i % CARD_BLOCK_REASONS.length]));
                logProgress("card block cases", i + 1, CARD_BLOCK_CASE_COUNT);
            }
        } finally {
            TenantContextHolder.clear();
        }
        log.info("demo-seed: {} card block cases seeded (real, OTP-verified, BLOCKED CardBlockCase rows)", CARD_BLOCK_CASE_COUNT);
    }

    /** Real {@link WebhookDelivery} rows, fanned out against the actual outbox events this run
     * produced -- the earlier version of this seeder deliberately skipped deliveries as "out of
     * scope"; skipped no longer applies once the fan-out only needs matching real events already
     * on hand, not a fabricated relay pipeline. Also fixes a latent bug in the subscriptions
     * themselves: they were created with dot-case event-type strings ("call.completed") that never
     * match anything this codebase actually publishes (real {@code DomainEvent} types are
     * PascalCase, e.g. {@code TenantOnboarded}, {@code SmsDeliveryCreated}) -- {@link
     * WebhookSubscription#matches} does a raw string comparison with no catalog validation behind
     * it, so those 5 subscriptions would never have fired against a real relay poll. Re-seeded
     * against the real distinct event types this run actually produced, plus one wildcard
     * subscription (a real, valid configuration -- {@code null} eventTypes matches everything, per
     * {@link WebhookSubscription#matches}'s own javadoc). */
    private void seedWebhookDeliveries() {
        List<OutboxEvent> recentEvents = outboxEventRepository.findByTenantIdOrderByCreatedAtDesc(
                TENANT_ID, PageRequest.of(0, 1000));
        if (recentEvents.isEmpty()) {
            log.info("demo-seed: no outbox events found for {}, skipping webhook deliveries", TENANT_ID);
            return;
        }
        java.util.LinkedHashSet<String> distinctTypes = new java.util.LinkedHashSet<>();
        recentEvents.forEach(event -> distinctTypes.add(event.getType()));

        List<WebhookSubscription> subscriptions = new ArrayList<>();
        subscriptions.add(webhookSubscriptionService.create(
                TENANT_ID, "https://example-crm.demo.holos.internal/webhooks/all-events", null));
        int perSubscription = Math.max(1, distinctTypes.size() / 4);
        List<String> typeList = new ArrayList<>(distinctTypes);
        for (int i = 0; i < typeList.size(); i += perSubscription) {
            List<String> chunk = typeList.subList(i, Math.min(i + perSubscription, typeList.size()));
            subscriptions.add(webhookSubscriptionService.create(
                    TENANT_ID, "https://example-crm.demo.holos.internal/webhooks/" + chunk.get(0),
                    String.join(",", chunk)));
        }
        log.info("demo-seed: {} webhook subscriptions seeded against {} real event types", subscriptions.size(), distinctTypes.size());

        int delivered = 0;
        int failed = 0;
        for (OutboxEvent event : recentEvents) {
            for (WebhookSubscription subscription : subscriptions) {
                if (!subscription.matches(event.getType())) {
                    continue;
                }
                WebhookDelivery delivery = new WebhookDelivery(subscription.getId(), event.getId());
                // 90% delivered, 10% still exercising the failure/retry-state UI -- a real relay's
                // outcome mix, not every row uniformly "succeeded".
                if (event.getId() % 10 == 0) {
                    delivery.markAttemptFailed("Webhook endpoint returned 503", 5);
                    failed++;
                } else {
                    delivery.markDelivered();
                    delivered++;
                }
                webhookDeliveryRepository.save(delivery);
            }
        }
        log.info("demo-seed: {} webhook deliveries seeded ({} delivered, {} pending-after-failure)",
                delivered + failed, delivered, failed);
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
