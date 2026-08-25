package com.holos.provider.plivo;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/plivo/numbers")
@ConditionalOnProperty(name = "agent.voice.plivo.number-management-enabled", havingValue = "true")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class PlivoNumberController {
    private final PlivoNumberService service;
    public PlivoNumberController(PlivoNumberService service) { this.service = service; }

    @GetMapping
    public List<PlivoAvailableNumber> search(@PathVariable String tenantId,
            @RequestParam String countryIso, @RequestParam(required = false) PlivoNumberType type,
            @RequestParam(required = false) String pattern, @RequestParam(required = false) String npanxx,
            @RequestParam(required = false) String localCallingArea, @RequestParam(required = false) String region,
            @RequestParam(required = false) String city, @RequestParam(required = false) String services,
            @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
        return service.search(tenantId, new PlivoNumberSearchRequest(countryIso, type, pattern, npanxx,
                localCallingArea, region, city, services, limit, offset));
    }

    @GetMapping("/owned")
    public List<PlivoManagedNumber> owned(@PathVariable String tenantId) { return service.owned(tenantId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlivoManagedNumber purchase(@PathVariable String tenantId, @Valid @RequestBody PurchaseRequest request) {
        return service.purchase(tenantId, request.number(), request.type(), request.countryIso(), request.alias(), request.appId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable String tenantId, @PathVariable Long id) { service.release(tenantId, id); }

    public record PurchaseRequest(@NotBlank String number, @NotNull PlivoNumberType type,
                                  @NotBlank String countryIso, String alias, String appId) { }
}
