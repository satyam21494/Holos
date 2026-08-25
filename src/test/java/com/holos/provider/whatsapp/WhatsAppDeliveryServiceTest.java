package com.holos.provider.whatsapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * The application-level half of the C3 fix: {@code resolveTemplate} used to unconditionally reject
 * a template reference on a BUTTONS/LIST send, which is exactly what made a Twilio-routed
 * buttons/list message structurally impossible to ever send — see
 * {@code TwilioWhatsAppClientTest} for the transport-level half of the same fix.
 */
class WhatsAppDeliveryServiceTest {

    private final WhatsAppDeliveryRepository deliveries = mock(WhatsAppDeliveryRepository.class);
    private final WhatsAppTemplateRepository templates = mock(WhatsAppTemplateRepository.class);
    private final com.holos.events.EventPublisher events = mock(com.holos.events.EventPublisher.class);
    private final AtomicReference<WhatsAppMessage> sent = new AtomicReference<>();
    private final WhatsAppProviderPort provider = new WhatsAppProviderPort() {
        @Override
        public void send(WhatsAppMessage message) {
            sent.set(message);
        }
    };
    private final WhatsAppDeliveryService service =
            new WhatsAppDeliveryService(deliveries, templates, provider, new ObjectMapper(), events);

    private static final List<WhatsAppButton> ONE_BUTTON = List.of(new WhatsAppButton("yes", "Yes"));

    private WhatsAppTemplate approvedTemplate(String name, String providerTemplateId) {
        WhatsAppTemplate template = new WhatsAppTemplate("acme-tenant", name, "en",
                WhatsAppTemplateCategory.UTILITY, null, "Body", null, null, "[]", "[]", null);
        template.approve(providerTemplateId);
        return template;
    }

    @Test
    void aButtonsMessageSendsAdHocWithoutATemplateForAProviderThatSupportsIt() {
        when(deliveries.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        WhatsAppSendRequest request = new WhatsAppSendRequest("+15550002222", WhatsAppMessageType.BUTTONS,
                "Pick one", null, null, null, null, null, null, ONE_BUTTON, null, true);

        service.send("acme-tenant", request);

        assertThat(sent.get().messageType()).isEqualTo(WhatsAppMessageType.BUTTONS);
        assertThat(sent.get().templateName()).isNull();
    }

    @Test
    void aButtonsMessageWithAnApprovedTemplateResolvesItAndForwardsTheProviderTemplateId() {
        when(deliveries.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(templates.findByTenantIdAndTemplateId("acme-tenant", "whtpl_1"))
                .thenReturn(Optional.of(approvedTemplate("confirm_action", "HXconfirm")));

        WhatsAppSendRequest request = new WhatsAppSendRequest("+15550002222", WhatsAppMessageType.BUTTONS,
                "Pick one", "whtpl_1", null, null, Map.of("1", "Acme Bank"), null, null, ONE_BUTTON, null, true);

        service.send("acme-tenant", request);

        assertThat(sent.get().templateName()).isEqualTo("HXconfirm");
        assertThat(sent.get().templateVariables()).containsEntry("1", "Acme Bank");
    }

    @Test
    void aButtonsMessageWithAnUnapprovedTemplateIsRejectedBeforeAnySendAttempt() {
        WhatsAppTemplate draft = new WhatsAppTemplate("acme-tenant", "confirm_action", "en",
                WhatsAppTemplateCategory.UTILITY, null, "Body", null, null, "[]", "[]", null);
        when(templates.findByTenantIdAndTemplateId("acme-tenant", "whtpl_1")).thenReturn(Optional.of(draft));

        WhatsAppSendRequest request = new WhatsAppSendRequest("+15550002222", WhatsAppMessageType.BUTTONS,
                "Pick one", "whtpl_1", null, null, null, null, null, ONE_BUTTON, null, true);

        assertThatThrownBy(() -> service.send("acme-tenant", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("approved");
        assertThat(sent.get()).isNull();
    }

    @Test
    void aTextMessageStillRefusesAnAttachedTemplateReference() {
        WhatsAppSendRequest request = new WhatsAppSendRequest("+15550002222", WhatsAppMessageType.TEXT,
                "Hello", "whtpl_1", null, null, null, null, null, null, null, true);

        assertThatThrownBy(() -> service.send("acme-tenant", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("TEMPLATE, BUTTONS, or LIST");
    }
}
