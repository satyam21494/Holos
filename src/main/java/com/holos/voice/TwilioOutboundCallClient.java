package com.holos.voice;

public interface TwilioOutboundCallClient {

    TwilioOutboundCallResult createCall(TwilioOutboundCallCommand command);
}
