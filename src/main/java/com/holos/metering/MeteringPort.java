package com.holos.metering;

/**
 * Forwards usage to an external usage-based billing platform.
 *
 * <p>Deliberately narrow: recording usage locally ({@link UsageLedgerEntry}) is not optional
 * platform behaviour, but which external billing platform a tenant's usage is forwarded to is —
 * exactly the ports-and-adapters shape used everywhere else in this codebase. A tenant with no
 * provider configured still gets a complete local ledger; only the external forwarding is a no-op.
 */
public interface MeteringPort {

    void record(UsageEvent event);
}
