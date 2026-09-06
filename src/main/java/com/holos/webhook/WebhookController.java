package com.holos.webhook;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The generic webhook mechanism Make/n8n/GoHighLevel (or a tenant's own endpoint) all consume
 * identically — register a URL and an optional event-type filter, receive a signed JSON POST for
 * every matching {@code OutboxEvent} from then on ({@link WebhookDeliveryRelay}, disabled by
 * default). Tenant-scoped the same way {@code CampaignController} already is; entitlement enforced
 * centrally by {@code TenantContextInterceptor} before any method here runs. {@code TENANT_ADMIN}
 * -or-higher only -- see {@code com.holos.security.rbac.TenantAdminAuthorization}.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/webhooks")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class WebhookController {

    private final WebhookSubscriptionService service;

    public WebhookController(WebhookSubscriptionService service) {
        this.service = service;
    }

    /** The only response that ever carries {@code secret} — see
     * {@link WebhookSubscriptionResponse}'s own javadoc for why. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebhookSubscriptionResponse create(
            @PathVariable String tenantId, @RequestBody CreateWebhookSubscriptionRequest request
    ) {
        WebhookSubscription subscription = service.create(tenantId, request.targetUrl(), request.eventTypes());
        return WebhookSubscriptionResponse.withSecret(subscription);
    }

    @GetMapping
    public List<WebhookSubscriptionResponse> list(@PathVariable String tenantId) {
        return service.listForTenant(tenantId).stream().map(WebhookSubscriptionResponse::from).toList();
    }

    /** Delivery history is tenant-visible, while subscription secrets remain write-only. */
    @GetMapping("/deliveries")
    public List<WebhookDelivery> deliveries(@PathVariable String tenantId) {
        return service.deliveriesForTenant(tenantId);
    }

    /** A real, immediate retry — see {@link WebhookSubscriptionService#retryDelivery}'s own
     * javadoc for why this does not simply wait on the (disabled-by-default) relay's next poll. */
    @PostMapping("/deliveries/{deliveryId}/retry")
    public WebhookDelivery retryDelivery(@PathVariable String tenantId, @PathVariable Long deliveryId) {
        try {
            return service.retryDelivery(tenantId, deliveryId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @DeleteMapping("/{subscriptionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String tenantId, @PathVariable Long subscriptionId) {
        try {
            service.delete(tenantId, subscriptionId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
