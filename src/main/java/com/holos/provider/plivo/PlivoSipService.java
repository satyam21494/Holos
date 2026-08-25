package com.holos.provider.plivo;

import com.fasterxml.jackson.databind.JsonNode;
import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import org.springframework.stereotype.Service;

@Service
public class PlivoSipService {
    private final PlivoSipClient client;
    private final TenantTelephonyCredentialResolver resolver;
    public PlivoSipService(PlivoSipClient client, TenantTelephonyCredentialResolver resolver) { this.client = client; this.resolver = resolver; }
    public JsonNode listTrunks(String t) { return client.listTrunks(creds(t)); }
    public JsonNode createTrunk(String t, CreatePlivoTrunkRequest r) { return client.createTrunk(creds(t), r); }
    public JsonNode updateTrunk(String t, String id, JsonNode r) { return client.updateTrunk(creds(t), id, r); }
    public void deleteTrunk(String t, String id) { client.deleteTrunk(creds(t), id); }
    public JsonNode listAcls(String t) { return client.listIpAcls(creds(t)); }
    public JsonNode createAcl(String t, CreatePlivoIpAclRequest r) { return client.createIpAcl(creds(t), r); }
    public JsonNode updateAcl(String t, String id, JsonNode r) { return client.updateIpAcl(creds(t), id, r); }
    public void deleteAcl(String t, String id) { client.deleteIpAcl(creds(t), id); }
    public JsonNode listCredentials(String t) { return client.listCredentials(creds(t)); }
    public JsonNode createCredential(String t, CreatePlivoSipCredentialRequest r) { return client.createCredential(creds(t), r); }
    public JsonNode updateCredential(String t, String id, JsonNode r) { return client.updateCredential(creds(t), id, r); }
    public void deleteCredential(String t, String id) { client.deleteCredential(creds(t), id); }
    public JsonNode listUris(String t) { return client.listUris(creds(t)); }
    public JsonNode createUri(String t, CreatePlivoUriRequest r) { return client.createUri(creds(t), r); }
    public JsonNode updateUri(String t, String id, JsonNode r) { return client.updateUri(creds(t), id, r); }
    public void deleteUri(String t, String id) { client.deleteUri(creds(t), id); }
    private PlivoCredentials creds(String tenantId) { return PlivoCredentials.from(resolver.plivoFor(tenantId)); }
}
