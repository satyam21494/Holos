package com.holos.metering;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercises the real persistence path — an in-memory fake would never catch a rounding/grouping
 * bug in how multiple ledger rows for the same component get summed.
 */
@SpringBootTest
@Transactional
class UsageLedgerQueryServiceTest {

    private static final String TENANT = "usage-query-tenant";

    @Autowired
    private UsageLedgerQueryService queryService;

    @Autowired
    private UsageLedgerRepository repository;

    @Test
    void sumsMultipleEntriesForTheSameComponent() {
        repository.save(new UsageLedgerEntry(
                new UsageEvent(TENANT, "call-1", UsageComponent.LLM, new BigDecimal("100"), "tokens", Instant.now())));
        repository.save(new UsageLedgerEntry(
                new UsageEvent(TENANT, "call-1", UsageComponent.LLM, new BigDecimal("50"), "tokens", Instant.now())));
        repository.save(new UsageLedgerEntry(
                new UsageEvent(TENANT, "call-1", UsageComponent.STT, new BigDecimal("2.5"), "min", Instant.now())));

        var breakdown = queryService.breakdownForCall(TENANT, "call-1");

        assertThat(breakdown).hasSize(2);
        assertThat(breakdown).anySatisfy(total -> {
            assertThat(total.component()).isEqualTo(UsageComponent.LLM);
            assertThat(total.quantity()).isEqualByComparingTo("150");
            assertThat(total.unit()).isEqualTo("tokens");
        });
        assertThat(breakdown).anySatisfy(total -> {
            assertThat(total.component()).isEqualTo(UsageComponent.STT);
            assertThat(total.quantity()).isEqualByComparingTo("2.5");
        });
    }

    @Test
    void aCallWithNoUsageReturnsAnEmptyBreakdown() {
        assertThat(queryService.breakdownForCall(TENANT, "call-never-recorded")).isEmpty();
    }

    @Test
    void anotherTenantsUsageForTheSameCallIdIsExcluded() {
        repository.save(new UsageLedgerEntry(
                new UsageEvent("other-tenant", "call-shared-id", UsageComponent.TTS, BigDecimal.TEN, "min", Instant.now())));

        assertThat(queryService.breakdownForCall(TENANT, "call-shared-id")).isEmpty();
    }
}
