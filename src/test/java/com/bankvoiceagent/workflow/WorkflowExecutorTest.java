package com.bankvoiceagent.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tools.ToolAuthLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The executor owns the phase ordering, so these assert the guarantees a workflow author gets for
 * free — particularly that nothing external is touched before identity and validation pass.
 */
class WorkflowExecutorTest {

    private List<DomainEvent> published;
    private WorkflowExecutor executor;

    @BeforeEach
    void setUp() {
        published = new ArrayList<>();
        executor = new WorkflowExecutor(published::add);
    }

    @Test
    void asksForMissingInputBeforeAnythingElseHappens() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        WorkflowResult result = executor.run(workflow, context(CustomerVerification.VERIFIED, Map.of()));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);
        assertThat(result.missingSlots()).containsExactly("value");
        assertThat(workflow.validated).isFalse();
        assertThat(workflow.lookedUp).isFalse();
        assertThat(workflow.acted).isFalse();
    }

    @Test
    void requiresIdentityBeforeLookupOrAction() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.PHONE_MATCHED, Map.of("value", "42")));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
        // The important part: no external system was consulted for an unverified caller.
        assertThat(workflow.lookedUp).isFalse();
        assertThat(workflow.acted).isFalse();
    }

    @Test
    void validatesBeforeTouchingAnExternalSystem() {
        RecordingWorkflow workflow = new RecordingWorkflow();
        workflow.validationProblems = List.of("that value is not plausible");

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")));

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).isEqualTo("that value is not plausible");
        assertThat(workflow.lookedUp).isFalse();
        assertThat(workflow.acted).isFalse();
    }

    @Test
    void requiresConfirmationBeforeActing() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        assertThat(workflow.acted).isFalse();
    }

    @Test
    void actsOnlyOnceEveryGateHasPassed() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")).confirmed());

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(workflow.acted).isTrue();
    }

    @Test
    void aReadOnlyWorkflowFinishesAtLookupWithoutActing() {
        RecordingWorkflow workflow = new RecordingWorkflow();
        workflow.lookupResult = Optional.of(
                WorkflowResult.completed("here is your status", null, Map.of()));

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")));

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(workflow.acted).isFalse();
    }

    @Test
    void anExceptionBecomesAHandoffRatherThanReachingTheCustomer() {
        RecordingWorkflow workflow = new RecordingWorkflow();
        workflow.explodeOnAct = true;

        WorkflowResult result = executor.run(
                workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")).confirmed());

        assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
        assertThat(result.spokenMessage()).doesNotContain("Exception").doesNotContain("null");
    }

    @Test
    void everyTerminalOutcomeIsAudited() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        // Runs that did not complete are the ones a reviewer needs most.
        executor.run(workflow, context(CustomerVerification.PHONE_MATCHED, Map.of("value", "42")));
        workflow.validationProblems = List.of("nope");
        executor.run(workflow, context(CustomerVerification.VERIFIED, Map.of("value", "42")));

        assertThat(published).hasSize(2);
        assertThat(published).allSatisfy(event -> {
            assertThat(event.type()).isEqualTo("WorkflowRunCompleted");
            assertThat(event.tenantId()).isEqualTo("metro-water");
        });
        assertThat(published.get(0).payload()).containsEntry("status", "NEEDS_VERIFICATION");
        assertThat(published.get(1).payload()).containsEntry("status", "REJECTED");
    }

    @Test
    void auditEventsDoNotCarrySlotValues() {
        RecordingWorkflow workflow = new RecordingWorkflow();

        executor.run(workflow, context(CustomerVerification.VERIFIED, Map.of("value", "supersecret")).confirmed());

        assertThat(published.get(0).payload().values()).noneMatch(value -> value.contains("supersecret"));
    }

    private WorkflowContext context(CustomerVerification verification, Map<String, String> slots) {
        return new WorkflowContext("metro-water", "call-1", "cust-1", verification, false, slots);
    }

    private static final class RecordingWorkflow implements LifecycleWorkflow {
        private boolean validated;
        private boolean lookedUp;
        private boolean acted;
        private boolean explodeOnAct;
        private List<String> validationProblems = List.of();
        private Optional<WorkflowResult> lookupResult = Optional.empty();

        @Override
        public String workflowKey() {
            return "recording_workflow";
        }

        @Override
        public IndustryType industry() {
            return IndustryType.UTILITIES;
        }

        @Override
        public List<String> requiredSlots() {
            return List.of("value");
        }

        @Override
        public ToolAuthLevel requiredAuthLevel() {
            return ToolAuthLevel.VERIFIED;
        }

        @Override
        public boolean requiresConfirmation() {
            return true;
        }

        @Override
        public List<String> validate(WorkflowContext context) {
            validated = true;
            return validationProblems;
        }

        @Override
        public Optional<WorkflowResult> lookup(WorkflowContext context) {
            lookedUp = true;
            return lookupResult;
        }

        @Override
        public WorkflowResult act(WorkflowContext context) {
            acted = true;
            if (explodeOnAct) {
                throw new IllegalStateException("provider exploded");
            }
            return WorkflowResult.completed("done", "ref-1", Map.of());
        }

        @Override
        public String promptForSlot(String slotName) {
            return "what is the value?";
        }
    }
}
