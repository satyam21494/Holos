package com.holos.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parses and applies a Razorpay webhook event -- signature verification happens in
 * {@link RazorpayWebhookController} before this is ever called, so this class trusts its input is
 * genuinely from Razorpay.
 *
 * <p>Only {@code invoice.paid} is actually handled. {@code payment.captured} fires for every
 * captured payment, including ones with no invoice behind them (a plain payment link, for
 * instance) -- Holos's own {@link BillingInvoice} model has nothing to key a bare payment event
 * against, so acting on {@code invoice.paid} (which always carries {@code payload.invoice.entity.id})
 * is the correct, unambiguous signal. Every other event type is acknowledged and ignored rather than
 * rejected, so Razorpay does not retry events this endpoint was never meant to act on.
 */
@Service
public class RazorpayWebhookService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayWebhookService.class);
    private static final String INVOICE_PAID = "invoice.paid";

    private final ObjectMapper objectMapper;
    private final BillingInvoiceRepository invoiceRepository;

    public RazorpayWebhookService(ObjectMapper objectMapper, BillingInvoiceRepository invoiceRepository) {
        this.objectMapper = objectMapper;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public void handle(String rawBody) {
        JsonNode root = parse(rawBody);
        String event = root.path("event").asText("");
        if (!INVOICE_PAID.equals(event)) {
            log.info("Ignoring Razorpay webhook event={} (not invoice.paid)", event);
            return;
        }

        JsonNode invoiceEntity = root.path("payload").path("invoice").path("entity");
        String razorpayInvoiceId = invoiceEntity.path("id").asText(null);
        if (razorpayInvoiceId == null || razorpayInvoiceId.isBlank()) {
            log.warn("Razorpay invoice.paid webhook carried no payload.invoice.entity.id; ignoring");
            return;
        }
        String razorpayPaymentId = invoiceEntity.path("payment_id").asText(null);

        invoiceRepository.findByRazorpayInvoiceId(razorpayInvoiceId).ifPresentOrElse(
                invoice -> {
                    invoice.markPaid(razorpayPaymentId);
                    invoiceRepository.save(invoice);
                },
                () -> log.warn(
                        "Razorpay invoice.paid webhook for razorpayInvoiceId={} matched no known invoice",
                        razorpayInvoiceId)
        );
    }

    private JsonNode parse(String rawBody) {
        try {
            return objectMapper.readTree(rawBody);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Malformed Razorpay webhook payload", ex);
        }
    }
}
