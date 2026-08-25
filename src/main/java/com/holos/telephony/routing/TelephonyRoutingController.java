package com.holos.telephony.routing;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Control-plane APIs for carrier routing, caller identity, and call admission policy. */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/telephony/routing")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class TelephonyRoutingController {

    private final TelephonyRoutingService service;

    public TelephonyRoutingController(TelephonyRoutingService service) {
        this.service = service;
    }

    @GetMapping("/routes")
    public List<TelephonyRoute> routes(@PathVariable String tenantId) {
        return service.listRoutes(tenantId);
    }

    @PostMapping("/routes")
    @ResponseStatus(HttpStatus.CREATED)
    public TelephonyRoute createRoute(
            @PathVariable String tenantId, @Valid @RequestBody CreateTelephonyRouteRequest request
    ) {
        return service.createRoute(tenantId, request);
    }

    @PostMapping("/routes/{routeId}/health")
    @ResponseStatus(HttpStatus.CREATED)
    public TelephonyRouteHealthSample recordHealth(
            @PathVariable String tenantId,
            @PathVariable String routeId,
            @Valid @RequestBody RecordRouteHealthRequest request
    ) {
        return service.recordHealth(tenantId, routeId, request);
    }

    @GetMapping("/routes/{routeId}/health/latest")
    public TelephonyRouteHealthSample latestHealth(
            @PathVariable String tenantId, @PathVariable String routeId
    ) {
        return service.latestHealth(tenantId, routeId).orElse(null);
    }

    @PostMapping("/evaluate")
    public TelephonyRoutingDecisionResponse evaluate(
            @PathVariable String tenantId, @Valid @RequestBody EvaluateTelephonyRouteRequest request
    ) {
        return service.evaluate(tenantId, request);
    }

    @GetMapping("/caller-identities")
    public List<TelephonyCallerIdentity> callerIdentities(@PathVariable String tenantId) {
        return service.listCallerIdentities(tenantId);
    }

    @PostMapping("/caller-identities")
    @ResponseStatus(HttpStatus.CREATED)
    public TelephonyCallerIdentity createCallerIdentity(
            @PathVariable String tenantId, @Valid @RequestBody CreateCallerIdentityRequest request
    ) {
        return service.createCallerIdentity(tenantId, request);
    }

    @GetMapping("/caller-identities/{identityId}")
    public TelephonyCallerIdentity callerIdentity(
            @PathVariable String tenantId, @PathVariable String identityId
    ) {
        return service.callerIdentity(tenantId, identityId);
    }

    /**
     * Provider callback/adapter handoff. The caller must be a trusted provider integration in a
     * production deployment; the same tenant-admin gate is used for now because this endpoint is
     * control-plane state, not a public telephony webhook.
     */
    @PostMapping("/caller-identities/{identityId}/provider-status")
    public TelephonyCallerIdentity applyCallerIdentityStatus(
            @PathVariable String tenantId,
            @PathVariable String identityId,
            @Valid @RequestBody ApplyCallerIdentityStatusRequest request
    ) {
        return service.applyCallerIdentityStatus(tenantId, identityId, request);
    }

    @GetMapping("/geo-policies")
    public List<TelephonyGeoPolicy> geoPolicies(@PathVariable String tenantId) {
        return service.listGeoPolicies(tenantId);
    }

    @PostMapping("/geo-policies")
    @ResponseStatus(HttpStatus.CREATED)
    public TelephonyGeoPolicy createGeoPolicy(
            @PathVariable String tenantId, @Valid @RequestBody UpsertTelephonyGeoPolicyRequest request
    ) {
        return service.createGeoPolicy(tenantId, request);
    }

    @GetMapping("/decisions")
    public List<TelephonyRouteDecision> decisions(@PathVariable String tenantId) {
        return service.decisions(tenantId);
    }
}
