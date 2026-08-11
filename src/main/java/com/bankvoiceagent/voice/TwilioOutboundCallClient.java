package com.bankvoiceagent.voice;

public interface TwilioOutboundCallClient {

    TwilioOutboundCallResult createCall(TwilioOutboundCallCommand command);
}
