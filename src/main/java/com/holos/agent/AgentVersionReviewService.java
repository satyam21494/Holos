package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records reviews of a version and decides whether the production gate is satisfied. The reviewer
 * identity always comes from the caller's authenticated principal (see
 * {@code AgentController}); nothing here trusts a name supplied in a request body.
 */
@Service
@EnableConfigurationProperties(AgentVersionReviewProperties.class)
public class AgentVersionReviewService {

    static final int NOTE_MAX = 2000;

    private final AgentVersionReviewRepository reviews;
    private final AgentVersionReviewProperties properties;

    public AgentVersionReviewService(AgentVersionReviewRepository reviews, AgentVersionReviewProperties properties) {
        this.reviews = reviews;
        this.properties = properties;
    }

    /** What the server knows about a version's review state right now. */
    public record Status(
            boolean required,
            boolean distinctReviewer,
            boolean approved,
            String reason,
            List<ReviewView> reviews
    ) {
    }

    /** One review plus whether it still applies to the version's current content. */
    public record ReviewView(AgentVersionReview review, boolean appliesToCurrentContent) {
    }

    @Transactional
    public AgentVersionReview submit(
            AgentDefinition agent, AgentVersion version, String reviewer,
            AgentVersionReviewDecision decision, String note
    ) {
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("A review must be attributed to an authenticated reviewer.");
        }
        if (decision == null) {
            throw new IllegalArgumentException("decision is required.");
        }
        if (version.getStatus() == AgentVersionStatus.PRODUCTION || version.getStatus() == AgentVersionStatus.ARCHIVED) {
            throw new IllegalArgumentException(
                    "Only a DRAFT or STAGING version can be reviewed; " + version.getVersionId() + " is "
                            + version.getStatus() + ". Review the next draft instead.");
        }
        String cleanNote = note == null || note.isBlank() ? null : note.strip();
        if (cleanNote != null && cleanNote.length() > NOTE_MAX) {
            throw new IllegalArgumentException("note must be at most " + NOTE_MAX + " characters.");
        }
        if (decision == AgentVersionReviewDecision.CHANGES_REQUESTED && cleanNote == null) {
            throw new IllegalArgumentException("Say what needs to change when requesting changes.");
        }
        return reviews.save(new AgentVersionReview(
                agent.getTenantId(), agent.getAgentId(), version.getVersionId(), reviewer.strip(),
                decision, cleanNote, version.contentFingerprint()));
    }

    @Transactional(readOnly = true)
    public Status status(AgentVersion version, String promoter) {
        String tenantId = version.getAgentDefinition().getTenantId();
        String fingerprint = version.contentFingerprint();
        List<ReviewView> views = reviews
                .findByTenantIdAndVersionIdOrderByCreatedAtDescIdDesc(tenantId, version.getVersionId()).stream()
                .map(review -> new ReviewView(review, review.getContentHash().equals(fingerprint)))
                .toList();
        String reason = blockingReason(views, promoter);
        return new Status(properties.isRequired(), properties.isDistinctReviewer(), reason == null, reason, views);
    }

    /** @throws AgentVersionReviewRequiredException when the gate is on and not satisfied. */
    @Transactional(readOnly = true)
    public void requireApprovalForProduction(AgentVersion version, String promoter) {
        if (!properties.isRequired()) {
            return;
        }
        Status status = status(version, promoter);
        if (!status.approved()) {
            throw new AgentVersionReviewRequiredException(status.reason());
        }
    }

    private String blockingReason(List<ReviewView> views, String promoter) {
        Optional<ReviewView> latest = views.stream().findFirst();
        if (latest.isEmpty()) {
            return "This version has not been reviewed. A reviewer must approve it before it can go live.";
        }
        ReviewView view = latest.get();
        if (view.review().getDecision() == AgentVersionReviewDecision.CHANGES_REQUESTED) {
            return "The latest review by " + view.review().getReviewer() + " requests changes. Address them and get a new approval.";
        }
        if (!view.appliesToCurrentContent()) {
            return "The approval by " + view.review().getReviewer() + " is for earlier content. The version changed after it was approved, so it needs a new review.";
        }
        if (properties.isDistinctReviewer() && promoter != null && promoter.equals(view.review().getReviewer())) {
            return "The approver and the person publishing must be different people.";
        }
        return null;
    }
}
