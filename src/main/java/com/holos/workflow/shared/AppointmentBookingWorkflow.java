package com.holos.workflow.shared;

import com.holos.industry.IndustryType;
import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import com.holos.integration.SchedulingPort;
import com.holos.tools.ToolAuthLevel;
import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.WorkflowContext;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowResult;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Booking an appointment is the same conversation in healthcare, hotels, consumer services, and
 * telecom installation: find a slot, agree it, hold it. Only the vocabulary and the authentication
 * bar differ.
 *
 * <p>Implemented once and parameterised rather than copied per vertical, because four near-identical
 * copies would drift — and the copy that drifts is the one that forgets to confirm before booking.
 */
public class AppointmentBookingWorkflow implements LifecycleWorkflow {

    public static final String SLOT_PREFERRED_TIME = "preferred_time";

    /** How far ahead to offer slots when the customer has not named a specific time. */
    private static final Duration SEARCH_WINDOW = Duration.ofDays(7);

    private final String workflowKey;
    private final IndustryType industry;
    private final String serviceType;
    private final ToolAuthLevel authLevel;
    private final String slotPrompt;
    private final SchedulingPort schedulingPort;

    public AppointmentBookingWorkflow(
            String workflowKey,
            IndustryType industry,
            String serviceType,
            ToolAuthLevel authLevel,
            String slotPrompt,
            SchedulingPort schedulingPort
    ) {
        this.workflowKey = workflowKey;
        this.industry = industry;
        this.serviceType = serviceType;
        this.authLevel = authLevel;
        this.slotPrompt = slotPrompt;
        this.schedulingPort = schedulingPort;
    }

    @Override
    public String workflowKey() {
        return workflowKey;
    }

    @Override
    public IndustryType industry() {
        return industry;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_PREFERRED_TIME);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return authLevel;
    }

    @Override
    public boolean requiresConfirmation() {
        // Booking holds a real resource — a clinician, a room, an engineer's van.
        return true;
    }

    @Override
    public List<String> validate(WorkflowContext context) {
        if (availableSlots(context).isEmpty()) {
            return List.of("I do not have any availability in the next week. "
                    + "Let me put you through to someone who can look further ahead.");
        }
        return List.of();
    }

    @Override
    public String confirmationPrompt(WorkflowContext context) {
        AppointmentSlot slot = availableSlots(context).get(0);
        return "I can offer " + slot.startsAt() + " with " + slot.resourceName()
                + ". Shall I book that?";
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        List<AppointmentSlot> slots = availableSlots(context);
        if (slots.isEmpty()) {
            // Availability can disappear between confirming and booking.
            return WorkflowResult.handedOff(
                    "That time has just been taken. I will connect you with someone to find another.",
                    WorkflowPhase.ACTION);
        }

        AppointmentSlot slot = slots.get(0);
        AppointmentResult result = schedulingPort.book(new AppointmentRequest(
                context.tenantId(),
                context.customerReference(),
                slot.slotId(),
                serviceType,
                context.slot(SLOT_PREFERRED_TIME).orElse(null)
        ));

        if (!result.successful()) {
            return WorkflowResult.handedOff(
                    "I could not hold that appointment. I will connect you with someone who can.",
                    WorkflowPhase.ACTION);
        }

        return WorkflowResult.completed(
                "That is booked for " + result.startsAt() + ". Your reference is "
                        + result.appointmentId() + ".",
                result.appointmentId(),
                Map.of("serviceType", serviceType)
        );
    }

    @Override
    public String promptForSlot(String slotName) {
        return slotPrompt;
    }

    private List<AppointmentSlot> availableSlots(WorkflowContext context) {
        Instant from = Instant.now();
        return schedulingPort.findAvailableSlots(context.tenantId(), serviceType, from, from.plus(SEARCH_WINDOW));
    }
}
