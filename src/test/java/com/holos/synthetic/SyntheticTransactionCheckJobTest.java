package com.holos.synthetic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.holos.observability.OperationalMetrics;
import com.holos.provider.crm.CrmInteraction;
import com.holos.provider.crm.CrmSyncPort;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.provider.whatsapp.WhatsAppMessage;
import com.holos.provider.whatsapp.WhatsAppProviderPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SyntheticTransactionCheckJobTest {

    private final SmsProviderPort smsProviderPort = mock(SmsProviderPort.class);
    private final WhatsAppProviderPort whatsAppProviderPort = mock(WhatsAppProviderPort.class);
    private final CrmSyncPort crmSyncPort = mock(CrmSyncPort.class);
    private final OperationalMetrics metrics = mock(OperationalMetrics.class);
    private final SyntheticCheckProperties properties = new SyntheticCheckProperties();
    private SyntheticTransactionCheckJob job;

    @BeforeEach
    void setUp() {
        properties.setTenantId("canary-tenant");
        job = new SyntheticTransactionCheckJob(properties, smsProviderPort, whatsAppProviderPort, crmSyncPort, metrics);
    }

    @Test
    void attemptsAllThreeChannelsWhenAllThreeAreConfigured() {
        properties.setSmsRecipient("+15551230001");
        properties.setWhatsAppRecipient("+15551230002");
        properties.setCrmContactPhoneNumber("+15551230003");

        job.sweep();

        verify(smsProviderPort).send(any(SmsMessage.class));
        verify(whatsAppProviderPort).send(any(WhatsAppMessage.class));
        verify(crmSyncPort).syncInteraction(any(CrmInteraction.class));
        verify(metrics).recordSyntheticCheckResult("sms", true);
        verify(metrics).recordSyntheticCheckResult("whatsapp", true);
        verify(metrics).recordSyntheticCheckResult("crm", true);
    }

    @Test
    void skipsAChannelWhoseRecipientIsBlank() {
        properties.setSmsRecipient("+15551230001");
        // WhatsApp and CRM left blank -- a real partial-rollout shape (A2 flips one provider at a time).

        job.sweep();

        verify(smsProviderPort).send(any(SmsMessage.class));
        verify(whatsAppProviderPort, never()).send(any());
        verify(crmSyncPort, never()).syncInteraction(any());
        verify(metrics).recordSyntheticCheckResult("sms", true);
        verify(metrics, never()).recordSyntheticCheckResult("whatsapp", true);
        verify(metrics, never()).recordSyntheticCheckResult("crm", true);
    }

    @Test
    void aFailingChannelDoesNotStopTheOtherTwo() {
        properties.setSmsRecipient("+15551230001");
        properties.setWhatsAppRecipient("+15551230002");
        properties.setCrmContactPhoneNumber("+15551230003");
        doThrow(new RuntimeException("vendor rejected the request"))
                .when(smsProviderPort).send(any(SmsMessage.class));

        job.sweep();

        verify(metrics).recordSyntheticCheckResult("sms", false);
        verify(metrics).recordSyntheticCheckResult("whatsapp", true);
        verify(metrics).recordSyntheticCheckResult("crm", true);
    }

    @Test
    void everyChannelSkippedWhenNothingIsConfigured() {
        job.sweep();

        verify(smsProviderPort, never()).send(any());
        verify(whatsAppProviderPort, never()).send(any());
        verify(crmSyncPort, never()).syncInteraction(any());
        verify(metrics, never()).recordSyntheticCheckResult(any(), org.mockito.ArgumentMatchers.anyBoolean());
    }
}
