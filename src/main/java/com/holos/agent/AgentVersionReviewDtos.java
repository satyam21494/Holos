package com.holos.agent;

import java.time.Instant;
import java.util.List;

/** Request/response shapes for version reviews and rollback. */
public final class AgentVersionReviewDtos {

    private AgentVersionReviewDtos() {
    }

    /** The reviewer is never a field here: it is the authenticated caller. */
    public record ReviewRequest(AgentVersionReviewDecision decision, String note) {
    }

    public record ReviewResponse(
            String reviewId,
            String versionId,
            String reviewer,
            AgentVersionReviewDecision decision,
            String note,
            Instant createdAt,
            boolean appliesToCurrentContent
    ) {
        static ReviewResponse from(AgentVersionReviewService.ReviewView view) {
            AgentVersionReview review = view.review();
            return new ReviewResponse(review.getReviewId(), review.getVersionId(), review.getReviewer(),
                    review.getDecision(), review.getNote(), review.getCreatedAt(), view.appliesToCurrentContent());
        }
    }

    public record ReviewStatusResponse(
            boolean required,
            boolean distinctReviewer,
            boolean approved,
            String blockedReason,
            List<ReviewResponse> reviews
    ) {
        static ReviewStatusResponse from(AgentVersionReviewService.Status status) {
            return new ReviewStatusResponse(status.required(), status.distinctReviewer(), status.approved(),
                    status.reason(), status.reviews().stream().map(ReviewResponse::from).toList());
        }
    }

    public record RollbackRequest(String reason) {
    }

    public record RollbackResponse(AgentVersionResponse restored, List<String> retiredVersionIds) {
    }

    public record EventResponse(
            String versionId,
            Integer versionNumber,
            AgentVersionEventType type,
            AgentVersionStatus fromStatus,
            AgentVersionStatus toStatus,
            String actor,
            String note,
            Instant createdAt
    ) {
    }

    public record RollbackTarget(String versionId, int versionNumber, Instant lastLiveAt) {
    }

    public record ReleaseHistoryResponse(List<EventResponse> events, List<RollbackTarget> rollbackTargets) {
    }
}
