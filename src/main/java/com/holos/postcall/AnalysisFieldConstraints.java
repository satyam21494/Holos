package com.holos.postcall;

public record AnalysisFieldConstraints(Integer minLength, Integer maxLength, Double minimum, Double maximum) {
    public AnalysisFieldConstraints {
        if (minLength != null && (minLength < 0 || minLength > 500)
                || maxLength != null && (maxLength < 0 || maxLength > 500)
                || minLength != null && maxLength != null && minLength > maxLength) {
            throw new IllegalArgumentException("Text length constraints must be ordered bounds from 0 to 500.");
        }
        if (minimum != null && !Double.isFinite(minimum) || maximum != null && !Double.isFinite(maximum)
                || minimum != null && maximum != null && minimum > maximum) {
            throw new IllegalArgumentException("Numeric constraints must be finite and minimum must not exceed maximum.");
        }
    }
}
