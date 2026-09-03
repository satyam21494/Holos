package com.holos.postcall;

import java.util.List;
import java.util.Objects;

/**
 * One tenant-declared extraction target within an {@link ExtractionSchema}.
 *
 * @param key         stable identifier for this field, referenced in a stored analysis result
 * @param label       human-readable prompt, e.g. shown in a dashboard or handed to the extractor
 * @param type        the closed vocabulary of shapes this field may take
 * @param options     the closed choice list for a {@link AnalysisFieldType#SELECTOR} field; empty
 *                    for every other type
 */
public record AnalysisField(String key, String label, AnalysisFieldType type, List<String> options,
        boolean required, AnalysisFieldConstraints constraints) {

    public AnalysisField(String key, String label, AnalysisFieldType type, List<String> options) {
        this(key, label, type, options, false, null);
    }

    public AnalysisField {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(type, "type");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Analysis field key must not be blank.");
        }
        if (label.isBlank()) {
            throw new IllegalArgumentException("Analysis field label must not be blank.");
        }
        if (key.length() > 100 || label.length() > 500) throw new IllegalArgumentException("Field key or label exceeds allowed length.");
        if (constraints != null) {
            if (type != AnalysisFieldType.TEXT && (constraints.minLength() != null || constraints.maxLength() != null)) {
                throw new IllegalArgumentException("Text length constraints apply only to TEXT fields.");
            }
            if (type != AnalysisFieldType.NUMBER && (constraints.minimum() != null || constraints.maximum() != null)) {
                throw new IllegalArgumentException("Numeric bounds apply only to NUMBER fields.");
            }
        }
        options = options == null ? List.of() : List.copyOf(options);
        if (type == AnalysisFieldType.SELECTOR && options.size() < 2) {
            throw new IllegalArgumentException(
                    "Selector field " + key + " must declare at least two options.");
        }
        if (type != AnalysisFieldType.SELECTOR && !options.isEmpty()) {
            throw new IllegalArgumentException(
                    "Field " + key + " is " + type + " and must not declare options.");
        }
        if (options.stream().anyMatch(option -> option == null || option.isBlank())) {
            throw new IllegalArgumentException("Selector field " + key + " has a blank option.");
        }
        if (options.size() > 100 || options.stream().anyMatch(option -> option.length() > 200)
                || new java.util.HashSet<>(options).size() != options.size()) {
            throw new IllegalArgumentException("Selector options must be unique, at most 100 choices of 200 characters each.");
        }
    }
}
