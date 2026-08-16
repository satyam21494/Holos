package com.holos.qa.scoring;

/**
 * One criterion's validated score: a number within its own declared range, grounded in a real
 * transcript line. Both are guaranteed by {@link QaScoringGateway} before this type is ever
 * constructed — there is no "score without evidence" state representable here, because a proposal
 * that fails either check is discarded entirely for that criterion, not partially kept.
 */
public record CriterionResult(int score, int evidenceSequenceNumber) {
}
