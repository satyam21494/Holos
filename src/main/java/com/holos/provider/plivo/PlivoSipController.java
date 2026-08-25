package com.holos.provider.plivo;

import com.fasterxml.jackson.databind.JsonNode;
import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/plivo/sip")
@ConditionalOnProperty(name = "agent.voice.plivo.sip-management-enabled", havingValue = "true")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class PlivoSipController {
    private final PlivoSipService service;
    public PlivoSipController(PlivoSipService service) { this.service = service; }
    @GetMapping("/trunks") public JsonNode trunks(@PathVariable String tenantId) { return service.listTrunks(tenantId); }
    @PostMapping("/trunks") @ResponseStatus(HttpStatus.CREATED) public JsonNode createTrunk(@PathVariable String tenantId, @Valid @RequestBody CreatePlivoTrunkRequest r) { return service.createTrunk(tenantId, r); }
    @PutMapping("/trunks/{id}") public JsonNode updateTrunk(@PathVariable String tenantId, @PathVariable String id, @RequestBody JsonNode r) { return service.updateTrunk(tenantId, id, r); }
    @DeleteMapping("/trunks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTrunk(@PathVariable String tenantId, @PathVariable String id) { service.deleteTrunk(tenantId, id); }
    @GetMapping("/ip-acls") public JsonNode acls(@PathVariable String tenantId) { return service.listAcls(tenantId); }
    @PostMapping("/ip-acls") @ResponseStatus(HttpStatus.CREATED) public JsonNode createAcl(@PathVariable String tenantId, @Valid @RequestBody CreatePlivoIpAclRequest r) { return service.createAcl(tenantId, r); }
    @PutMapping("/ip-acls/{id}") public JsonNode updateAcl(@PathVariable String tenantId, @PathVariable String id, @RequestBody JsonNode r) { return service.updateAcl(tenantId, id, r); }
    @DeleteMapping("/ip-acls/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteAcl(@PathVariable String tenantId, @PathVariable String id) { service.deleteAcl(tenantId, id); }
    @GetMapping("/credentials") public JsonNode credentials(@PathVariable String tenantId) { return service.listCredentials(tenantId); }
    @PostMapping("/credentials") @ResponseStatus(HttpStatus.CREATED) public JsonNode createCredential(@PathVariable String tenantId, @Valid @RequestBody CreatePlivoSipCredentialRequest r) { return service.createCredential(tenantId, r); }
    @PutMapping("/credentials/{id}") public JsonNode updateCredential(@PathVariable String tenantId, @PathVariable String id, @RequestBody JsonNode r) { return service.updateCredential(tenantId, id, r); }
    @DeleteMapping("/credentials/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteCredential(@PathVariable String tenantId, @PathVariable String id) { service.deleteCredential(tenantId, id); }
    @GetMapping("/uris") public JsonNode uris(@PathVariable String tenantId) { return service.listUris(tenantId); }
    @PostMapping("/uris") @ResponseStatus(HttpStatus.CREATED) public JsonNode createUri(@PathVariable String tenantId, @Valid @RequestBody CreatePlivoUriRequest r) { return service.createUri(tenantId, r); }
    @PutMapping("/uris/{id}") public JsonNode updateUri(@PathVariable String tenantId, @PathVariable String id, @RequestBody JsonNode r) { return service.updateUri(tenantId, id, r); }
    @DeleteMapping("/uris/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteUri(@PathVariable String tenantId, @PathVariable String id) { service.deleteUri(tenantId, id); }
}
