package com.holos.provider.telephony;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Full round trip through every real step of the wizard, ending in a genuine
 * {@link TenantTelephonyCredential} row -- proves the whole guided flow actually wires into the
 * same connection mechanism {@code TenantTelephonyCredentialController} exposes directly, not a
 * separate, parallel path. */
@SpringBootTest
@AutoConfigureMockMvc
class TenantDltRegistrationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeAll
    static void encryptionKey() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Test
    void theFullWizardEndsWithAPlatformManagedHolosGatewayCredentialCarryingTheTenantsOwnSenderId() throws Exception {
        // No provider named in the /activate call -- defaults to HOLOS_GATEWAY, the default India
        // SMS vendor since the decision to move off Exotel (see MarketRoutedSmsProviderPort).
        String tenant = "dlt-wizard-full-flow";

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartDltRegistrationRequest(
                                DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("ENTITY_SUBMITTED")))
                .andExpect(jsonPath("$.nextStepGuidance", notNullValue()));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/entity/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmEntityApprovedRequest("PE12345"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ENTITY_APPROVED")))
                .andExpect(jsonPath("$.principalEntityId", is("PE12345")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/sender-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitSenderIdRequest("ACMEUT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SENDER_ID_SUBMITTED")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/sender-id/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmSenderIdApprovedRequest("ACMEUT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SENDER_ID_APPROVED")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitTemplateRequest("Your OTP is {#var#}"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("TEMPLATE_SUBMITTED")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/template/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmTemplateApprovedRequest("TPL98765"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("TEMPLATE_APPROVED")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/activate")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials/HOLOS_GATEWAY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credentialSource", is("PLATFORM_MANAGED_SUBACCOUNT")))
                .andExpect(jsonPath("$.smsSenderId", is("ACMEUT")));
    }

    @Test
    void theWizardCanActivateAgainstKaleyraInsteadOfExotel() throws Exception {
        String tenant = "dlt-wizard-kaleyra-flow";

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartDltRegistrationRequest(
                                DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/entity/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmEntityApprovedRequest("PE12345"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/sender-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitSenderIdRequest("ACMEUT"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/sender-id/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmSenderIdApprovedRequest("ACMEUT"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitTemplateRequest("Your OTP is {#var#}"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/template/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmTemplateApprovedRequest("TPL98765"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ActivateDltRegistrationRequest(TelephonyCredentialProvider.KALEYRA, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials/KALEYRA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credentialSource", is("PLATFORM_MANAGED_SUBACCOUNT")))
                .andExpect(jsonPath("$.smsSenderId", is("ACMEUT")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/telephony-credentials/EXOTEL"))
                .andExpect(status().isNotFound());
    }

    @Test
    void submittingASenderIdBeforeTheEntityIsApprovedIsRejected() throws Exception {
        String tenant = "dlt-wizard-out-of-order";
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartDltRegistrationRequest(
                                DltPlatform.AIRTEL_SMARTPING, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration/sender-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitSenderIdRequest("ACMEUT"))))
                .andExpect(status().isConflict());
    }

    @Test
    void startingTwiceIsRejected() throws Exception {
        String tenant = "dlt-wizard-double-start";
        StartDltRegistrationRequest request = new StartDltRegistrationRequest(
                DltPlatform.VODAFONE_IDEA_DLT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void gettingARegistrationForATenantThatNeverStartedOneIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/dlt-wizard-never-started/dlt-registration"))
                .andExpect(status().isNotFound());
    }
}
