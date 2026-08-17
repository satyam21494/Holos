package com.holos.qa.scoring;

/**
 * A model's raw, untrusted answer for one criterion — exactly as the provider returned it, string
 * fields deliberately not yet parsed into a score or a real transcript reference. {@link
 * QaScoringGateway} validates every field before anything is kept, the same "proposal, not result"
 * discipline {@code ExtractionProposal} already establishes for extraction.
 *
 * @param score               raw proposed score; must parse and fall within the criterion's own
 *                            {@code [0, maxScore]} range to survive validation
 * @param evidenceSequenceNumber raw proposed transcript line number the score is grounded in; must
 *                            resolve to a real line in the transcript that was actually sent to
 *                            survive validation
 * @param rationale           short explanation retained for the evaluation trace
 */
public record RawCriterionScore(String score, String evidenceSequenceNumber, String rationale) {
}
