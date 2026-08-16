package com.holos.provider.whatsapp;

/** No Retell equivalent — added because WhatsApp outranks SMS in India. Confirmed, Stage 7. */
public interface WhatsAppProviderPort {

    void send(WhatsAppMessage message);
}
