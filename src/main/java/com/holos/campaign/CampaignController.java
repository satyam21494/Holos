package com.holos.campaign;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped batch calling: {@code {tenantId}} on every route, the same
 * {@code /api/v1/tenants/{tenantId}/...} shape {@code QaController} already follows, with
 * entitlement enforced centrally by {@code TenantContextInterceptor} before any method here runs.
 * Creating and starting a campaign is deliberately split into two calls — creating one queues
 * targets but places no calls; only {@link CampaignService#start} lets {@link CampaignDispatcher}
 * (itself disabled by default, see its own javadoc) begin dialing.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/campaigns")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@PathVariable String tenantId, @RequestBody CreateCampaignRequest request) {
        Campaign campaign = campaignService.create(
                tenantId, request.name(), request.phoneNumbers(), request.maxConcurrentCalls());
        return CampaignResponse.from(campaign);
    }

    /** Closes the "a tenant cannot find their own campaigns" gap: this controller previously
     * offered only get-by-id, so a client had no way to discover the ids every other endpoint
     * here is addressed by. */
    @GetMapping
    public List<CampaignResponse> list(@PathVariable String tenantId) {
        return campaignService.listForTenant(tenantId).stream().map(CampaignResponse::from).toList();
    }

    @GetMapping("/{campaignId}")
    public CampaignResponse get(@PathVariable String tenantId, @PathVariable Long campaignId) {
        return CampaignResponse.from(require(tenantId, campaignId));
    }

    @PostMapping("/{campaignId}/start")
    public CampaignResponse start(@PathVariable String tenantId, @PathVariable Long campaignId) {
        return CampaignResponse.from(campaignService.start(tenantId, campaignId));
    }

    @PostMapping("/{campaignId}/pause")
    public CampaignResponse pause(@PathVariable String tenantId, @PathVariable Long campaignId) {
        return CampaignResponse.from(campaignService.pause(tenantId, campaignId));
    }

    @GetMapping("/{campaignId}/targets")
    public List<CampaignTargetResponse> targets(@PathVariable String tenantId, @PathVariable Long campaignId) {
        require(tenantId, campaignId);
        return campaignService.targetsFor(campaignId).stream().map(CampaignTargetResponse::from).toList();
    }

    @GetMapping("/{campaignId}/summary")
    public CampaignConversionSummary summary(@PathVariable String tenantId, @PathVariable Long campaignId) {
        require(tenantId, campaignId);
        return campaignService.summarize(campaignId);
    }

    public record ContactTargetRequest(List<String> contactIds) {}

    @PostMapping("/{campaignId}/contacts")
    public java.util.Map<String, Integer> addContacts(@PathVariable String tenantId, @PathVariable Long campaignId, @RequestBody ContactTargetRequest request) {
        require(tenantId, campaignId);
        return java.util.Map.of("added", campaignService.addContacts(tenantId, campaignId, request.contactIds()));
    }

    @GetMapping("/{campaignId}/progress")
    public CampaignService.CampaignProgress progress(@PathVariable String tenantId, @PathVariable Long campaignId) {
        require(tenantId, campaignId);
        return campaignService.progress(campaignId);
    }

    private Campaign require(String tenantId, Long campaignId) {
        try {
            return campaignService.require(tenantId, campaignId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
