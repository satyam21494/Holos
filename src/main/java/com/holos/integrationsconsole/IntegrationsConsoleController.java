package com.holos.integrationsconsole;

import com.holos.provider.calendar.CalendarConnectionService;
import com.holos.provider.crm.CrmConnectionService;
import com.holos.provider.datasource.DataSourceConnectionService;
import com.holos.security.AuthenticatedActor;
import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import static com.holos.integrationsconsole.IntegrationDtos.*;
import com.holos.integrationsconsole.IntegrationDtos.Mapping;

@RestController
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
@RequestMapping("/api/v1/tenants/{tenantId}/integrations")
public class IntegrationsConsoleController {
    private final IntegrationCatalog catalog;
    private final IntegrationConnections connections;
    private final IntegrationDiagnostics diagnostics;
    private final IntegrationSafety safety;
    private final IntegrationSyncService sync;
    private final IntegrationOAuthService oauth;
    private final IntegrationStore store;
    private final CrmConnectionService crm;
    private final CalendarConnectionService calendar;
    private final DataSourceConnectionService data;

    public IntegrationsConsoleController(IntegrationCatalog catalog, IntegrationConnections connections,
                                         IntegrationDiagnostics diagnostics, IntegrationSafety safety, IntegrationSyncService sync,
                                         IntegrationOAuthService oauth, IntegrationStore store, CrmConnectionService crm,
                                         CalendarConnectionService calendar, DataSourceConnectionService data) {
        this.catalog = catalog; this.connections = connections; this.diagnostics = diagnostics; this.safety = safety;
        this.sync = sync; this.oauth = oauth; this.store = store; this.crm = crm; this.calendar = calendar; this.data = data;
    }

    @GetMapping("/catalog")
    public List<CatalogEntry> catalog(@PathVariable String tenantId, @RequestParam(required = false) String q,
                                      @RequestParam(required = false) String category) { return catalog.list(q, category); }
    @GetMapping("/connections")
    public List<Connection> connections(@PathVariable String tenantId) { return connections.list(tenantId); }
    @PostMapping("/connections/{key}/test")
    public Diagnostic test(@PathVariable String tenantId, @PathVariable String key, Authentication authentication) {
        return diagnostics.test(tenantId, key, actor(authentication));
    }
    @GetMapping("/connections/{key}/dependencies")
    public Dependencies dependencies(@PathVariable String tenantId, @PathVariable String key) {
        connections.require(tenantId, key);
        return safety.dependencies(tenantId, key);
    }
    @PostMapping("/connections/{key}/disconnect")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable String tenantId, @PathVariable String key, @RequestBody Confirmation request) {
        IntegrationSyncService.confirm(request.confirmed());
        var c = connections.require(tenantId, key);
        store.transactions.executeWithoutResult(tx -> {
            connections.lock(tenantId, c);
            safety.assertCanChange(tenantId, key);
            switch (c.category()) {
                case "CRM" -> crm.disconnect(tenantId);
                case "CALENDAR" -> calendar.disconnect(tenantId);
                default -> data.disconnect(tenantId, c.name());
            }
        });
    }
    @GetMapping("/connections/{key}/mapping")
    public Mapping mapping(@PathVariable String tenantId, @PathVariable String key) { return sync.mapping(tenantId, key); }
    @PutMapping("/connections/{key}/mapping")
    public Mapping mapping(@PathVariable String tenantId, @PathVariable String key, @RequestBody Mapping request, Authentication auth) {
        return sync.saveMapping(tenantId, key, request, actor(auth));
    }
    @PostMapping("/connections/{key}/sync-jobs")
    public Job sync(@PathVariable String tenantId, @PathVariable String key, @RequestBody SyncRequest request, Authentication auth) {
        return sync.submit(tenantId, key, request, actor(auth));
    }
    @GetMapping("/connections/{key}/sync-jobs")
    public List<Job> jobs(@PathVariable String tenantId, @PathVariable String key) { return sync.jobs(tenantId, key); }
    @PostMapping("/connections/{key}/sync-jobs/{id}/retry")
    public Job retry(@PathVariable String tenantId, @PathVariable String key, @PathVariable String id,
                     @RequestBody Confirmation request, Authentication auth) { return sync.retry(tenantId, key, id, request, actor(auth)); }
    @GetMapping("/activity")
    public List<Activity> activity(@PathVariable String tenantId, @RequestParam(required = false) String key,
                                  @RequestParam(defaultValue = "50") int limit) {
        if (limit < 1 || limit > 200) throw new IllegalArgumentException("limit must be between 1 and 200");
        return store.activity(tenantId, key, limit);
    }
    @PostMapping("/oauth/{provider}/start")
    public OAuthStart oauthStart(@PathVariable String tenantId, @PathVariable String provider,
                                @RequestBody OAuthStartRequest input, HttpServletRequest request, Authentication auth) {
        return oauth.start(tenantId, provider, input, request, auth);
    }
    @PostMapping("/oauth/{provider}/callback")
    public Connection oauthCallback(@PathVariable String tenantId, @PathVariable String provider,
                                    @RequestBody OAuthCallback input, HttpServletRequest request, Authentication auth) {
        return oauth.callback(tenantId, provider, input, request, auth);
    }
    private String actor(Authentication auth) { return AuthenticatedActor.resolve(auth, null); }
}
