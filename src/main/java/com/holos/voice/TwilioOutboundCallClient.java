package com.holos.voice;

public interface TwilioOutboundCallClient {

    TwilioOutboundCallResult createCall(TwilioOutboundCallCommand command);

    /** Redirects a call already in progress to new TwiML — used to bridge a live customer call
     * into a conference for a warm transfer. */
    void updateCall(TwilioCallUpdateCommand command);
}
