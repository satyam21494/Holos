package com.bankvoiceagent.industry.utilities;

public enum BillStatus {
    /** Issued and not yet due. */
    OPEN,
    /** Paid in full. */
    PAID,
    /** Past its due date. */
    OVERDUE,
    /** Overdue far enough that supply is at risk. */
    DISCONNECTION_PENDING;

    public boolean owing() {
        return this == OPEN || this == OVERDUE || this == DISCONNECTION_PENDING;
    }
}
