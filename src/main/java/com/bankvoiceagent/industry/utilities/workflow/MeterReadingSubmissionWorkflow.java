package com.bankvoiceagent.industry.utilities.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.utilities.MeterReading;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.bankvoiceagent.industry.utilities.UtilityCustomerClient;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import com.bankvoiceagent.tenant.policy.UtilityPolicy;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.SpokenNumbers;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Customer submits their own meter reading.
 *
 * <p>The validation is the substance here. A misheard reading is the common failure on a voice
 * channel, and an accepted bad reading produces a wrong bill — so a reading that goes backwards or
 * jumps implausibly is refused and explained rather than submitted.
 */
@Component
public class MeterReadingSubmissionWorkflow implements LifecycleWorkflow {

    static final String SLOT_READING = "meter_reading";

    private final UtilityCustomerClient utilityAccountClient;
    private final TenantPolicyProvider policyProvider;

    public MeterReadingSubmissionWorkflow(
            UtilityCustomerClient utilityAccountClient,
            TenantPolicyProvider policyProvider
    ) {
        this.utilityAccountClient = utilityAccountClient;
        this.policyProvider = policyProvider;
    }

    @Override
    public String workflowKey() {
        return "meter_reading_submission";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.UTILITIES;
    }

    @Override
    public Optional<CallIntent> servesIntent() {
        return Optional.of(CallIntent.METER_READING);
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_READING);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        // Submitting a reading changes what the customer is billed, so it needs a verified customer.
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return true;
    }

    @Override
    public List<String> validate(WorkflowContext context) {
        UtilityPolicy policy = policyProvider.utilityPolicyFor(context.tenantId());
        if (!policy.acceptsSelfReadings()) {
            // Some networks do not accept a customer-submitted reading at all. Saying so is better
            // than taking one and quietly discarding it.
            return List.of("This account's readings are taken by a meter reader, so I cannot submit "
                    + "one for you. I can put you through if you would like to discuss it.");
        }

        List<String> problems = new ArrayList<>();
        String raw = context.slot(SLOT_READING).orElse("");
        String digits = raw.replaceAll("\\D", "");

        if (digits.isEmpty()) {
            problems.add("I did not catch a meter reading. Could you read me the numbers on the dial?");
            return problems;
        }

        long value;
        try {
            value = Long.parseLong(digits);
        } catch (NumberFormatException exception) {
            problems.add("That reading was longer than I expected. Could you read just the numbers on the dial?");
            return problems;
        }

        Optional<UtilityAccount> account = account(context);
        if (account.isEmpty()) {
            problems.add("I could not find a meter on your account.");
            return problems;
        }

        Optional<MeterReading> previous = utilityAccountClient.lastReading(
                context.tenantId(), account.get().meterId());
        if (previous.isPresent()) {
            long last = previous.get().value();
            if (value < last) {
                // A mechanical meter rolls over at its dial count: 99,850 becomes 00,120 and the
                // customer is reading it correctly. Refusing that as "meters only count up" would
                // send a legitimate reading to a human every time a dial wraps.
                if (!plausibleRollover(last, value, policy)) {
                    problems.add("That reading is lower than your last one of " + last
                            + ". Meters only count up, so could you check and read it again?");
                }
            } else if (value - last > policy.implausibleIncrease()) {
                problems.add("That reading is much higher than I would expect against your last one of "
                        + last + ". Could you read it back to me once more?");
            }
        }
        return problems;
    }

    /**
     * True when reading {@code value} as a post-rollover figure implies plausible consumption.
     *
     * <p>The single test is whether the wrapped consumption is believable. That is enough to
     * separate a real rollover from a misheard reading without a second rule: against a last reading
     * of 99,850, a new reading of 120 implies 270 units and is accepted; against 48,250, a reading of
     * 100 implies over 51,000 units and is refused.
     */
    private boolean plausibleRollover(long last, long value, UtilityPolicy policy) {
        long rollPoint = (long) Math.pow(10, String.valueOf(last).length());
        long wrappedConsumption = (rollPoint - last) + value;
        return wrappedConsumption > 0 && wrappedConsumption <= policy.implausibleIncrease();
    }

    @Override
    public String confirmationPrompt(WorkflowContext context) {
        return "Just to confirm: your meter reading is "
                + context.requireSlot(SLOT_READING).replaceAll("\\D", "")
                + ". Should I submit it?";
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        UtilityAccount account = account(context).orElseThrow();
        long value = Long.parseLong(context.requireSlot(SLOT_READING).replaceAll("\\D", ""));

        String reference = utilityAccountClient.submitReading(context.tenantId(), account.meterId(), value);
        return WorkflowResult.completed(
                "Thank you, I have submitted your reading of " + value
                        + ". Your reference is " + reference + ".",
                reference,
                Map.of("meterId", account.meterId(), "reading", String.valueOf(value))
        );
    }

    /**
     * The match is bounded at both ends by the tenant's meter length. The upper bound is the load
     * bearing one: {@link UtilityPolicy} caps it below payment-card length, so a card number spoken
     * by mistake is structurally incapable of being captured as a reading whatever a tenant
     * configures.
     */
    @Override
    public Optional<String> extractSlotValue(String slotName, String rawUtterance, String tenantId) {
        if (!SLOT_READING.equals(slotName) || rawUtterance == null) {
            return Optional.empty();
        }
        UtilityPolicy policy = policyProvider.utilityPolicyFor(tenantId);
        int min = policy.meterDigitsMin();
        int max = policy.meterDigitsMax();

        Matcher matcher = Pattern.compile("\\b(\\d{" + min + "," + max + "})\\b").matcher(rawUtterance);
        if (matcher.find()) {
            return Optional.of(matcher.group(1));
        }
        // Callers read a dial digit by digit, and speech recognition often returns those as words.
        return SpokenNumbers.digits(rawUtterance, min, max);
    }

    @Override
    public String promptForSlot(String slotName) {
        return "What is the reading on your meter?";
    }

    private Optional<UtilityAccount> account(WorkflowContext context) {
        return utilityAccountClient.findAccount(context.tenantId(), context.customerReference());
    }
}
