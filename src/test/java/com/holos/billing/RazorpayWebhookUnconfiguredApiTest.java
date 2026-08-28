package com.holos.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Separate context (no {@code agent.razorpay-webhook.webhook-secret} override) from
 * {@link RazorpayWebhookApiTest} -- proves the "fail closed when unconfigured" behavior
 * {@link RazorpayWebhookProperties}'s own javadoc promises: unlike every other webhook secret in
 * this codebase, there is no way to leave this one blank and still accept requests. */
@SpringBootTest
@AutoConfigureMockMvc
class RazorpayWebhookUnconfiguredApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void everyRequestIsRejectedWhenNoWebhookSecretIsConfigured() throws Exception {
        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_1"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "anything-at-all")
                        .content(body))
                .andExpect(status().isForbidden());
    }
}
