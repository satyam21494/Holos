package com.holos.metering;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsageLedgerRepository extends JpaRepository<UsageLedgerEntry, Long> {
}
