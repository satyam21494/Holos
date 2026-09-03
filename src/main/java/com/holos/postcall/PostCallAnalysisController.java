package com.holos.postcall;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The "API/dashboard read path" Stage 4's post-call analysis item called for — read-only, entirely
 * additive to {@link PostCallAnalysisRunner} (the sole writer). Every route here carries
 * {@code {tenantId}}, so entitlement is enforced centrally by {@code TenantContextInterceptor}
 * before any method below runs — the same convention {@code DashboardController}'s own
 * tenant-scoped route already follows, not a new authorization model.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/post-call-analysis")
public class PostCallAnalysisController {

    private final PostCallAnalysisSchemaService schemaService;
    private final PostCallAnalysisResultQueryService resultQueryService;

    public PostCallAnalysisController(
            PostCallAnalysisSchemaService schemaService,
            PostCallAnalysisResultQueryService resultQueryService
    ) {
        this.schemaService = schemaService;
        this.resultQueryService = resultQueryService;
    }

    @GetMapping("/schemas")
    public List<PostCallAnalysisSchemaResponse> schemas(@PathVariable String tenantId) {
        return schemaService.listForTenant(tenantId).stream()
                .map(schema -> PostCallAnalysisSchemaResponse.from(schema, schemaService.readFields(schema)))
                .toList();
    }

    @org.springframework.web.bind.annotation.PostMapping("/schemas")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize(com.holos.security.rbac.TenantAdminAuthorization.EXPRESSION)
    public PostCallAnalysisSchemaResponse create(@PathVariable String tenantId,
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody SchemaWriteRequest request) {
        var schema = schemaService.create(tenantId, request);
        return PostCallAnalysisSchemaResponse.from(schema, schemaService.readFields(schema));
    }

    @org.springframework.web.bind.annotation.PutMapping("/schemas/{name}")
    @org.springframework.security.access.prepost.PreAuthorize(com.holos.security.rbac.TenantAdminAuthorization.EXPRESSION)
    public PostCallAnalysisSchemaResponse update(@PathVariable String tenantId, @PathVariable String name,
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody SchemaWriteRequest request) {
        var schema = schemaService.update(tenantId, name, request);
        return PostCallAnalysisSchemaResponse.from(schema, schemaService.readFields(schema));
    }

    @GetMapping("/schemas/{name}")
    public PostCallAnalysisSchemaResponse schema(@PathVariable String tenantId, @PathVariable String name) {
        PostCallAnalysisSchema schema = schemaService.require(tenantId, name);
        return PostCallAnalysisSchemaResponse.from(schema, schemaService.readFields(schema));
    }

    /** {@code sessionId} narrows to one call's results; omitted, every result the tenant has, newest first. */
    @GetMapping("/results")
    public List<PostCallAnalysisResultResponse> results(
            @PathVariable String tenantId, @RequestParam(required = false) String sessionId
    ) {
        return resultQueryService.listForTenant(tenantId, sessionId).stream()
                .map(result -> PostCallAnalysisResultResponse.from(result, resultQueryService.readFieldValues(result)))
                .toList();
    }

    @GetMapping("/results/{resultId}")
    public PostCallAnalysisResultResponse result(@PathVariable String tenantId, @PathVariable String resultId) {
        PostCallAnalysisResult result = resultQueryService.requireForTenant(tenantId, resultId);
        return PostCallAnalysisResultResponse.from(result, resultQueryService.readFieldValues(result));
    }

    /** Every delivery attempt for one result — the webhook-delivery status a dashboard would show. */
    @GetMapping("/results/{resultId}/deliveries")
    public List<PostCallAnalysisDeliveryResponse> deliveries(
            @PathVariable String tenantId, @PathVariable String resultId
    ) {
        return resultQueryService.deliveriesForResult(tenantId, resultId).stream()
                .map(PostCallAnalysisDeliveryResponse::from)
                .toList();
    }
}
