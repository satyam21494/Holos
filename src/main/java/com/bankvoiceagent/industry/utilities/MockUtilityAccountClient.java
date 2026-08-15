package com.bankvoiceagent.industry.utilities;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default utility adapter, backed by memory.
 *
 * <p>Deliberately behaves like a real CIS in the ways that matter for testing the workflows: an
 * unknown customer is genuinely absent, submitted readings persist and become the next "last
 * reading", and outage state is per service address rather than global. Amounts and identifiers are
 * fabricated and must not be presented to a customer as real.
 */
@Component
@ConditionalOnProperty(name = "agent.utilities.provider", havingValue = "mock", matchIfMissing = true)
public class MockUtilityAccountClient implements UtilityAccountClient {

    private final Map<String, UtilityAccount> accounts = new ConcurrentHashMap<>();
    private final Map<String, MeterReading> readings = new ConcurrentHashMap<>();
    private final Map<String, OutageStatus> outages = new ConcurrentHashMap<>();

    @Override
    public Optional<UtilityAccount> findAccount(String tenantId, String customerReference) {
        return Optional.ofNullable(accounts.computeIfAbsent(
                key(tenantId, customerReference),
                ignored -> customerReference == null || customerReference.isBlank()
                        ? null
                        : new UtilityAccount(
                                customerReference,
                                "****" + suffix(customerReference),
                                "meter-" + suffix(customerReference),
                                "sp-" + suffix(customerReference),
                                true)
        ));
    }

    @Override
    public Optional<UtilityBill> currentBill(String tenantId, String accountReference) {
        if (accountReference == null || accountReference.isBlank()) {
            return Optional.empty();
        }
        String normalized = accountReference.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("nobill")) {
            // No bill issued yet is a distinct answer from a zero balance.
            return Optional.empty();
        }
        BillStatus status = normalized.contains("disconnect") ? BillStatus.DISCONNECTION_PENDING
                : normalized.contains("overdue") ? BillStatus.OVERDUE
                : normalized.contains("paid") ? BillStatus.PAID
                : BillStatus.OPEN;
        boolean estimated = normalized.contains("estimated");
        long consumption = normalized.contains("highusage") ? 640L : 210L;
        return Optional.of(new UtilityBill(
                "BILL-" + suffix(accountReference),
                new java.math.BigDecimal(normalized.contains("highusage") ? "4820.00" : "1640.00"),
                "INR",
                LocalDate.now().minusDays(12),
                LocalDate.now().plusDays(status == BillStatus.OPEN ? 6 : -4),
                status,
                estimated,
                consumption,
                200L
        ));
    }

    @Override
    public Optional<MeterReading> lastReading(String tenantId, String meterId) {
        return Optional.ofNullable(readings.computeIfAbsent(
                key(tenantId, meterId),
                ignored -> new MeterReading(meterId, 48250L, LocalDate.now().minusMonths(1))
        ));
    }

    @Override
    public String submitReading(String tenantId, String meterId, long readingValue) {
        readings.put(key(tenantId, meterId), new MeterReading(meterId, readingValue, LocalDate.now()));
        return "rdg_" + UUID.randomUUID();
    }

    @Override
    public OutageStatus outageStatus(String tenantId, String serviceAddressReference) {
        return outages.getOrDefault(key(tenantId, serviceAddressReference), OutageStatus.none());
    }

    @Override
    public String reportOutage(String tenantId, String serviceAddressReference, String description) {
        String reference = "otg_" + UUID.randomUUID();
        outages.put(key(tenantId, serviceAddressReference), new OutageStatus(
                true,
                reference,
                Instant.now().plus(Duration.ofHours(4)),
                "An outage has been reported and a crew is being assigned."
        ));
        return reference;
    }

    @Override
    public String providerName() {
        return "mock";
    }

    private String key(String tenantId, String value) {
        return tenantId + "|" + value;
    }

    private String suffix(String value) {
        String digits = value.replaceAll("\\D", "");
        return digits.length() >= 4 ? digits.substring(digits.length() - 4) : "0000";
    }
}
