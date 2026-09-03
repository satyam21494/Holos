package com.holos.tools.custom;

import java.util.List;

public class CustomToolConflictException extends RuntimeException {
    private final List<?> dependencies;
    public CustomToolConflictException(String message, List<?> dependencies) {
        super(message); this.dependencies = List.copyOf(dependencies);
    }
    public List<?> dependencies() { return dependencies; }
}
