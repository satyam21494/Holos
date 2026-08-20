package com.holos.conductor;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The "draft your first agent" card on {@code /console} — see {@link ConductorService} for why
 * this produces a real, immediately-deployable {@code SINGLE_PROMPT} agent, not a preview. */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/conductor")
public class ConductorController {

    private final ConductorService conductorService;

    public ConductorController(ConductorService conductorService) {
        this.conductorService = conductorService;
    }

    @PostMapping("/draft-agent")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftAgentResponse draftAgent(
            @PathVariable String tenantId, @Valid @RequestBody DraftAgentRequest request
    ) {
        return conductorService.draftAgent(tenantId, request);
    }
}
