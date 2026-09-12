package com.holos.billing;

import com.holos.metering.UsageComponentTotal;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

/**
 * Renders a {@link BillingInvoice} as a one-page PDF -- the actual attachment {@link
 * BillingInvoiceNotificationService} emails to a tenant. Uses only PDFBox's built-in Standard 14
 * fonts (Helvetica/Helvetica-Bold): no font embedding, and no non-Latin-1 glyphs in any rendered
 * string -- WinAnsiEncoding (what those fonts use) has no Rupee sign (U+20B9), so amounts are
 * rendered as {@code "Rs. 1,234.56"}, not {@code "₹1,234.56"}; using the real glyph would throw
 * {@code IllegalArgumentException} at render time, confirmed against PDFBox's own font-encoding
 * behavior rather than assumed.
 */
@Service
public class InvoicePdfService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneOffset.UTC);
    private static final float MARGIN = 50f;
    private static final float LINE_HEIGHT = 18f;

    public byte[] renderInvoicePdf(
            BillingInvoice invoice, String tenantDisplayName, String tenantOwnerEmail,
            List<UsageComponentTotal> usage, List<BillingOverage> overages
    ) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float y = page.getMediaBox().getHeight() - MARGIN;

                y = writeLine(stream, bold, 20, MARGIN, y, "Holos");
                y = writeLine(stream, regular, 11, MARGIN, y, "Tax Invoice");
                y -= LINE_HEIGHT / 2;

                y = writeLine(stream, regular, 10, MARGIN, y, "Invoice #: " + invoice.getId());
                y = writeLine(stream, regular, 10, MARGIN, y,
                        "Period: " + DATE_FORMAT.format(invoice.getPeriodStart()) + " - " + DATE_FORMAT.format(invoice.getPeriodEnd()));
                y = writeLine(stream, regular, 10, MARGIN, y, "Status: " + invoice.getStatus());
                y = writeLine(stream, regular, 10, MARGIN, y, "Issued: " + DATE_FORMAT.format(invoice.getCreatedAt()));
                y -= LINE_HEIGHT;

                y = writeLine(stream, bold, 11, MARGIN, y, "Bill To");
                y = writeLine(stream, regular, 10, MARGIN, y, tenantDisplayName);
                y = writeLine(stream, regular, 10, MARGIN, y, tenantOwnerEmail);
                y -= LINE_HEIGHT;

                y = writeLine(stream, bold, 11, MARGIN, y, "Charges");
                y = writeTwoColumn(stream, bold, 10, y, "Description", "Amount");
                y -= 4;
                y = writeTwoColumn(stream, regular, 10, y, "Subscription", formatRupees(subscriptionOnlyPaise(invoice, overages)));
                for (BillingOverage overage : overages) {
                    y = writeTwoColumn(stream, regular, 10, y,
                            overage.getMetric() + " overage (" + overage.getQuantity().toPlainString() + " over quota)",
                            formatRupees(overage.getAmountPaise()));
                }
                y = writeTwoColumn(stream, regular, 10, y, "GST (" + BillingTaxPolicy.GST_RATE_PERCENT + "%)", formatRupees(invoice.getTaxPaise()));
                y -= 4;
                y = writeTwoColumn(stream, bold, 11, y, "Total", formatRupees(invoice.getTotalAmountPaise()));
                y -= LINE_HEIGHT;

                if (!usage.isEmpty()) {
                    y = writeLine(stream, bold, 11, MARGIN, y, "Usage This Period");
                    for (UsageComponentTotal total : usage) {
                        y = writeLine(stream, regular, 9, MARGIN, y,
                                total.component() + ": " + total.quantity().toPlainString() + " " + total.unit());
                    }
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to render invoice PDF for invoice " + invoice.getId(), ex);
        }
    }

    /** The invoice's own amountPaise already includes any billed overage (see {@link
     * BillingInvoiceService#generateSubscriptionInvoice}) -- this subtracts it back out so the
     * PDF can show the plan subscription and each overage as separate, honest line items rather
     * than one opaque lump sum. */
    private long subscriptionOnlyPaise(BillingInvoice invoice, List<BillingOverage> overages) {
        long overageTotal = overages.stream().mapToLong(BillingOverage::getAmountPaise).sum();
        return invoice.getAmountPaise() - overageTotal;
    }

    private static String formatRupees(long paise) {
        return String.format(java.util.Locale.US, "Rs. %,.2f", paise / 100.0);
    }

    private float writeLine(PDPageContentStream stream, PDFont font, float fontSize, float x, float y, String text) throws IOException {
        stream.beginText();
        stream.setFont(font, fontSize);
        stream.newLineAtOffset(x, y);
        stream.showText(sanitize(text));
        stream.endText();
        return y - LINE_HEIGHT;
    }

    private float writeTwoColumn(PDPageContentStream stream, PDFont font, float fontSize, float y, String left, String right) throws IOException {
        stream.beginText();
        stream.setFont(font, fontSize);
        stream.newLineAtOffset(MARGIN, y);
        stream.showText(sanitize(left));
        stream.endText();
        stream.beginText();
        stream.setFont(font, fontSize);
        stream.newLineAtOffset(PDRectangle.A4.getWidth() - MARGIN - 100, y);
        stream.showText(sanitize(right));
        stream.endText();
        return y - LINE_HEIGHT;
    }

    /** Strips anything outside WinAnsiEncoding's range -- a defensive backstop alongside always
     * using "Rs." instead of the real Rupee glyph, since a tenant display name or an enum's own
     * {@code toString()} is otherwise free-form text this class doesn't fully control. */
    private static String sanitize(String text) {
        StringBuilder builder = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            builder.append(c >= 32 && c <= 126 ? c : '?');
        }
        return builder.toString();
    }
}
