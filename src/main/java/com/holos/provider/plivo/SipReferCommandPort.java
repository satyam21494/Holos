package com.holos.provider.plivo;

/** Transport boundary for a SIP stack or media gateway that owns the live SIP dialog. */
public interface SipReferCommandPort {
    PlivoSipReferResult send(PlivoSipReferCommand command);
}
