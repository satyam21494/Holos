package com.holos.voice;

/** Redirects an already-in-progress Twilio call to new TwiML — Twilio's "Update a Call" API. */
public record TwilioCallUpdateCommand(
        String accountSid,
        String authToken,
        String callSid,
        String twimlUrl
) {
}
