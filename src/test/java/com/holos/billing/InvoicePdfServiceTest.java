package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.metering.UsageComponent;
import com.holos.metering.UsageComponentTotal;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** Renders a real PDF and reads the actual text back out with PDFBox's own {@link
 * PDFTextStripper} -- proves the document is genuinely well-formed and legible, not just "no
 * exception was thrown while writing bytes." */
class InvoicePdfServiceTest {

    private final InvoicePdfService service = new InvoicePdfService();

    private BillingInvoice invoice(long amountPaise, long taxPaise) {
        BillingInvoice invoice = new BillingInvoice("pdf-tenant", Instant.parse("2026-08-01T00:00:00Z"),
                Instant.parse("2026-08-31T23:59:59Z"), amountPaise, taxPaise, "INR",
                "inv_pdf_1", "https://rzp.io/i/pdf1", BillingInvoiceStatus.ISSUED);
        invoice.prePersist(); // package-private JPA lifecycle hook -- sets createdAt, which a bare
                              // `new BillingInvoice(...)` outside a real persistence context never does.
        return invoice;
    }

    @Test
    void rendersAWellFormedPdfContainingTheInvoiceAndTenantDetails() throws Exception {
        BillingInvoice invoice = invoice(499900L, 89982L);
        List<UsageComponentTotal> usage = List.of(
                new UsageComponentTotal(UsageComponent.STT, new BigDecimal("120.5"), "min"));

        byte[] pdf = service.renderInvoicePdf(invoice, "Acme Retail Co", "owner@acme.example", usage, List.of());

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        String text = extractText(pdf);
        assertThat(text).contains("Holos").contains("Tax Invoice");
        assertThat(text).contains("Acme Retail Co").contains("owner@acme.example");
        assertThat(text).contains("Rs. 4,999.00"); // subscription-only line (amountPaise - overages)
        assertThat(text).contains("Rs. 899.82"); // GST line
        assertThat(text).contains("Rs. 5,898.82"); // total
        assertThat(text).contains("STT: 120.5 min");
    }

    @Test
    void itemizesEachOverageAsItsOwnLineSeparateFromTheSubscriptionCharge() throws Exception {
        // Total amountPaise already includes the overage (see BillingInvoiceService#generateSubscriptionInvoice).
        BillingInvoice invoice = invoice(4_999_00L + 320_00L, BillingTaxPolicy.taxPaise(4_999_00L + 320_00L));
        BillingOverage overage = new BillingOverage("pdf-tenant", invoice.getPeriodStart(), invoice.getPeriodEnd(),
                BillingLimitMetric.VOICE_MINUTES, new BigDecimal("40"), new BigDecimal("1000"), 320_00L);

        byte[] pdf = service.renderInvoicePdf(invoice, "Acme Retail Co", "owner@acme.example", List.of(), List.of(overage));

        String text = extractText(pdf);
        assertThat(text).contains("Rs. 4,999.00"); // subscription only, overage subtracted back out
        assertThat(text).contains("VOICE_MINUTES overage");
        assertThat(text).contains("Rs. 320.00");
    }

    @Test
    void unsupportedCharactersCannotBreakPdfRendering() throws Exception {
        byte[] pdf = service.renderInvoicePdf(invoice(10000, 1800), "Acme\n\u0081\u0905", "owner@example.com", List.of(), List.of());
        assertThat(extractText(pdf)).contains("Acme???");
    }

    private static String extractText(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }
}
