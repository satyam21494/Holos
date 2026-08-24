package com.holos.simulation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;

public record SimulationPersonaResponse(
        String personaId,
        String tenantId,
        String name,
        String description,
        String objective,
        Map<String, String> variables,
        Instant createdAt,
        Instant updatedAt
) {
    public static SimulationPersonaResponse from(SimulationPersona persona, ObjectMapper objectMapper) {
        try {
            return new SimulationPersonaResponse(
                    persona.getPersonaId(), persona.getTenantId(), persona.getName(), persona.getDescription(),
                    persona.getObjective(), objectMapper.readValue(persona.getVariablesJson(), Map.class),
                    persona.getCreatedAt(), persona.getUpdatedAt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored simulation persona variables are invalid JSON", e);
        }
    }
}
