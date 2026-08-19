package com.holos.provider.telephony;

import java.time.Instant;

/** {@code nextStepGuidance} names the one concrete real-world action to take next -- always
 * something outside this codebase (a DLT platform's own dashboard) until the final step, since
 * that is genuinely where the work is. */
public record TenantDltRegistrationResponse(
        DltRegistrationStatus status,
        DltPlatform dltPlatform,
        String companyName,
        String principalEntityId,
        String desiredSenderId,
        String approvedSenderId,
        String dltTemplateId,
        String nextStepGuidance,
        Instant createdAt,
        Instant updatedAt
) {

    public static TenantDltRegistrationResponse from(TenantDltRegistration registration) {
        return new TenantDltRegistrationResponse(
                registration.getStatus(),
                registration.getDltPlatform(),
                registration.getCompanyName(),
                registration.getPrincipalEntityId(),
                registration.getDesiredSenderId(),
                registration.getApprovedSenderId(),
                registration.getDltTemplateId(),
                guidanceFor(registration),
                registration.getCreatedAt(),
                registration.getUpdatedAt()
        );
    }

    private static String guidanceFor(TenantDltRegistration registration) {
        return switch (registration.getStatus()) {
            case NOT_STARTED -> "Start registration to begin.";
            case ENTITY_SUBMITTED -> "Register '" + registration.getCompanyName() + "' as a Principal Entity on "
                    + registration.getDltPlatform() + " using the GST/PAN/signatory details you provided. Once "
                    + "approved, call POST .../entity/confirm with the Principal Entity id it issues you.";
            case ENTITY_APPROVED -> "Principal Entity " + registration.getPrincipalEntityId() + " is approved. "
                    + "Register your desired sender id under it via POST .../sender-id.";
            case SENDER_ID_SUBMITTED -> "Register sender id '" + registration.getDesiredSenderId() + "' on "
                    + registration.getDltPlatform() + " under Principal Entity " + registration.getPrincipalEntityId()
                    + ". Once approved, call POST .../sender-id/confirm with the approved sender id.";
            case SENDER_ID_APPROVED -> "Sender id " + registration.getApprovedSenderId() + " is approved. "
                    + "Submit the exact SMS template text you'll send via POST .../template.";
            case TEMPLATE_SUBMITTED -> "Register this exact template text under sender id "
                    + registration.getApprovedSenderId() + " on " + registration.getDltPlatform()
                    + ". Once approved, call POST .../template/confirm with the DLT template id it issues you.";
            case TEMPLATE_APPROVED -> "Everything is DLT-approved. Call POST .../activate to start sending -- "
                    + "omit Exotel account details to use the platform's shared Exotel account (still billed to "
                    + "you per message), or supply your own to use your own Exotel account instead.";
            case ACTIVE -> "Active. SMS now sends under your own registered sender id "
                    + registration.getApprovedSenderId() + ".";
        };
    }
}
