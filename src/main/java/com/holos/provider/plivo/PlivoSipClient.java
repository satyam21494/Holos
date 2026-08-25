package com.holos.provider.plivo;

import com.fasterxml.jackson.databind.JsonNode;

public interface PlivoSipClient {
    JsonNode listTrunks(PlivoCredentials credentials);
    JsonNode createTrunk(PlivoCredentials credentials, CreatePlivoTrunkRequest request);
    JsonNode updateTrunk(PlivoCredentials credentials, String id, JsonNode request);
    void deleteTrunk(PlivoCredentials credentials, String id);
    JsonNode listIpAcls(PlivoCredentials credentials);
    JsonNode createIpAcl(PlivoCredentials credentials, CreatePlivoIpAclRequest request);
    JsonNode updateIpAcl(PlivoCredentials credentials, String id, JsonNode request);
    void deleteIpAcl(PlivoCredentials credentials, String id);
    JsonNode listCredentials(PlivoCredentials credentials);
    JsonNode createCredential(PlivoCredentials credentials, CreatePlivoSipCredentialRequest request);
    JsonNode updateCredential(PlivoCredentials credentials, String id, JsonNode request);
    void deleteCredential(PlivoCredentials credentials, String id);
    JsonNode listUris(PlivoCredentials credentials);
    JsonNode createUri(PlivoCredentials credentials, CreatePlivoUriRequest request);
    JsonNode updateUri(PlivoCredentials credentials, String id, JsonNode request);
    void deleteUri(PlivoCredentials credentials, String id);
}
