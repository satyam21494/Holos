package com.bankvoiceagent.events;

public enum OutboxEventStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
