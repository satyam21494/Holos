package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.workflow.WorkflowPhase;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** The production gate switched on, including the four-eyes rule. */
@SpringBootTest(properties = {
        "agent.versioning.review.required=true",
        "agent.versioning.review.distinct-reviewer=true"
})
@Transactional
class AgentVersionReviewGateTest {

    @Autowired
    private AgentVersionService service;

    @Autowired
    private AgentVersionReviewService reviews;

    private AgentVersion draft(AgentDefinition agent, String label) {
        return service.createConversationFlowVersion(agent, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        label, null, null)), List.of()));
    }

    @Test
    void anUnreviewedVersionCannotGoLiveAndStagingIsUnaffected() {
        AgentDefinition agent = service.createAgent("gate-tenant-a", "Gated", "utilities");
        AgentVersion version = draft(agent, "v1");

        service.promote(version, AgentVersionStatus.STAGING, "publisher");
        assertThatThrownBy(() -> service.publish(version, "publisher"))
                .isInstanceOf(AgentVersionReviewRequiredException.class)
                .hasMessageContaining("has not been reviewed");
        assertThat(version.getStatus()).isEqualTo(AgentVersionStatus.STAGING);
    }

    @Test
    void aCurrentApprovalFromSomeoneElseLetsItGoLive() {
        AgentDefinition agent = service.createAgent("gate-tenant-b", "Gated", "utilities");
        AgentVersion version = draft(agent, "v1");
        reviews.submit(agent, version, "reviewer", AgentVersionReviewDecision.APPROVED, "ok");

        assertThat(service.publish(version, "publisher").getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
    }

    @Test
    void youCannotApproveYourOwnPublish() {
        AgentDefinition agent = service.createAgent("gate-tenant-c", "Gated", "utilities");
        AgentVersion version = draft(agent, "v1");
        reviews.submit(agent, version, "same-person", AgentVersionReviewDecision.APPROVED, null);

        assertThatThrownBy(() -> service.publish(version, "same-person"))
                .isInstanceOf(AgentVersionReviewRequiredException.class)
                .hasMessageContaining("must be different people");
    }

    @Test
    void anApprovalDoesNotSurviveAnEditOrAChangesRequestedVerdict() {
        AgentDefinition agent = service.createAgent("gate-tenant-d", "Gated", "utilities");
        AgentVersion version = draft(agent, "v1");
        reviews.submit(agent, version, "reviewer", AgentVersionReviewDecision.APPROVED, null);
        service.updateDraft(version, null, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        "edited after approval", null, null)), List.of()), null, null, Map.of(), List.of());

        assertThatThrownBy(() -> service.publish(version, "publisher"))
                .isInstanceOf(AgentVersionReviewRequiredException.class).hasMessageContaining("earlier content");

        reviews.submit(agent, version, "reviewer", AgentVersionReviewDecision.CHANGES_REQUESTED, "Revert the wording.");
        assertThatThrownBy(() -> service.publish(version, "publisher"))
                .isInstanceOf(AgentVersionReviewRequiredException.class).hasMessageContaining("requests changes");
    }

    @Test
    void rollbackIsNotBlockedByTheReviewGate() {
        AgentDefinition agent = service.createAgent("gate-tenant-e", "Gated", "utilities");
        AgentVersion first = draft(agent, "first");
        reviews.submit(agent, first, "reviewer", AgentVersionReviewDecision.APPROVED, null);
        service.publish(first, "publisher");
        AgentVersion second = draft(agent, "second");
        reviews.submit(agent, second, "reviewer", AgentVersionReviewDecision.APPROVED, null);
        service.publish(second, "publisher");

        AgentVersion restored = service.rollback(agent, first.getVersionId(), "publisher", "second regressed").restored();

        assertThat(restored.getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
    }
}
