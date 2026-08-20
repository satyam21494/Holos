package com.holos.conductor;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.knowledgebase.SafeUrlFetcher;
import com.holos.tenant.TenantRepository;
import org.jsoup.Jsoup;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * "Provide your website and we'll generate a ready-to-deploy voice agent" — the Tier 0 gap named
 * last in docs/retell-teardown-and-holos-flow.md, and deliberately built last: it accelerates a
 * path (draft → test → deploy) that had to exist first, which PR #58's in-editor test call and this
 * PR's onboarding checklist now provide.
 *
 * <p>Produces a {@code SINGLE_PROMPT} agent, not a {@code CONVERSATION_FLOW} one. Two reasons, both
 * structural rather than a shortcut: a {@code CONVERSATION_FLOW} node can only reference a
 * workflowKey already registered in {@code LifecycleWorkflowRegistry} — a fixed catalogue of
 * hand-coded Java workflows — so there is no way to generate a *novel* flow from an arbitrary
 * website's content the way Retell's Conductor generates arbitrary node graphs; and
 * {@code resolveSystemInstructions} in {@code BankingVoiceAgentService} already runs a tenant's own
 * {@code SINGLE_PROMPT} {@code PRODUCTION} version on a real call today, so what this generates is
 * immediately deployable, not additional unexecuted scaffolding.
 *
 * <p>Fetches through {@link SafeUrlFetcher} — the same SSRF-guarded single-page fetch
 * {@code KnowledgeBaseIngestService.ingestUrl} already uses for the identical "fetch a tenant-
 * supplied URL" shape — rather than a second implementation of the same safety gate.
 */
@Service
@EnableConfigurationProperties(ConductorProperties.class)
public class ConductorService {

    private final SafeUrlFetcher urlFetcher;
    private final AgentDraftPort agentDraftPort;
    private final ConductorProperties properties;
    private final TenantRepository tenantRepository;
    private final AgentVersionService agentVersionService;

    public ConductorService(
            SafeUrlFetcher urlFetcher,
            AgentDraftPort agentDraftPort,
            ConductorProperties properties,
            TenantRepository tenantRepository,
            AgentVersionService agentVersionService
    ) {
        this.urlFetcher = urlFetcher;
        this.agentDraftPort = agentDraftPort;
        this.properties = properties;
        this.tenantRepository = tenantRepository;
        this.agentVersionService = agentVersionService;
    }

    public DraftAgentResponse draftAgent(String tenantId, DraftAgentRequest request) {
        // Fetch failures (malformed URL, SSRF-blocked, upstream unreachable) propagate as
        // UrlFetchException, already mapped to 400 by ApiExceptionHandler — the same failure a
        // knowledge-base URL ingest reports, told the same way.
        String html = urlFetcher.fetch(request.websiteUrl());
        String websiteText = Jsoup.parse(html, request.websiteUrl()).text();
        String truncated = truncate(websiteText, properties.getMaxWebsiteCharacters());

        AgentDraft draft = agentDraftPort.draft(new AgentDraftRequest(truncated, request.businessDescription()))
                .orElseThrow(() -> new AgentDraftUnavailableException(
                        "Agent drafting is not available right now. Set agent.conductor.draft.provider=openai "
                                + "with an API key, or build the agent by hand in the agent builder."));

        String industry = tenantRepository.findByTenantId(tenantId)
                .map(tenant -> tenant.getIndustry().slug())
                .orElse("other");

        AgentDefinition agent = agentVersionService.createAgent(tenantId, draft.name(), industry);
        AgentVersion version = agentVersionService.createSinglePromptVersion(agent, draft.promptText());

        return new DraftAgentResponse(agent.getAgentId(), draft.name(), version.getVersionId(), draft.promptText());
    }

    private String truncate(String text, int maxCharacters) {
        if (text == null) {
            return "";
        }
        String normalized = text.strip();
        return normalized.length() <= maxCharacters ? normalized : normalized.substring(0, maxCharacters);
    }
}
