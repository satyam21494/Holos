package com.holos.provider.plivo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class HttpPlivoSipClient implements PlivoSipClient {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpPlivoSipClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties.getVoice().getPlivo().getBaseUrl());
    }

    HttpPlivoSipClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override public JsonNode listTrunks(PlivoCredentials c) { return get(c, "/Trunk/"); }
    @Override public JsonNode createTrunk(PlivoCredentials c, CreatePlivoTrunkRequest r) {
        var body = objectMapper.createObjectNode().put("name", r.name()).put("trunk_direction", r.direction().name().toLowerCase())
                .put("trunk_status", r.status() == null || r.status().isBlank() ? "active" : r.status())
                .put("secure", r.secure());
        optional(body, "ipacl_uuid", r.ipAclUuid()); optional(body, "credential_uuid", r.credentialUuid());
        optional(body, "primary_uri_uuid", r.primaryUriUuid()); optional(body, "fallback_uri_uuid", r.fallbackUriUuid());
        if (r.direction() == PlivoTrunkDirection.INBOUND && (r.primaryUriUuid() == null || r.primaryUriUuid().isBlank()))
            throw new IllegalArgumentException("Inbound Plivo trunks require a primary origination URI.");
        return post(c, "/Trunk/", body);
    }
    @Override public JsonNode updateTrunk(PlivoCredentials c, String id, JsonNode r) { return post(c, "/Trunk/" + path(id) + "/", r); }
    @Override public void deleteTrunk(PlivoCredentials c, String id) { delete(c, "/Trunk/" + path(id) + "/"); }
    @Override public JsonNode listIpAcls(PlivoCredentials c) { return get(c, "/IPAccessControlList/"); }
    @Override public JsonNode createIpAcl(PlivoCredentials c, CreatePlivoIpAclRequest r) {
        var body = objectMapper.createObjectNode().put("name", r.name()); body.set("ip_addresses", objectMapper.valueToTree(r.ipAddresses())); return post(c, "/IPAccessControlList/", body);
    }
    @Override public JsonNode updateIpAcl(PlivoCredentials c, String id, JsonNode r) { return post(c, "/IPAccessControlList/" + path(id) + "/", r); }
    @Override public void deleteIpAcl(PlivoCredentials c, String id) { delete(c, "/IPAccessControlList/" + path(id) + "/"); }
    @Override public JsonNode listCredentials(PlivoCredentials c) { return get(c, "/Credential/"); }
    @Override public JsonNode createCredential(PlivoCredentials c, CreatePlivoSipCredentialRequest r) {
        return post(c, "/Credential/", objectMapper.valueToTree(r));
    }
    @Override public JsonNode updateCredential(PlivoCredentials c, String id, JsonNode r) { return post(c, "/Credential/" + path(id) + "/", r); }
    @Override public void deleteCredential(PlivoCredentials c, String id) { delete(c, "/Credential/" + path(id) + "/"); }
    @Override public JsonNode listUris(PlivoCredentials c) { return get(c, "/URI/"); }
    @Override public JsonNode createUri(PlivoCredentials c, CreatePlivoUriRequest r) {
        var body = objectMapper.createObjectNode().put("name", r.name()).put("uri", r.uri()).put("authentication_needed", r.authenticationNeeded());
        optional(body, "username", r.username()); optional(body, "password", r.password()); return post(c, "/URI/", body);
    }
    @Override public JsonNode updateUri(PlivoCredentials c, String id, JsonNode r) { return post(c, "/URI/" + path(id) + "/", r); }
    @Override public void deleteUri(PlivoCredentials c, String id) { delete(c, "/URI/" + path(id) + "/"); }

    private JsonNode get(PlivoCredentials c, String resource) { return send(c, "GET", resource, null); }
    private JsonNode post(PlivoCredentials c, String resource, JsonNode body) { return send(c, "POST", resource, body); }
    private void delete(PlivoCredentials c, String resource) { send(c, "DELETE", resource, null); }

    private JsonNode send(PlivoCredentials credentials, String method, String resource, JsonNode body) {
        credentials.requireConfigured();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/Account/" + path(credentials.authId()) + "/Zentrunk" + resource))
                .timeout(Duration.ofSeconds(20)).header("Authorization", "Basic " + basicAuth(credentials)).header("Accept", "application/json");
        if (body != null) builder.header("Content-Type", "application/json");
        HttpRequest request = switch (method) {
            case "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body.toString())).build();
            case "DELETE" -> builder.DELETE().build();
            default -> builder.GET().build();
        };
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
                throw new PlivoApiException(response.statusCode(), "Plivo SIP " + method + " failed with HTTP " + response.statusCode());
            return response.body().isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(response.body());
        } catch (IOException e) { throw new PlivoApiException("Unable to call Plivo SIP API.", e); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new PlivoApiException("Plivo SIP API call interrupted.", e); }
    }

    private String basicAuth(PlivoCredentials c) { return Base64.getEncoder().encodeToString((c.authId() + ":" + c.authToken()).getBytes(StandardCharsets.UTF_8)); }
    private String path(String value) { return java.net.URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8).replace("+", "%20"); }
    private void optional(com.fasterxml.jackson.databind.node.ObjectNode body, String key, String value) { if (value != null && !value.isBlank()) body.put(key, value); }
}
