package com.holos.industry.financial;

import com.holos.industry.IndustryType;
import com.holos.industry.workflow.IndustryWorkflowRequest;
import com.holos.industry.workflow.IndustryWorkflowResponse;
import com.holos.industry.workflow.IndustryWorkflowService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The {@code financial-services} equivalent of {@code InsuranceWorkflowController} et al. --
 * every other industry this codebase supports (insurance, retail, hotels, healthcare, utilities,
 * restaurants, telecom) has had one of these since {@link IndustryWorkflowService} was built;
 * financial services, the platform's own primary BFSI focus, was the one industry missing this
 * controller. {@link FinancialServicesModule} already declares every {@code workflowKey} this
 * accepts (card_block, loan_missed_payment_inquiry, fraud_report, etc.) -- only the REST surface
 * to reach it was absent, which meant {@code GET .../financial-services/requests} 404'd for every
 * financial-services tenant even though the domain service underneath was fully wired.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/financial-services/requests")
public class FinancialServicesWorkflowController {
    private final IndustryWorkflowService service;

    public FinancialServicesWorkflowController(IndustryWorkflowService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryWorkflowResponse create(@PathVariable String tenantId, @Valid @RequestBody IndustryWorkflowRequest request) {
        return service.create(tenantId, IndustryType.FINANCIAL_SERVICES, request);
    }

    @GetMapping
    public List<IndustryWorkflowResponse> list(@PathVariable String tenantId) {
        return service.list(tenantId, IndustryType.FINANCIAL_SERVICES);
    }

    @GetMapping("/{requestId}")
    public IndustryWorkflowResponse get(@PathVariable String tenantId, @PathVariable String requestId) {
        return service.get(tenantId, IndustryType.FINANCIAL_SERVICES, requestId);
    }
}
