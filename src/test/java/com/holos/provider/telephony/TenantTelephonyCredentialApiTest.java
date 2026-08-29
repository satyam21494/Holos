package com.holos.provider.telephony;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TenantTelephonyCredentialApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** The real {@link HttpTwilioSubaccountClient} would otherwise attempt a genuine call to
     * Twilio's API using whatever platform-level credentials this test environment happens to
     * have -- mocked the same way {@code NumberProvisioningApiTest} mocks its own vendor client
     * boundary, real persistence/HTTP-layer everything else. */
    @MockBean
    private TwilioSubaccountClient twilioSubaccountClient;

    /** Same reasoning as {@link #twilioSubaccountClient} -- mocks the real
     * {@link HttpPlivoSubaccountClient}'s vendor boundary so this test never attempts a genuine
     * call to Plivo's API. */
    @MockBean
    private PlivoSubaccountClient plivoSubaccountClient;

    @BeforeAll
    static void encryptionKey() {
        // EncryptedCredentialConverter fails closed without this -- a real test key, not the same
        // value production would ever use.
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Test
    void connectingReturnsAMaskedAuthTokenAndApiKeyNeverTheRealOnes() throws Exception {
        String tenant = "telephony-creds-connect";
        ConnectTelephonyCredentialRequest request = new ConnectTelephonyCredentialRequest(
                "AC1234567890", "authtoken1234", null, "+15550001111", null, null, null, null, null);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("TWILIO")))
                .andExpect(jsonPath("$.credentialSource", is("TENANT_PROVIDED")))
                .andExpect(jsonPath("$.accountSid", is("AC1234567890")))
                .andExpect(jsonPath("$.maskedAuthToken", is("*********1234")))
                .andExpect(jsonPath("$.enabled", is(true)));
    }

    @Test
    void provisioningATwilioSubaccountConnectsItAsPlatformManaged() throws Exception {
        String tenant = "telephony-creds-subaccount";
        when(twilioSubaccountClient.createSubaccount(tenant))
                .thenReturn(new TwilioSubaccount("ACprovisioned", "provisioned-secret", tenant));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO/subaccount")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("TWILIO")))
                .andExpect(jsonPath("$.credentialSource", is("PLATFORM_MANAGED_SUBACCOUNT")))
                .andExpect(jsonPath("$.accountSid", is("ACprovisioned")))
                .andExpect(jsonPath("$.maskedAuthToken", is("**************cret")));
    }

    @Test
    void provisioningATwilioSubaccountWithAnExplicitFriendlyNameUsesIt() throws Exception {
        String tenant = "telephony-creds-subaccount-named";
        when(twilioSubaccountClient.createSubaccount("Acme Utilities"))
                .thenReturn(new TwilioSubaccount("ACnamed", "named-secret", "Acme Utilities"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO/subaccount")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProvisionTwilioSubaccountRequest("Acme Utilities"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountSid", is("ACnamed")));
    }

    @Test
    void reprovisioningASubaccountReplacesAnyExistingTwilioCredentialForThatTenant() throws Exception {
        String tenant = "telephony-creds-subaccount-replace";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-manual", "manual-token", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk());
        when(twilioSubaccountClient.createSubaccount(any()))
                .thenReturn(new TwilioSubaccount("ACreplacement", "replacement-secret", tenant));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO/subaccount")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].accountSid", is("ACreplacement")))
                .andExpect(jsonPath("$[0].credentialSource", is("PLATFORM_MANAGED_SUBACCOUNT")));
    }

    @Test
    void provisioningAPlivoSubaccountConnectsItAsPlatformManaged() throws Exception {
        String tenant = "telephony-creds-plivo-subaccount";
        when(plivoSubaccountClient.createSubaccount(tenant))
                .thenReturn(new PlivoSubaccount("SAprovisioned", "provisioned-secret", tenant));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/telephony-credentials/PLIVO/subaccount")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("PLIVO")))
                .andExpect(jsonPath("$.credentialSource", is("PLATFORM_MANAGED_SUBACCOUNT")))
                .andExpect(jsonPath("$.accountSid", is("SAprovisioned")));
    }

    @Test
    void aTenantCanBringTheirOwnKaleyraAccount() throws Exception {
        String tenant = "telephony-creds-kaleyra-byoc";

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/KALEYRA")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "KL1234567890", "kaleyraapikey1234", null, null, "api.in.kaleyra.io", "TENANT1", null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("KALEYRA")))
                .andExpect(jsonPath("$.credentialSource", is("TENANT_PROVIDED")))
                .andExpect(jsonPath("$.accountSid", is("KL1234567890")));
    }

    @Test
    void aTenantCanHoldBothTwilioAndExotelCredentialsAtOnce() throws Exception {
        String tenant = "telephony-creds-both-providers";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC1234567890", "authtoken1234", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/EXOTEL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "EX9876543210", "apitoken5678", "apikey5678", null, "api.exotel.com", "TENANT1", null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(2)));
    }

    @Test
    void reconnectingTheSameProviderReplacesRatherThanAddingASecondRow() throws Exception {
        String tenant = "telephony-creds-reconnect";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-first", "authtoken-first", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-second", "authtoken-second", null, "+15550002222", null, null, null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].accountSid", is("AC-second")));
    }

    // C4 (docs/production-launch-roadmap.md): a real rotation audit trail -- the replace pattern
    // above made every reconnect look identical to a first connect before this, with createdAt
    // itself resetting and nothing recording who rotated a live secret or when.

    @Test
    void aFirstConnectRecordsNoRotationSinceNothingWasRotatedYet() throws Exception {
        String tenant = "telephony-creds-first-connect";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-only", "authtoken-only", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rotatedAt").doesNotExist())
                .andExpect(jsonPath("$.rotatedBy").doesNotExist())
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void reconnectingStampsWhoAndWhenAndPreservesWhenFirstConnected() throws Exception {
        String tenant = "telephony-creds-rotation-audit";
        String firstResponse = mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-original", "authtoken-original", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String originalCreatedAt = objectMapper.readTree(firstResponse).path("createdAt").asText();

        // No real Authentication in this test context (agent.security.enabled=false) --
        // AuthenticatedActor.resolve falls through to this request-supplied fallback, the same
        // client-side actor this endpoint's own request record exists for.
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC-rotated", "authtoken-rotated", null, "+15550002222", null, null, null, null,
                                "ops-priya"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rotatedAt").exists())
                .andExpect(jsonPath("$.rotatedBy", is("ops-priya")))
                // The real point: "first connected" survives the rotation instead of resetting to
                // whatever moment the replacement row happened to be inserted.
                .andExpect(jsonPath("$.createdAt", is(originalCreatedAt)));
    }

    @Test
    void exotelWithNoSubdomainSuppliedDefaultsToTheStandardOne() throws Exception {
        String tenant = "telephony-creds-exotel-default-subdomain";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/EXOTEL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "EX1234567890", "apitoken1234", "apikey1234", null, null, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subdomain", is("api.in.exotel.com")));
    }

    @Test
    void gettingAnUnknownCredentialIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/telephony-creds-none/telephony-credentials/TWILIO"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createThenGetThenDeleteRoundTrips() throws Exception {
        String tenant = "telephony-creds-roundtrip";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectTelephonyCredentialRequest(
                                "AC1234567890", "authtoken1234", null, "+15550001111", null, null, null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountSid", is("AC1234567890")));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials/TWILIO"))
                .andExpect(status().isNotFound());
    }
}
