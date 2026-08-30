package com.holos.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** {@code agent.provider.billing} defaults to {@code mock} (not overridden here) -- this class
 * covers everything that behavior implies plus every path that doesn't need a real Razorpay call:
 * amount validation, missing-field validation, and signature verification (a pure HMAC check
 * against locally-known {@code key-id}/{@code key-secret}, no outbound call either way). The
 * real-provider create-order happy path (and Razorpay error -> 401/500 mapping) is covered
 * separately in {@link CheckoutOrderCreationApiTest} against a real local {@code HttpServer}. */
@SpringBootTest(properties = {
        "agent.razorpay.key-id=rzp_test_checkout_key",
        "agent.razorpay.key-secret=rzp_test_checkout_secret"
})
@AutoConfigureMockMvc
class CheckoutControllerApiTest {

    private static final String KEY_SECRET = "rzp_test_checkout_secret";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createOrderUnderTheDefaultMockProviderReturns503NotABrokenOrder() throws Exception {
        String body = """
                {"amountPaise":50000,"currency":"INR"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void createOrderBelowTheMinimumAmountIsRejected() throws Exception {
        String body = """
                {"amountPaise":50,"currency":"INR"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrderWithNoAmountIsRejected() throws Exception {
        String body = """
                {"currency":"INR"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyWithAValidSignatureSucceeds() throws Exception {
        String orderId = "order_test_1";
        String paymentId = "pay_test_1";
        String signature = sign(orderId + "|" + paymentId);
        String body = """
                {"razorpayOrderId":"%s","razorpayPaymentId":"%s","razorpaySignature":"%s"}
                """.formatted(orderId, paymentId, signature);

        mockMvc.perform(post("/api/v1/checkout/orders/verify").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));
    }

    @Test
    void verifyWithATamperedSignatureFailsAndReturns400() throws Exception {
        String orderId = "order_test_2";
        String paymentId = "pay_test_2";
        String signature = sign(orderId + "|" + "pay_a_different_payment");
        String body = """
                {"razorpayOrderId":"%s","razorpayPaymentId":"%s","razorpaySignature":"%s"}
                """.formatted(orderId, paymentId, signature);

        mockMvc.perform(post("/api/v1/checkout/orders/verify").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.verified").value(false));
    }

    @Test
    void verifyWithAMissingFieldIsRejectedBeforeAnyHmacCheck() throws Exception {
        String body = """
                {"razorpayOrderId":"order_test_3","razorpayPaymentId":"pay_test_3"}""";

        mockMvc.perform(post("/api/v1/checkout/orders/verify").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    private String sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }
}
