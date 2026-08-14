package com.bankvoiceagent.industry.utilities;

import java.time.LocalDate;

public record MeterReading(String meterId, long value, LocalDate readOn) {
}
