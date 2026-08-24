package com.holos.simulation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;

public record SimulationTestCaseResponse(
        String testCaseId,
        String tenantId,
        String agentId,
        String name,
        String description,
        String personaId,
        List<SimulationTurnSpec> turns,
        Instant createdAt,
        Instant updatedAt
) {
    public static SimulationTestCaseResponse from(SimulationTestCase testCase, ObjectMapper objectMapper) {
        try {
            return new SimulationTestCaseResponse(
                    testCase.getTestCaseId(), testCase.getTenantId(), testCase.getAgentId(), testCase.getName(),
                    testCase.getDescription(), testCase.getPersonaId(),
                    objectMapper.readValue(testCase.getTurnsJson(), new TypeReference<>() {}),
                    testCase.getCreatedAt(), testCase.getUpdatedAt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored simulation test case turns are invalid JSON", e);
        }
    }
}
