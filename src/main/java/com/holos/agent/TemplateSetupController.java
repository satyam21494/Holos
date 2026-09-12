package com.holos.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/template-setups")
@PreAuthorize("@securityGate.disabled() or hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','ADMIN','OPERATOR','SERVICE','INTEGRATION_SERVICE','AGENT_DESIGNER')")
public class TemplateSetupController {
    private static final Set<String> TEMPLATES = Set.of("banking", "insurance", "healthcare", "dental", "ecommerce", "travel", "real-estate", "education", "logistics", "utilities");
    private final TemplateSetupRepository repository;
    private final AgentVersionService agents;
    private final ObjectMapper mapper;
    public TemplateSetupController(TemplateSetupRepository repository, AgentVersionService agents, ObjectMapper mapper) {
        this.repository = repository; this.agents = agents; this.mapper = mapper;
    }
    // Only explicit authoring fields are accepted. Credentials belong in the existing vault API.
    public record Config(@NotBlank @Size(max=200) String name, @NotBlank @Size(max=4000) String goal,
                         @Size(max=8000) String instructions, @Size(max=1000) String welcome,
                         @Size(max=120) String voiceId, @Size(max=20) String language,
                         @Size(max=80) String model, @Min(0) @Max(3) int step,
                         @Size(max=50) List<@NotBlank @Size(max=120) String> tools,
                         @Size(max=100) String generationId) {
        public Config {
            instructions = instructions == null ? "" : instructions;
            welcome = welcome == null ? "" : welcome;
            voiceId = voiceId == null ? "" : voiceId;
            language = language == null ? "en-IN" : language;
            model = model == null ? "" : model;
            tools = tools == null ? List.of() : List.copyOf(tools);
        }
    }
    public record Create(@NotBlank @Pattern(regexp="[a-fA-F0-9-]{36}") String id,
                         @NotBlank String templateId, @NotNull @Valid Config config) {}
    public record Update(@NotNull Long revision, @NotNull @Valid Config config) {}
    public record Result(String id, String agentId, String templateId, String industry, Long revision, Config config) {}
    private static String industry(String templateId) {
        return switch (templateId) {
            case "banking" -> "financial-services";
            case "dental" -> "healthcare";
            case "ecommerce" -> "retail";
            case "travel", "real-estate", "education", "logistics" -> "consumer-services";
            default -> templateId;
        };
    }

    @GetMapping
    public List<Result> list(@PathVariable String tenantId) {
        return repository.findByTenantId(tenantId).stream().map(this::result).toList();
    }
    @PostMapping
    @Transactional
    public Result create(@PathVariable String tenantId, @Valid @RequestBody Create request) {
        if (!TEMPLATES.contains(request.templateId())) throw new IllegalArgumentException("Unknown template.");
        var existing = repository.findByIdAndTenantId(request.id(), tenantId);
        if (existing.isPresent()) {
            if (!existing.get().templateId.equals(request.templateId())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Setup id already used.");
            return result(existing.get());
        }
        if (repository.existsById(request.id())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Setup id unavailable.");
        var agent = agents.createAgent(tenantId, request.config().name(), industry(request.templateId()));
        var setup = new TemplateSetup(request.id(), tenantId, agent.getAgentId(), request.templateId(), json(request.config()));
        return result(repository.saveAndFlush(setup));
    }
    @PutMapping("/{id}")
    @Transactional
    public Result update(@PathVariable String tenantId, @PathVariable String id, @Valid @RequestBody Update request) {
        var setup = repository.findByIdAndTenantId(id, tenantId).orElseThrow(() -> new EntityNotFoundException("Unknown setup."));
        if (!setup.revision.equals(request.revision())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Setup changed in another window. Reopen it before saving.");
        setup.configJson = json(request.config());
        return result(repository.saveAndFlush(setup));
    }
    private String json(Config config) {
        try { return mapper.writeValueAsString(config); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException("Invalid setup configuration.", e); }
    }
    private Result result(TemplateSetup setup) {
        try { return new Result(setup.id, setup.agentId, setup.templateId, industry(setup.templateId), setup.revision, mapper.readValue(setup.configJson, Config.class)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Cannot read saved setup.", e); }
    }
}
