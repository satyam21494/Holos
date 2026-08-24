package com.holos.agent;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolRegistry;
import com.holos.tools.custom.CustomToolDefinitionService;
import java.util.Comparator;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lists the tools an agent can bind, already filtered by tenant, custom-tool enablement, and industry. */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/agents/{agentId}/tools")
public class AgentToolController {

    private final AgentVersionService agentVersionService;
    private final ToolRegistry toolRegistry;
    private final CustomToolDefinitionService customToolDefinitionService;

    public AgentToolController(
            AgentVersionService agentVersionService,
            ToolRegistry toolRegistry,
            CustomToolDefinitionService customToolDefinitionService
    ) {
        this.agentVersionService = agentVersionService;
        this.toolRegistry = toolRegistry;
        this.customToolDefinitionService = customToolDefinitionService;
    }

    @GetMapping
    public List<AgentToolResponse> list(@PathVariable String tenantId, @PathVariable String agentId) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        IndustryType industry = IndustryType.from(agent.getIndustry());

        List<AgentToolResponse> builtIns = toolRegistry.forIndustry(industry).stream()
                .map(AgentToolResponse::builtIn)
                .toList();
        List<AgentToolResponse> custom = customToolDefinitionService.listForTenant(tenantId).stream()
                .filter(definition -> definition.isEnabled())
                .map(definition -> definition.toRegisteredTool())
                .filter(tool -> tool.availableTo(industry))
                .map(AgentToolResponse::custom)
                .toList();
        return java.util.stream.Stream.concat(builtIns.stream(), custom.stream())
                .sorted(Comparator.comparing(AgentToolResponse::name))
                .toList();
    }
}
