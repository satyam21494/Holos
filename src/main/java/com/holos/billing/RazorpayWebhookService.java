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
 * <p>Three event types are handled, each chosen for the same reason: an unambiguous link back to
 * a {@link BillingInvoice}. {@code payment.captured}/a bare {@code payment.failed} with no
 * {@code invoice_id} fire for payments with no invoice behind them (a plain payment link, for
 * instance) -- Holos's own {@link BillingInvoice} model has nothing to key those against, so they
 * stay ignored:
 * <ul>
 *   <li>{@code invoice.paid} -- {@code payload.invoice.entity.id}/{@code .payment_id}. Marks the
 *       invoice paid and resolves any outstanding failure via {@link BillingDunningService}.</li>
 *   <li>{@code payment.failed} -- {@code payload.payment.entity.invoice_id}/{@code .error_code}/
 *       {@code .error_description}. Only acted on when {@code invoice_id} is present (Razorpay's
 *       own field for "this payment attempt was against this invoice"; confirmed against
 *       Razorpay's own payments-webhook payload docs, not assumed). Records a failure and
 *       escalates via {@link BillingDunningService}.</li>
 *   <li>{@code invoice.expired} -- {@code payload.invoice.entity.id}. Razorpay's own documented
 *       invoice events are {@code invoice.paid}/{@code invoice.partially_paid}/{@code
 *       invoice.expired} -- there is no {@code invoice.payment_failed} event, so this is the real
 *       terminal "this invoice will not be paid on its own" signal, distinct from an individual
 *       failed attempt while the invoice is still open.</li>
 * </ul>
 * Every other event type is acknowledged and ignored rather than rejected, so Razorpay does not
 * retry events this endpoint was never meant to act on.
 */
@Service
public class RazorpayWebhookService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayWebhookService.class);
    private static final String INVOICE_PAID = "invoice.paid";
    private static final String PAYMENT_FAILED = "payment.failed";
    private static final String INVOICE_EXPIRED = "invoice.expired";

    private final ObjectMapper objectMapper;
    private final BillingInvoiceRepository invoiceRepository;
    private final BillingDunningService dunningService;

    public RazorpayWebhookService(
            ObjectMapper objectMapper, BillingInvoiceRepository invoiceRepository, BillingDunningService dunningService
    ) {
        this.objectMapper = objectMapper;
        this.invoiceRepository = invoiceRepository;
        this.dunningService = dunningService;
    }

    @Transactional
    public void handle(String rawBody) {
        JsonNode root = parse(rawBody);
        String event = root.path("event").asText("");
        switch (event) {
            case INVOICE_PAID -> handleInvoicePaid(root);
            case PAYMENT_FAILED -> handlePaymentFailed(root);
            case INVOICE_EXPIRED -> handleInvoiceExpired(root);
            default -> log.info("Ignoring Razorpay webhook event={} (not handled)", event);
        }
    }

    private void handleInvoicePaid(JsonNode root) {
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
                    dunningService.recordSuccess(invoice);
                },
                () -> log.warn(
                        "Razorpay invoice.paid webhook for razorpayInvoiceId={} matched no known invoice",
                        razorpayInvoiceId)
        );
    }

    private void handlePaymentFailed(JsonNode root) {
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        String razorpayInvoiceId = paymentEntity.path("invoice_id").asText(null);
        if (razorpayInvoiceId == null || razorpayInvoiceId.isBlank()) {
            log.info("Ignoring Razorpay payment.failed webhook with no invoice_id (not invoice-linked)");
            return;
        }
        String razorpayPaymentId = paymentEntity.path("id").asText(null);
        String errorCode = paymentEntity.path("error_code").asText(null);
        String errorDescription = paymentEntity.path("error_description").asText(null);

        invoiceRepository.findByRazorpayInvoiceId(razorpayInvoiceId).ifPresentOrElse(
                invoice -> dunningService.recordFailure(invoice, razorpayPaymentId, errorCode, errorDescription),
                () -> log.warn(
                        "Razorpay payment.failed webhook for razorpayInvoiceId={} matched no known invoice",
                        razorpayInvoiceId)
        );
    }

    private void handleInvoiceExpired(JsonNode root) {
        String razorpayInvoiceId = root.path("payload").path("invoice").path("entity").path("id").asText(null);
        if (razorpayInvoiceId == null || razorpayInvoiceId.isBlank()) {
            log.warn("Razorpay invoice.expired webhook carried no payload.invoice.entity.id; ignoring");
            return;
        }

        invoiceRepository.findByRazorpayInvoiceId(razorpayInvoiceId).ifPresentOrElse(
                invoice -> {
                    if (invoice.getStatus() != BillingInvoiceStatus.PAID) {
                        invoice.markFailed();
                        invoiceRepository.save(invoice);
                        dunningService.recordFailure(invoice, null, "invoice_expired",
                                "Invoice payment window expired without payment");
                    }
                },
                () -> log.warn(
                        "Razorpay invoice.expired webhook for razorpayInvoiceId={} matched no known invoice",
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
