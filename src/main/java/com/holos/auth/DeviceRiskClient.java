package com.holos.auth;

public interface DeviceRiskClient {

    RiskAssessment assess(String customerId, String callSessionId, String deviceId, String channel);
}
