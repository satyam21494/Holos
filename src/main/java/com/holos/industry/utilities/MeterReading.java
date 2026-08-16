package com.holos.industry.utilities;

import java.time.LocalDate;

public record MeterReading(String meterId, long value, LocalDate readOn) {
}
