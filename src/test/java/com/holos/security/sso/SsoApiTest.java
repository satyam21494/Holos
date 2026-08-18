package com.holos.security.sso;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SsoApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void connectingOidcReturnsAMaskedClientSecretNeverTheRealOne() throws Exception {
        String tenant = "sso-api-oidc-connect";
        ConnectSsoRequest request = new ConnectSsoRequest(
                SsoProtocol.OIDC, "https://idp.example.com", "client-abc", "supersecretvalue1234", null, null, null);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocol", is("OIDC")))
                .andExpect(jsonPath("$.oidcClientId", is("client-abc")))
                .andExpect(jsonPath("$.maskedOidcClientSecret", is("****************1234")))
                .andExpect(jsonPath("$.enabled", is(true)));
    }

    @Test
    void connectingOidcWithoutRequiredFieldsIs400() throws Exception {
        String tenant = "sso-api-oidc-missing-fields";
        ConnectSsoRequest request = new ConnectSsoRequest(SsoProtocol.OIDC, null, null, null, null, null, null);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void connectingSamlStoresTheCertificateUnmasked() throws Exception {
        String tenant = "sso-api-saml-connect";
        String certificate = "-----BEGIN CERTIFICATE-----\nMIIB...fake...\n-----END CERTIFICATE-----";
        ConnectSsoRequest request = new ConnectSsoRequest(
                SsoProtocol.SAML, null, null, null,
                "https://idp.example.com/metadata", "https://idp.example.com/sso", certificate);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocol", is("SAML")))
                .andExpect(jsonPath("$.samlAssertingPartyEntityId", is("https://idp.example.com/metadata")))
                .andExpect(jsonPath("$.samlAssertingPartyCertificate", is(certificate)));
    }

    @Test
    void reconnectingReplacesTheExistingConnectionRatherThanAddingASecondOne() throws Exception {
        String tenant = "sso-api-reconnect";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectSsoRequest(
                                SsoProtocol.OIDC, "https://idp-one.example.com", "client-1", "secret-1", null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectSsoRequest(
                                SsoProtocol.SAML, null, null, null,
                                "https://idp-two.example.com/metadata", "https://idp-two.example.com/sso", "cert-2"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/sso/connection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocol", is("SAML")))
                .andExpect(jsonPath("$.samlAssertingPartyEntityId", is("https://idp-two.example.com/metadata")));
    }

    @Test
    void gettingAnUnknownConnectionIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/sso-api-no-connection/sso/connection"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingAnUnknownConnectionIs404() throws Exception {
        mockMvc.perform(delete("/api/v1/tenants/sso-api-no-connection/sso/connection"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createThenGetThenDeleteRoundTrips() throws Exception {
        String tenant = "sso-api-roundtrip";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectSsoRequest(
                                SsoProtocol.OIDC, "https://idp.example.com", "client-x", "secret-x", null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/sso/connection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oidcClientId", is("client-x")));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/sso/connection"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/sso/connection"))
                .andExpect(status().isNotFound());
    }
}
