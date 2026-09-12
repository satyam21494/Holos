package com.holos.agent;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.holos.workflow.*;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Explicit sandbox steps: no insurer, messaging, calendar, or transfer clients. */
@Configuration
public class ExampleClaimWorkflows {
    @Bean LifecycleWorkflow exampleClaimIntake() { return stage("intake", "example_claim_request", "What happened to your vehicle? Use fictional details only."); }
    @Bean LifecycleWorkflow exampleClaimIdentity() { return stage("identity", "", ""); }
    @Bean LifecycleWorkflow exampleClaimPolicy() { return stage("policy", "example_policy_state", "For this scenario, is the fictional policy active or expired?"); }
    @Bean LifecycleWorkflow exampleClaimTriage() { return stage("triage", "example_damage", "Is this minor damage, or is anyone injured? Say minor or injury."); }
    @Bean LifecycleWorkflow exampleClaimEvidence() { return stage("evidence", "example_evidence", "Are the fictional damage photos ready? Say ready or missing."); }
    @Bean LifecycleWorkflow exampleClaimSchedule() { return stage("schedule", "example_visit_slot", "Choose a fictional survey slot: Friday 11 AM or Saturday 2 PM."); }
    @Bean LifecycleWorkflow exampleClaimReserve() { return stage("reserve", "example_availability", "Simulate the booking result: available or unavailable?"); }
    @Bean LifecycleWorkflow exampleClaimConsent() { return stage("consent", "example_sms_consent", "Would you like a simulated SMS confirmation? Say yes or no. Nothing will be sent."); }
    @Bean LifecycleWorkflow exampleClaimMessage() { return stage("message", "", ""); }
    @Bean LifecycleWorkflow exampleClaimClose() { return stage("close", "", ""); }
    @Bean LifecycleWorkflow exampleClaimSpecialist() { return stage("specialist", "", ""); }
    private LifecycleWorkflow stage(String key, String slot, String prompt) { return new Stage(key, slot, prompt); }

    private record Stage(String key, String slot, String prompt) implements LifecycleWorkflow {
        public String workflowKey() { return "example_claim_" + key; }
        public IndustryType industry() { return IndustryType.INSURANCE; }
        public List<String> requiredSlots() { return slot.isEmpty() ? List.of() : List.of(slot); }
        public ToolAuthLevel requiredAuthLevel() { return key.equals("intake") || key.equals("specialist") ? ToolAuthLevel.NONE : ToolAuthLevel.VERIFIED; }
        public boolean requiresConfirmation() { return key.equals("schedule"); }
        public String promptForSlot(String ignored) { return prompt; }
        public String confirmationPrompt(WorkflowContext context) { return "Confirm the fictional survey booking? This sandbox does not reserve a real appointment."; }
        public WorkflowResult act(WorkflowContext context) {
            String answer = slot.isEmpty() ? "" : context.requireSlot(slot).trim().toLowerCase(java.util.Locale.ROOT);
            return switch (key) {
                case "intake" -> done("Sandbox claim request received. Next we check verified identity.");
                case "identity" -> done("The session verification gate has passed. No sensitive identifiers need to be spoken.");
                case "policy" -> choice(answer, "active", "expired", "Fictional policy HLS-DEMO is active. Coverage is illustrative, not an insurer decision.", "The fictional policy is expired. A specialist review is required.");
                case "triage" -> choice(answer, "minor", "injury", "Minor damage scenario selected. We will check the evidence next.", "Stop the automated claim flow. If anyone is injured, seek local emergency assistance. This sandbox cannot dispatch help.");
                case "evidence" -> choice(answer, "ready", "missing", "Fictional evidence checklist complete. No documents were uploaded.", "Evidence is missing. A specialist must review the next steps.");
                case "schedule" -> {
                    if (!answer.equals("friday 11 am") && !answer.equals("saturday 2 pm")) yield WorkflowResult.needsInput(prompt, List.of(slot));
                    yield done("Fictional survey preference confirmed. Next we simulate availability.");
                }
                case "reserve" -> choice(answer, "available", "unavailable", "Sandbox survey recorded with fictional reference HLS-DEMO-48271. No real appointment was created.", "The simulated slot is unavailable. A specialist can arrange an alternative.");
                case "consent" -> choice(answer, "yes", "no", "Consent granted for an SMS preview only.", "SMS declined. No message will be sent; your sandbox reference remains available.");
                case "message" -> done("SMS preview: Your fictional survey is recorded. Reference HLS-DEMO-48271. This is a demo, not a sent message.");
                case "close" -> done("Sandbox complete. Reference HLS-DEMO-48271. No real claim, appointment, or SMS was created.");
                case "specialist" -> WorkflowResult.handedOff("Sandbox specialist fallback reached. No real transfer was placed. Review the preceding reason with an operator.", WorkflowPhase.HANDOFF);
                default -> throw new IllegalStateException("Unknown example stage");
            };
        }
        private WorkflowResult choice(String value, String yes, String no, String success, String failure) {
            if (value.equals(yes)) return done(success);
            if (value.equals(no)) return WorkflowResult.rejected(failure);
            return WorkflowResult.needsInput(prompt, List.of(slot));
        }
        private WorkflowResult done(String message) { return WorkflowResult.completed(message, null, Map.of("mode", "sandbox")); }
    }
}
