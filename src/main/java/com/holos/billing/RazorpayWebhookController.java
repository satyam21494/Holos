package com.holos.billing;

import com.holos.observability.OperationalMetrics;
import com.holos.voice.TelephonySignatureValidator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Not tenant-scoped ({@code /webhooks/razorpay}, not {@code /api/v1/tenants/{tenantId}/...}) --
 * Razorpay's webhook is configured once per Razorpay account in their Dashboard, the same way
 * {@code /voice/twilio/inbound} and {@code /openai/realtime/incoming} are platform-level callback
 * URLs, not per-tenant ones. See {@code SecurityConfig} for why this path is {@code permitAll} --
 * there is no tenant principal to authenticate as, the same reasoning those routes already
 * document; this endpoint's actual protection is the signature check below, not Spring Security.
 *
 * <p>{@code rawBody} is bound as a plain {@code String}, not a typed DTO -- Razorpay's signature is
 * computed over the exact, unparsed request bytes (see {@code TelephonySignatureValidator}'s own
 * javadoc), so the raw body has to survive intact for verification before {@link RazorpayWebhookService}
 * ever deserializes it.
 */
@RestController
@RequestMapping("/webhooks/razorpay")
@EnableConfigurationProperties(RazorpayWebhookProperties.class)
public class RazorpayWebhookController {

    private final RazorpayWebhookProperties properties;
    private final RazorpayWebhookService webhookService;
    private final TelephonySignatureValidator signatureValidator;
    private final OperationalMetrics operationalMetrics;

    public RazorpayWebhookController(
            RazorpayWebhookProperties properties,
            RazorpayWebhookService webhookService,
            TelephonySignatureValidator signatureValidator,
            OperationalMetrics operationalMetrics
    ) {
        this.properties = properties;
        this.webhookService = webhookService;
        this.signatureValidator = signatureValidator;
        this.operationalMetrics = operationalMetrics;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void receive(
            @RequestBody String rawBody,
            @RequestHeader(name = "X-Razorpay-Signature", required = false) String signature
    ) {
        if (!signatureValidator.isValidRazorpaySignature(rawBody, signature, properties.getWebhookSecret())) {
            operationalMetrics.recordWebhookSignatureFailure("RAZORPAY");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid Razorpay webhook signature");
        }
        webhookService.handle(rawBody);
    }
}
