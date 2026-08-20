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

    /**
     * Names the concrete real-world action to take next. Deliberately describes the action rather
     * than the HTTP call that records it: for every step but the last, the work genuinely happens
     * on the DLT platform's own dashboard, and Holos only stores what that platform issues. The
     * earlier wording ("call POST .../entity/confirm") was written when curl was the only client;
     * it reads as nonsense next to a button, and an API caller finds the endpoint in the OpenAPI
     * spec anyway.
     */
    private static String guidanceFor(TenantDltRegistration registration) {
        String platform = platformName(registration.getDltPlatform());
        return switch (registration.getStatus()) {
            case NOT_STARTED -> "Start the registration with your company's GST, PAN and authorised signatory.";
            case ENTITY_SUBMITTED -> "On " + platform + ", register '" + registration.getCompanyName()
                    + "' as a Principal Entity using the GST, PAN and signatory details you entered. "
                    + "When it is approved, record the Principal Entity id they issue.";
            case ENTITY_APPROVED -> "Principal Entity " + registration.getPrincipalEntityId()
                    + " is approved. Choose the six-character sender id you want to send from.";
            case SENDER_ID_SUBMITTED -> "On " + platform + ", register sender id '"
                    + registration.getDesiredSenderId() + "' under Principal Entity "
                    + registration.getPrincipalEntityId() + ". When it is approved, record the approved sender id.";
            case SENDER_ID_APPROVED -> "Sender id " + registration.getApprovedSenderId()
                    + " is approved. Enter the exact SMS text you intend to send.";
            case TEMPLATE_SUBMITTED -> "On " + platform + ", register this exact template text under sender id "
                    + registration.getApprovedSenderId()
                    + ". When it is approved, record the DLT template id they issue.";
            case TEMPLATE_APPROVED -> "Everything is DLT-approved. Activate to start sending — use the "
                    + "platform's shared Exotel account (still billed to you per message), or connect your own.";
            case ACTIVE -> "Active. SMS sends under your own registered sender id "
                    + registration.getApprovedSenderId() + ".";
        };
    }

    /** The platforms' own names, rather than the enum constant — a compliance officer recognises
     * "Jio TrueConnect", not "JIO_TRUECONNECT". */
    private static String platformName(DltPlatform platform) {
        if (platform == null) {
            return "your DLT platform";
        }
        return switch (platform) {
            case JIO_TRUECONNECT -> "Jio TrueConnect";
            case AIRTEL_SMARTPING -> "Airtel SmartPing";
            case VODAFONE_IDEA_DLT -> "Vodafone Idea DLT";
            case TANLA_VILPOWER -> "Tanla Vilpower";
            case OTHER -> "your DLT platform";
        };
    }
}
