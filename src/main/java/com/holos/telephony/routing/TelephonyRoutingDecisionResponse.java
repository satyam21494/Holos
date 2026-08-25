package com.holos.telephony.routing;

import com.holos.provider.telephony.TelephonyCredentialProvider;

public record TelephonyRoutingDecisionResponse(
        String decisionId,
        TelephonyRouteDecisionStatus status,
        String reason,
        int riskScore,
        String selectedRouteId,
        TelephonyCredentialProvider provider,
        String carrierName,
        String trunkReference,
        String destinationCountryIso,
        String callerIdentityId,
        String callerIdentityStatus,
        StirShakenStatus stirStatus,
        String attestation,
        double routeQualityScore
) {
}
