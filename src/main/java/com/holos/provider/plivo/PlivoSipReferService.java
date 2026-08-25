package com.holos.provider.plivo;

import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class PlivoSipReferService {
    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");
    private final SipReferCommandPort commandPort;
    private final CallSessionOwnershipPort ownershipPort;

    public PlivoSipReferService(SipReferCommandPort commandPort, CallSessionOwnershipPort ownershipPort) {
        this.commandPort = commandPort;
        this.ownershipPort = ownershipPort;
    }

    /**
     * {@code tenantId} is the caller's own, already-authorized tenant (see
     * {@code PlivoSipReferController}'s {@code TenantAdminAuthorization} gate) — it is never trusted
     * for anything on its own; it is only used here to confirm {@code request.sessionId()} actually
     * belongs to that tenant before a transfer command is ever built, closing the cross-tenant
     * transfer gap a tenant-scoped-but-not-session-scoped check would otherwise leave open.
     */
    public PlivoSipReferResult transfer(String tenantId, PlivoSipReferRequest request) {
        if (!ownershipPort.belongsToTenant(tenantId, request.sessionId())) {
            return PlivoSipReferResult.rejected("Unknown call: " + request.sessionId());
        }
        String domain = request.trunkDomain().toLowerCase();
        if (!domain.endsWith(".zt.plivo.com")) return PlivoSipReferResult.rejected("Refer-To must use the configured Plivo Zentrunk domain.");
        if (!E164.matcher(request.targetE164()).matches()) return PlivoSipReferResult.rejected("SIP transfer targets must be E.164 formatted.");
        if (request.cseq() < 1) return PlivoSipReferResult.rejected("A positive SIP CSeq is required.");
        String referTo = "<sip:" + request.targetE164() + "@" + domain + ">";
        String wireMessage = "REFER " + request.toUri() + " SIP/2.0\\r\\n"
                + "Call-ID: " + request.callId() + "\\r\\n"
                + "From: <" + request.fromUri() + ">\\r\\n"
                + "To: <" + request.toUri() + ">\\r\\n"
                + "Contact: <" + request.contactUri() + ">\\r\\n"
                + "CSeq: " + request.cseq() + " REFER\\r\\n"
                + "Refer-To: " + referTo + "\\r\\n"
                + "Referred-By: <" + request.fromUri() + ">\\r\\n\\r\\n";
        return commandPort.send(new PlivoSipReferCommand(request.sessionId(), request.callId(), request.fromUri(),
                request.toUri(), request.contactUri(), referTo, request.cseq(), wireMessage));
    }
}
