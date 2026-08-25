package com.holos.provider.plivo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PlivoSipReferServiceTest {

    private static final CallSessionOwnershipPort ALWAYS_OWNED = (tenantId, sessionId) -> true;

    @Test
    void buildsAPlivoDomainReferToForMidCallTransfer() {
        AtomicReference<PlivoSipReferCommand> captured = new AtomicReference<>();
        PlivoSipReferService service = new PlivoSipReferService(command -> {
            captured.set(command); return PlivoSipReferResult.accepted("ref-1");
        }, ALWAYS_OWNED);
        PlivoSipReferResult result = service.transfer("acme-tenant", new PlivoSipReferRequest("session-1", "call-1",
                "sip:holos@edge.zt.plivo.com", "sip:customer@edge.zt.plivo.com", "sip:holos@edge.zt.plivo.com",
                "edge.zt.plivo.com", "+14155550100", 8));
        assertThat(result.accepted()).isTrue();
        assertThat(captured.get().referTo()).isEqualTo("<sip:+14155550100@edge.zt.plivo.com>");
        assertThat(captured.get().wireMessage()).contains("REFER sip:customer@edge.zt.plivo.com SIP/2.0")
                .contains("Refer-To: <sip:+14155550100@edge.zt.plivo.com>");
    }

    @Test
    void rejectsAnUntrustedDomainOrNonE164Target() {
        PlivoSipReferService service = new PlivoSipReferService(command -> PlivoSipReferResult.accepted("unexpected"), ALWAYS_OWNED);
        assertThat(service.transfer("acme-tenant", new PlivoSipReferRequest("s", "c", "f", "t", "c", "example.com", "+14155550100", 1)).accepted()).isFalse();
        assertThat(service.transfer("acme-tenant", new PlivoSipReferRequest("s", "c", "f", "t", "c", "edge.zt.plivo.com", "14155550100", 1)).accepted()).isFalse();
    }

    @Test
    void rejectsATransferForASessionThatDoesNotBelongToTheCallingTenant() {
        AtomicReference<PlivoSipReferCommand> captured = new AtomicReference<>();
        CallSessionOwnershipPort neverOwned = (tenantId, sessionId) -> false;
        PlivoSipReferService service = new PlivoSipReferService(command -> {
            captured.set(command); return PlivoSipReferResult.accepted("unexpected");
        }, neverOwned);

        PlivoSipReferResult result = service.transfer("acme-tenant", new PlivoSipReferRequest("someone-elses-session",
                "call-1", "sip:holos@edge.zt.plivo.com", "sip:customer@edge.zt.plivo.com",
                "sip:holos@edge.zt.plivo.com", "edge.zt.plivo.com", "+14155550100", 8));

        assertThat(result.accepted()).isFalse();
        assertThat(captured.get()).isNull();
    }
}
