package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.industry.IndustryType;
import com.holos.metering.UsageLedgerQueryService;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import com.holos.tenant.TenantStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BillingInvoiceNotificationServiceTest {

    private final BillingInvoiceRepository invoiceRepository = mock(BillingInvoiceRepository.class);
    private final BillingOverageRepository overageRepository = mock(BillingOverageRepository.class);
    private final UsageLedgerQueryService usageLedgerQueryService = mock(UsageLedgerQueryService.class);
    private final TenantOnboardingService tenantOnboardingService = mock(TenantOnboardingService.class);
    private final InvoicePdfService pdfService = mock(InvoicePdfService.class);
    private final EmailPort emailPort = mock(EmailPort.class);
    private final BillingInvoiceNotificationService service = new BillingInvoiceNotificationService(
            invoiceRepository, overageRepository, usageLedgerQueryService, tenantOnboardingService, pdfService, emailPort);

    private BillingInvoice invoice() {
        BillingInvoice invoice = new BillingInvoice("notify-tenant", Instant.parse("2026-08-01T00:00:00Z"),
                Instant.parse("2026-08-31T23:59:59Z"), 499900L, 89982L, "INR", "inv_notify_1",
                "https://rzp.io/i/notify1", BillingInvoiceStatus.ISSUED);
        invoice.prePersist();
        return invoice;
    }

    private static TenantResponse tenant() {
        return new TenantResponse("notify-tenant", "Notify Co", IndustryType.RETAIL, TenantStatus.ACTIVE,
                "UTC", "en-IN", "owner@notify.example", null, null, Instant.now());
    }

    @Test
    void sendsTheRenderedPdfAsAnEmailAttachmentToTheTenantsOwner() {
        BillingInvoice invoice = invoice();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(tenantOnboardingService.get("notify-tenant")).thenReturn(tenant());
        when(usageLedgerQueryService.breakdownForPeriod(eq("notify-tenant"), any(), any())).thenReturn(List.of());
        when(overageRepository.findByInvoiceId(any())).thenReturn(List.of());
        byte[] fakePdf = {1, 2, 3};
        when(pdfService.renderInvoicePdf(eq(invoice), eq("Notify Co"), eq("owner@notify.example"), any(), any()))
                .thenReturn(fakePdf);

        service.onInvoiceIssued(new InvoiceIssuedEvent(1L, "notify-tenant"));

        verify(emailPort).send(eq("owner@notify.example"), anyString(), anyString(),
                org.mockito.ArgumentMatchers.argThat(attachment ->
                        attachment.filename().equals("holos-invoice-" + invoice.getId() + ".pdf")
                                && attachment.content() == fakePdf
                                && attachment.contentType().equals("application/pdf")));
    }

    @Test
    void aMissingInvoiceIsANoOpNotAFailure() {
        when(invoiceRepository.findById(99L)).thenReturn(Optional.empty());

        service.onInvoiceIssued(new InvoiceIssuedEvent(99L, "notify-tenant"));

        verify(emailPort, never()).send(anyString(), anyString(), anyString(), any());
    }

    @Test
    void aPdfRenderingFailureIsSwallowedNotPropagated() {
        BillingInvoice invoice = invoice();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(tenantOnboardingService.get("notify-tenant")).thenReturn(tenant());
        when(usageLedgerQueryService.breakdownForPeriod(eq("notify-tenant"), any(), any())).thenReturn(List.of());
        when(overageRepository.findByInvoiceId(any())).thenReturn(List.of());
        when(pdfService.renderInvoicePdf(any(), anyString(), anyString(), any(), any()))
                .thenThrow(new IllegalStateException("PDF rendering blew up"));

        // Must not throw -- a notification failure is best-effort and must never look like the
        // invoice itself failed.
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> service.onInvoiceIssued(new InvoiceIssuedEvent(1L, "notify-tenant")));
        verify(emailPort, never()).send(anyString(), anyString(), anyString(), any());
    }

    @Test
    void aMissingTenantIsSwallowedNotPropagated() {
        BillingInvoice invoice = invoice();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(tenantOnboardingService.get("notify-tenant"))
                .thenThrow(new IllegalArgumentException("Tenant not found: notify-tenant"));

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> service.onInvoiceIssued(new InvoiceIssuedEvent(1L, "notify-tenant")));
        verify(emailPort, never()).send(anyString(), anyString(), anyString(), any());
    }
}
