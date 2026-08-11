package com.bankvoiceagent.bankapi;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class BankApiJsonReader {

    private BankApiJsonReader() {
    }

    public static String requiredText(JsonNode response, String pointer, String operation) {
        JsonNode value = response.at(pointer);
        if (value.isMissingNode() || value.isNull() || value.asText().isBlank()) {
            throw invalid(operation, pointer);
        }
        return value.asText();
    }

    public static BigDecimal requiredDecimal(JsonNode response, String pointer, String operation) {
        String value = requiredText(response, pointer, operation);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    operation,
                    null,
                    "Bank API returned an invalid amount.",
                    exception
            );
        }
    }

    public static boolean requiredBoolean(JsonNode response, String pointer, String operation) {
        JsonNode value = response.at(pointer);
        if (value.isBoolean()) {
            return value.booleanValue();
        }
        if (value.isTextual() && ("true".equalsIgnoreCase(value.textValue())
                || "false".equalsIgnoreCase(value.textValue()))) {
            return Boolean.parseBoolean(value.textValue());
        }
        throw invalid(operation, pointer);
    }

    public static LocalDate requiredDate(
            JsonNode response,
            String pointer,
            String format,
            String operation
    ) {
        String value = requiredText(response, pointer, operation);
        try {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern(format));
        } catch (IllegalArgumentException | DateTimeParseException exception) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    operation,
                    null,
                    "Bank API returned an invalid date.",
                    exception
            );
        }
    }

    public static Instant requiredInstant(JsonNode response, String pointer, String operation) {
        String value = requiredText(response, pointer, operation);
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    operation,
                    null,
                    "Bank API returned an invalid timestamp.",
                    exception
            );
        }
    }

    public static <T extends Enum<T>> T requiredEnum(
            JsonNode response,
            String pointer,
            Class<T> enumType,
            String operation
    ) {
        String value = requiredText(response, pointer, operation);
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    operation,
                    null,
                    "Bank API returned an unsupported value for " + pointer + ".",
                    exception
            );
        }
    }

    public static String maskedReference(JsonNode response, String pointer, String operation) {
        String reference = requiredText(response, pointer, operation).trim();
        return maskReference(reference);
    }

    public static String maskReference(String reference) {
        String normalizedReference = reference == null ? "" : reference.trim();
        if (normalizedReference.isBlank()) {
            return "****";
        }
        if (normalizedReference.contains("*")) {
            return normalizedReference;
        }
        String compactReference = normalizedReference.replaceAll("\\s+", "");
        int suffixStart = Math.max(0, compactReference.length() - 4);
        return "****" + compactReference.substring(suffixStart);
    }

    private static BankApiException invalid(String operation, String pointer) {
        return new BankApiException(
                BankApiFailure.INVALID_RESPONSE,
                operation,
                "Bank API response is missing required field " + pointer + "."
        );
    }
}
