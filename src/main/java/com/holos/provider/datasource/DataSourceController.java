package com.holos.provider.datasource;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
@RequestMapping("/api/v1/tenants/{tenantId}/data-sources")
public class DataSourceController {
    private final DataSourceConnectionService connections;
    private final DataSourceRouter router;
    public DataSourceController(DataSourceConnectionService connections, DataSourceRouter router) {
        this.connections = connections; this.router = router;
    }
    @PutMapping("/{name}/connection")
    public DataSourceConnectionResponse connect(@PathVariable String tenantId, @PathVariable String name,
                                                @RequestBody ConnectDataSourceRequest request,
                                                Authentication authentication) {
        return DataSourceConnectionResponse.from(connections.connect(tenantId, name, request, authentication));
    }
    @GetMapping
    public List<DataSourceConnectionResponse> list(@PathVariable String tenantId) {
        return connections.list(tenantId).stream().map(DataSourceConnectionResponse::from).toList();
    }
    @DeleteMapping("/{name}/connection")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable String tenantId, @PathVariable String name) {
        try { connections.disconnect(tenantId, name); }
        catch (EntityNotFoundException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage()); }
    }
    @PostMapping("/{name}/query")
    public DataSourceQueryResult query(@PathVariable String tenantId, @PathVariable String name,
                                       @RequestBody DataSourceQueryRequest request) {
        return router.query(tenantId, name, request);
    }
}
