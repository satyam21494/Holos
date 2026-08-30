package com.holos.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "management.server.port=0",
        "agent.security.enabled=true",
        "agent.razorpay-webhook.webhook-secret=deployment-test-secret",
        "management.tracing.enabled=false"
})
class DeploymentHttpSmokeTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void realServletErrorDispatchPreservesWebhookRejection() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var response = http.postForEntity("/webhooks/razorpay",
                new HttpEntity<>("{\"event\":\"ignored\"}", headers), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void missingPublicAssetIsNotConvertedIntoAuthenticationFailure() {
        var response = http.getForEntity("/assets/does-not-exist.css", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void protectedApiStillRequiresAuthentication() {
        var response = http.getForEntity("/api/v1/admin/dashboard", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
