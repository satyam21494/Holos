package com.holos.monitoring;
public record SupervisorControlResult(boolean accepted, String providerReference, String message) { }
