package com.bankvoiceagent.industry.telecom.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.telecom.NetworkServiceClient;
import com.bankvoiceagent.industry.telecom.TroubleTicket;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Customer reports that their service is not working.
 *
 * <p>Checks for a known area outage before raising anything. During a mass outage this is the
 * difference between one ticket and ten thousand: the customer gets a real answer and an ETA, and
 * the OSS is not flooded with duplicates of a fault the operator already knows about.
 *
 * <p>No confirmation step, for the same reason as a utility outage report — the customer is already
 * without service and has chosen to report it.
 */
@Component
public class FaultReportWorkflow implements LifecycleWorkflow {

    static final String SLOT_SYMPTOM = "fault_symptom";

    private final NetworkServiceClient networkServiceClient;

    public FaultReportWorkflow(NetworkServiceClient networkServiceClient) {
        this.networkServiceClient = networkServiceClient;
    }

    @Override
    public String workflowKey() {
        return "network_issue_report";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.TELECOM;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_SYMPTOM);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return ToolAuthLevel.IDENTIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<TroubleTicket> areaOutage = networkServiceClient.knownAreaOutage(
                context.tenantId(), context.customerReference());

        // Answer from the known outage instead of raising a duplicate ticket.
        return areaOutage.map(ticket -> WorkflowResult.completed(
                ticket.description() + estimate(ticket.expectedResolutionDate())
                        + " You do not need to do anything; I have linked your line to it.",
                ticket.ticketReference(),
                Map.of("areaOutage", "true", "status", ticket.status().name())));
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        String reference = networkServiceClient.raiseTicket(
                context.tenantId(),
                context.customerReference(),
                context.requireSlot(SLOT_SYMPTOM));
        return WorkflowResult.completed(
                "I have raised a fault for your line. Your ticket reference is " + reference
                        + " and an engineer will review it.",
                reference,
                Map.of("areaOutage", "false"));
    }

    @Override
    public String promptForSlot(String slotName) {
        return "What is happening with your service? For example, is it completely down or just slow?";
    }

    private String estimate(Instant expectedResolution) {
        if (expectedResolution == null) {
            return " We do not have an estimate for repair yet.";
        }
        long hours = Math.max(1, Duration.between(Instant.now(), expectedResolution).toHours());
        return " The current estimate is about " + hours + (hours == 1 ? " hour." : " hours.");
    }
}
