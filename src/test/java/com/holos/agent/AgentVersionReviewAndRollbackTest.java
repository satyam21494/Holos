package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.workflow.WorkflowPhase;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reviews are recorded by the server, rollback really changes which version is PRODUCTION, and a
 * stale save is refused. The review gate itself is off by default; see
 * {@link AgentVersionReviewGateTest} for it switched on.
 */
@SpringBootTest
@Transactional
class AgentVersionReviewAndRollbackTest {

    private static final String TENANT = "review-rollback-tenant";

    @Autowired
    private AgentVersionService service;

    @Autowired
    private AgentVersionReviewService reviews;

    @Autowired
    private AgentVersionRepository versionRepository;

    private AgentDefinition agent() {
        return service.createAgent(TENANT, "Reviewed agent", "utilities");
    }

    private AgentVersion draft(AgentDefinition agent, String label) {
        return service.createConversationFlowVersion(agent, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        label, null, null)),
                List.of()));
    }

    private AgentVersion live(AgentDefinition agent, String label) {
        return service.promote(draft(agent, label), AgentVersionStatus.PRODUCTION, "release-manager");
    }

    // ---------- reviews ----------

    @Test
    void aReviewIsAttributedToTheReviewerAndPinnedToTheContentThatWasReviewed() {
        AgentDefinition agent = agent();
        AgentVersion version = draft(agent, "v1");

        reviews.submit(agent, version, "ana@acme.example", AgentVersionReviewDecision.APPROVED, "Looks right.");
        AgentVersionReviewService.Status status = reviews.status(version, "someone-else");

        assertThat(status.reviews()).hasSize(1);
        assertThat(status.reviews().get(0).review().getReviewer()).isEqualTo("ana@acme.example");
        assertThat(status.reviews().get(0).review().getDecision()).isEqualTo(AgentVersionReviewDecision.APPROVED);
        assertThat(status.reviews().get(0).appliesToCurrentContent()).isTrue();
        assertThat(status.approved()).isTrue();
    }

    @Test
    void editingTheDraftAfterApprovalMakesTheApprovalStale() {
        AgentDefinition agent = agent();
        AgentVersion version = draft(agent, "before");
        reviews.submit(agent, version, "ana", AgentVersionReviewDecision.APPROVED, null);

        service.updateDraft(version, null, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        "after", null, null)), List.of()),
                null, null, Map.of(), List.of());

        AgentVersionReviewService.Status status = reviews.status(version, "bob");
        assertThat(status.reviews().get(0).appliesToCurrentContent()).isFalse();
        assertThat(status.approved()).isFalse();
        assertThat(status.reason()).contains("earlier content");
    }

    @Test
    void requestingChangesNeedsAReasonAndTheLatestVerdictWins() {
        AgentDefinition agent = agent();
        AgentVersion version = draft(agent, "v1");

        assertThatThrownBy(() -> reviews.submit(agent, version, "ana", AgentVersionReviewDecision.CHANGES_REQUESTED, "  "))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("what needs to change");

        reviews.submit(agent, version, "ana", AgentVersionReviewDecision.APPROVED, null);
        reviews.submit(agent, version, "bob", AgentVersionReviewDecision.CHANGES_REQUESTED, "Handoff wording is wrong.");

        AgentVersionReviewService.Status status = reviews.status(version, "carol");
        assertThat(status.reviews().get(0).review().getReviewer()).isEqualTo("bob");
        assertThat(status.approved()).isFalse();
        assertThat(status.reason()).contains("requests changes");
    }

    @Test
    void aLiveOrArchivedVersionCannotBeReviewedAndAnAnonymousReviewerIsRefused() {
        AgentDefinition agent = agent();
        AgentVersion liveVersion = live(agent, "live");
        AgentVersion draft = draft(agent, "draft");

        assertThatThrownBy(() -> reviews.submit(agent, liveVersion, "ana", AgentVersionReviewDecision.APPROVED, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("DRAFT or STAGING");
        assertThatThrownBy(() -> reviews.submit(agent, draft, " ", AgentVersionReviewDecision.APPROVED, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("authenticated reviewer");
        assertThatThrownBy(() -> reviews.submit(agent, draft, "ana", AgentVersionReviewDecision.APPROVED, "x".repeat(2001)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("2000");
    }

    @Test
    void withTheGateOffPublishingStillWorksWithoutAnyReview() {
        AgentDefinition agent = agent();
        assertThat(live(agent, "v1").getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
    }

    // ---------- rollback ----------

    @Test
    void rollingBackRestoresTheEarlierVersionAndRetiresTheCurrentOne() {
        AgentDefinition agent = agent();
        AgentVersion first = live(agent, "first");
        AgentVersion second = live(agent, "second");
        // A second PRODUCTION version coexists until something retires one; the rollback makes the
        // intent explicit: only `first` serves, `second` is archived.
        AgentVersionService.RollbackResult result = service.rollback(agent, first.getVersionId(), "ops-admin", "Second version drops calls.");

        assertThat(result.restored().getVersionId()).isEqualTo(first.getVersionId());
        assertThat(result.restored().getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
        assertThat(result.retired()).extracting(AgentVersion::getVersionId).containsExactly(second.getVersionId());
        assertThat(versionRepository.findByAgentDefinitionAndStatus(agent, AgentVersionStatus.PRODUCTION))
                .extracting(AgentVersion::getVersionId).containsExactly(first.getVersionId());
        assertThat(versionRepository.findByVersionId(second.getVersionId()).orElseThrow().getStatus())
                .isEqualTo(AgentVersionStatus.ARCHIVED);
    }

    @Test
    void anArchivedVersionThatWasLiveCanBeRestoredAndTheHistoryRecordsEveryStep() {
        AgentDefinition agent = agent();
        AgentVersion first = live(agent, "first");
        service.promote(first, AgentVersionStatus.ARCHIVED, "ops-admin");
        AgentVersion second = live(agent, "second");

        service.rollback(agent, first.getVersionId(), "ops-admin", "Back to the known good one.");

        assertThat(versionRepository.findByAgentDefinitionAndStatus(agent, AgentVersionStatus.PRODUCTION))
                .extracting(AgentVersion::getVersionId).containsExactly(first.getVersionId());
        List<AgentVersionEvent> history = service.releaseHistory(agent, 50);
        assertThat(history).extracting(AgentVersionEvent::getEventType).contains(
                AgentVersionEventType.ROLLED_BACK_TO, AgentVersionEventType.ROLLED_OFF, AgentVersionEventType.PROMOTED);
        AgentVersionEvent restoredEvent = history.stream()
                .filter(event -> event.getEventType() == AgentVersionEventType.ROLLED_BACK_TO).findFirst().orElseThrow();
        assertThat(restoredEvent.getVersionId()).isEqualTo(first.getVersionId());
        assertThat(restoredEvent.getActor()).isEqualTo("ops-admin");
        assertThat(restoredEvent.getNote()).isEqualTo("Back to the known good one.");
        assertThat(service.rollbackTargets(agent)).extracting(AgentVersion::getVersionId).containsExactly(second.getVersionId());
    }

    @Test
    void aRollbackNeedsAReasonAndAVersionThatReallyServedTraffic() {
        AgentDefinition agent = agent();
        AgentVersion first = live(agent, "first");
        AgentVersion neverLive = draft(agent, "never");
        AgentVersion archivedWithoutEverServing = service.promote(draft(agent, "skipped"), AgentVersionStatus.ARCHIVED, "ops");
        live(agent, "second");

        assertThatThrownBy(() -> service.rollback(agent, first.getVersionId(), "ops", " "))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("needs a reason");
        assertThatThrownBy(() -> service.rollback(agent, neverLive.getVersionId(), "ops", "why"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Only a version that has been live");
        assertThatThrownBy(() -> service.rollback(agent, archivedWithoutEverServing.getVersionId(), "ops", "why"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no record");
    }

    @Test
    void rollingBackToTheOnlyLiveVersionIsRefusedAsANoOp() {
        AgentDefinition agent = agent();
        AgentVersion only = live(agent, "only");

        assertThatThrownBy(() -> service.rollback(agent, only.getVersionId(), "ops", "no reason needed"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("nothing to roll back");
    }

    @Test
    void anotherTenantCannotRollBackThisTenantsVersion() {
        AgentDefinition agent = agent();
        AgentVersion first = live(agent, "first");
        live(agent, "second");
        AgentDefinition otherAgent = service.createAgent("other-review-tenant", "Other", "utilities");

        assertThatThrownBy(() -> service.rollback(otherAgent, first.getVersionId(), "ops", "attempt"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void aRestoredVersionDoesNotInheritAnOldTrafficSplit() {
        AgentDefinition agent = agent();
        AgentVersion first = live(agent, "first");
        service.setTrafficPercentage(first, 30);
        service.promote(first, AgentVersionStatus.ARCHIVED, "ops");
        live(agent, "second");

        AgentVersion restored = service.rollback(agent, first.getVersionId(), "ops", "back").restored();

        assertThat(restored.getTrafficPercentage()).isNull();
    }

    // ---------- revisions ----------

    @Test
    void aSaveAgainstAStaleRevisionIsRefusedAndACurrentOneIsAccepted() {
        AgentDefinition agent = agent();
        AgentVersion version = draft(agent, "v1");
        long loaded = version.getRevision();
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        "edited", null, null)), List.of());

        AgentVersion saved = service.updateDraft(version, null, graph, null, null, Map.of(), List.of(), loaded);
        versionRepository.flush();
        assertThat(saved.getRevision()).isGreaterThan(loaded);

        assertThatThrownBy(() -> service.updateDraft(saved, null, graph, null, null, Map.of(), List.of(), loaded))
                .isInstanceOf(AgentVersionRevisionConflictException.class)
                .hasMessageContaining("changed since you loaded it")
                .satisfies(error -> assertThat(((AgentVersionRevisionConflictException) error).getCurrentRevision())
                        .isEqualTo(saved.getRevision()));
    }

    @Test
    void anUncheckedSaveStillWorksForClientsThatDoNotTrackRevisions() {
        AgentDefinition agent = agent();
        AgentVersion version = draft(agent, "v1");

        assertThat(service.updateDraft(version, null, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")), List.of()),
                null, null, Map.of(), List.of())).isNotNull();
    }
}
