package com.bankvoiceagent.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Connects a spoken conversation to a {@link LifecycleWorkflow}.
 *
 * <p>Resolves the workflow for the caller's industry, builds a {@link WorkflowContext} from what the
 * session has collected so far, and runs it. The executor still owns the phase ordering — this only
 * decides <em>which</em> workflow runs and hands it what the conversation knows.
 */
@Service
public class LifecycleConversationRouter {

    private final LifecycleWorkflowRegistry registry;
    private final WorkflowExecutor executor;
    private final TenantOnboardingService tenantOnboardingService;
    private final TenantPolicyProvider policyProvider;

    public LifecycleConversationRouter(
            LifecycleWorkflowRegistry registry,
            WorkflowExecutor executor,
            TenantOnboardingService tenantOnboardingService,
            TenantPolicyProvider policyProvider
    ) {
        this.registry = registry;
        this.executor = executor;
        this.tenantOnboardingService = tenantOnboardingService;
        this.policyProvider = policyProvider;
    }

    /**
     * The workflow this intent would reach for this session's tenant, if any.
     *
     * <p>Registration makes a workflow available to the platform; the tenant's policy decides whether
     * it is available to <em>this</em> caller. A discom that does not run a self-service outage report
     * must not get one because the code shipped with it, so an unenabled workflow resolves to empty
     * and the caller is handed to a person rather than being served a workflow their utility does not
     * operate.
     */
    public Optional<LifecycleWorkflow> resolve(CallSession session, CallIntent intent) {
        return registry.forIntent(industryFor(session), intent)
                .filter(workflow -> policyProvider
                        .utilityPolicyFor(session.getTenantId())
                        .allows(workflow.workflowKey()));
    }

    /**
     * The workflow a part-finished run belongs to, so a resumed conversation continues correctly.
     *
     * <p>Deliberately not policy-filtered. Entry is where reachability is decided; a run that already
     * began was allowed when it began, and dropping it mid-way because an operator changed
     * configuration would strand a caller who has already given a slot with no way to finish or be
     * told why.
     */
    public Optional<LifecycleWorkflow> resume(CallSession session) {
        String key = session.getPendingWorkflowKey();
        return key == null ? Optional.empty() : registry.find(key);
    }

    public WorkflowResult run(CallSession session, LifecycleWorkflow workflow) {
        session.beginWorkflowRun(workflow.workflowKey());
        return executor.run(workflow, contextFor(session));
    }

    private WorkflowContext contextFor(CallSession session) {
        return new WorkflowContext(
                session.getTenantId(),
                session.getSessionId(),
                session.getCustomerId(),
                session.getVerification(),
                session.isPendingActionConfirmed(),
                session.workflowSlots()
        );
    }

    /**
     * The browser demo tenant is not an onboarded record, and an unknown tenant must not silently
     * borrow another industry's workflows — both resolve to utilities only because that is the
     * pilot vertical, and neither should reach a financial workflow.
     */
    private IndustryType industryFor(CallSession session) {
        String tenantId = session.getTenantId();
        if (tenantId == null || tenantId.isBlank() || CallSession.DEFAULT_TENANT_ID.equals(tenantId)) {
            return IndustryType.UTILITIES;
        }
        try {
            return tenantOnboardingService.requireActive(tenantId).getIndustry();
        } catch (RuntimeException exception) {
            return IndustryType.UTILITIES;
        }
    }
}
