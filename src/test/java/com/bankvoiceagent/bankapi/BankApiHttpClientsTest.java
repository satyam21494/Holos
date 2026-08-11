package com.bankvoiceagent.bankapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.bankvoiceagent.auth.CustomerIdentity;
import com.bankvoiceagent.auth.HttpCustomerIdentityClient;
import com.bankvoiceagent.auth.HttpDeviceRiskClient;
import com.bankvoiceagent.auth.HttpOtpServiceClient;
import com.bankvoiceagent.auth.HttpVoiceBiometricClient;
import com.bankvoiceagent.auth.KycStatus;
import com.bankvoiceagent.auth.OtpChallenge;
import com.bankvoiceagent.auth.RiskAssessment;
import com.bankvoiceagent.auth.RiskLevel;
import com.bankvoiceagent.auth.VoiceBiometricResult;
import com.bankvoiceagent.balance.AccountBalance;
import com.bankvoiceagent.balance.HttpBankAccountClient;
import com.bankvoiceagent.card.HttpBankCardClient;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.loan.HttpBankLoanClient;
import com.bankvoiceagent.loan.LoanEmiSnapshot;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BankApiHttpClientsTest {

    private BankApiProperties properties;
    private MockRestServiceServer server;
    private HttpBankAccountClient accountClient;
    private HttpBankCardClient cardClient;
    private HttpBankLoanClient loanClient;
    private HttpCustomerIdentityClient identityClient;
    private HttpOtpServiceClient otpClient;
    private HttpDeviceRiskClient riskClient;
    private HttpVoiceBiometricClient biometricClient;

    @BeforeEach
    void setUp() {
        properties = new BankApiProperties();
        properties.setProvider("http");
        properties.setBaseUrl("https://sandbox.bank.example");
        properties.getAuth().setApiKey("sandbox-key");
        properties.getHttp().setMaxAttempts(1);
        properties.getHttp().setRetryBackoff(Duration.ZERO);

        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.baseUrl(properties.getBaseUrl()).build();
        BankApiAuthenticator authenticator = new BankApiAuthenticator(
                properties,
                new NoOpTokenProvider()
        );
        CoreBankingHttpGateway gateway = new CoreBankingHttpGateway(
                restClient,
                authenticator,
                properties,
                new SimpleMeterRegistry()
        );
        accountClient = new HttpBankAccountClient(gateway, properties);
        cardClient = new HttpBankCardClient(gateway, properties);
        loanClient = new HttpBankLoanClient(gateway, properties);
        identityClient = new HttpCustomerIdentityClient(gateway, properties);
        otpClient = new HttpOtpServiceClient(gateway, properties);
        riskClient = new HttpDeviceRiskClient(gateway, properties);
        biometricClient = new HttpVoiceBiometricClient(gateway, properties);
    }

    @Test
    void looksUpCustomerIdentityAndKycThroughBankProvider() {
        server.expect(once(), requestTo(org.hamcrest.Matchers.startsWith(
                        "https://sandbox.bank.example/customers/lookup"
                )))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("caller", "+919876543210"))
                .andRespond(withSuccess("""
                        {
                          "customerId": "cust_1001",
                          "kycStatus": "VERIFIED",
                          "maskedOtpDestination": "******3210",
                          "active": true
                        }
                        """, MediaType.APPLICATION_JSON));

        CustomerIdentity identity = identityClient.lookupByCaller("+919876543210");

        assertThat(identity.customerId()).isEqualTo("cust_1001");
        assertThat(identity.kycStatus()).isEqualTo(KycStatus.VERIFIED);
        assertThat(identity.maskedOtpDestination()).isEqualTo("******3210");
        assertThat(identity.active()).isTrue();
        server.verify();
    }

    @Test
    void createsAndVerifiesOtpChallengeThroughBankProvider() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/otp/challenges"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "purpose": "BALANCE_INQUIRY",
                          "channel": "AI_VOICE"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "challengeId": "otp_1001",
                          "maskedDestination": "******3210",
                          "expiresAt": "2026-08-01T10:00:00Z"
                        }
                        """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/otp/challenges/otp_1001/verify"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "otpCode": "654321",
                          "channel": "AI_VOICE"
                        }
                        """))
                .andRespond(withSuccess("""
                        {"verified": true}
                        """, MediaType.APPLICATION_JSON));

        OtpChallenge challenge = otpClient.sendOtp("cust_1001", "BALANCE_INQUIRY");

        assertThat(challenge.challengeId()).isEqualTo("otp_1001");
        assertThat(otpClient.verifyOtp(challenge.challengeId(), "654321")).isTrue();
        server.verify();
    }

    @Test
    void obtainsDeviceRiskAndVoiceBiometricDecisionThroughBankProvider() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/risk-assessments"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "callSessionId": "call_1001",
                          "deviceId": "device_1001",
                          "channel": "VOICE"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "riskLevel": "MEDIUM",
                          "reasonCode": "NEW_DEVICE"
                        }
                        """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/voice-biometric/verifications"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "callSessionId": "call_1001",
                          "assertionToken": "signed-voice-assertion",
                          "channel": "AI_VOICE"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "matched": true,
                          "resultCode": "MATCH"
                        }
                        """, MediaType.APPLICATION_JSON));

        RiskAssessment risk = riskClient.assess(
                "cust_1001",
                "call_1001",
                "device_1001",
                "VOICE"
        );
        VoiceBiometricResult biometric = biometricClient.verify(
                "cust_1001",
                "call_1001",
                "signed-voice-assertion"
        );

        assertThat(risk.level()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(risk.reasonCode()).isEqualTo("NEW_DEVICE");
        assertThat(biometric.matched()).isTrue();
        assertThat(biometric.resultCode()).isEqualTo("MATCH");
        server.verify();
    }

    @Test
    void mapsAndMasksBalanceResponse() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/accounts/balance?accountType=SAVINGS"
                ))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-API-Key", "sandbox-key"))
                .andExpect(header("X-Channel", "AI_VOICE"))
                .andRespond(withSuccess("""
                        {
                          "maskedAccountNumber": "123456789",
                          "availableBalance": 128450.75,
                          "ledgerBalance": "130000.00",
                          "currency": "INR"
                        }
                        """, MediaType.APPLICATION_JSON));

        AccountBalance balance = accountClient.getBalance("cust_1001", "SAVINGS");

        assertThat(balance.maskedAccountNumber()).isEqualTo("****6789");
        assertThat(balance.availableBalance()).isEqualByComparingTo(new BigDecimal("128450.75"));
        assertThat(balance.ledgerBalance()).isEqualByComparingTo(new BigDecimal("130000.00"));
        assertThat(balance.currency()).isEqualTo("INR");
        server.verify();
    }

    @Test
    void supportsNestedProviderResponseMappings() {
        properties.getResponseMapping().getBalance().setMaskedAccountNumber("/data/account/maskedNumber");
        properties.getResponseMapping().getBalance().setAvailableBalance("/data/balances/available");
        properties.getResponseMapping().getBalance().setLedgerBalance("/data/balances/ledger");
        properties.getResponseMapping().getBalance().setCurrency("/data/currency");
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/accounts/balance?accountType=SAVINGS"
                ))
                .andRespond(withSuccess("""
                        {
                          "data": {
                            "account": {"maskedNumber": "****6789"},
                            "balances": {"available": 250.00, "ledger": 275.00},
                            "currency": "INR"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        AccountBalance balance = accountClient.getBalance("cust_1001", "SAVINGS");

        assertThat(balance.availableBalance()).isEqualByComparingTo("250.00");
        assertThat(balance.ledgerBalance()).isEqualByComparingTo("275.00");
        server.verify();
    }

    @Test
    void sendsIdempotentCardBlockRequest() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/cards/primary/block"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> assertThat(request.getHeaders().getFirst("Idempotency-Key")).isNotBlank())
                .andExpect(content().json("""
                        {
                          "reason": "Customer reported a stolen card",
                          "channel": "AI_VOICE"
                        }
                        """, false))
                .andRespond(withSuccess("""
                        {"maskedCardReference": "**** **** **** 4242"}
                        """, MediaType.APPLICATION_JSON));

        String reference = cardClient.blockPrimaryCard(
                "cust_1001",
                "Customer reported a stolen card"
        );

        assertThat(reference).isEqualTo("**** **** **** 4242");
        server.verify();
    }

    @Test
    void mapsLoanEmiResponse() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/loans/emi?loanType=HOME_LOAN"
                ))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "maskedLoanAccountNumber": "HL00002222",
                          "productName": "Home Loan",
                          "outstandingPrincipal": 2450000.00,
                          "nextEmiAmount": 42150.00,
                          "nextDueDate": "2026-08-05",
                          "currency": "INR"
                        }
                        """, MediaType.APPLICATION_JSON));

        LoanEmiSnapshot snapshot = loanClient.getEmiSnapshot("cust_1001", "HOME_LOAN");

        assertThat(snapshot.maskedLoanAccountNumber()).isEqualTo("****2222");
        assertThat(snapshot.productName()).isEqualTo("Home Loan");
        assertThat(snapshot.outstandingPrincipal()).isEqualByComparingTo("2450000.00");
        assertThat(snapshot.nextEmiAmount()).isEqualByComparingTo("42150.00");
        assertThat(snapshot.nextDueDate()).isEqualTo(LocalDate.of(2026, 8, 5));
        assertThat(snapshot.currency()).isEqualTo("INR");
        server.verify();
    }

    @Test
    void retriesTransientBankFailure() {
        properties.getHttp().setMaxAttempts(2);
        String url = "https://sandbox.bank.example/customers/cust_1001/accounts/balance?accountType=SAVINGS";
        server.expect(once(), requestTo(url))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(once(), requestTo(url))
                .andRespond(withSuccess("""
                        {
                          "maskedAccountNumber": "****6789",
                          "availableBalance": 100.00,
                          "ledgerBalance": 100.00,
                          "currency": "INR"
                        }
                        """, MediaType.APPLICATION_JSON));

        AccountBalance balance = accountClient.getBalance("cust_1001", "SAVINGS");

        assertThat(balance.availableBalance()).isEqualByComparingTo("100.00");
        server.verify();
    }

    @Test
    void rejectsIncompleteProviderResponse() {
        server.expect(once(), requestTo(
                        "https://sandbox.bank.example/customers/cust_1001/accounts/balance?accountType=SAVINGS"
                ))
                .andRespond(withSuccess("""
                        {"currency": "INR"}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> accountClient.getBalance("cust_1001", "SAVINGS"))
                .isInstanceOfSatisfying(BankApiException.class, exception -> {
                    assertThat(exception.getFailure()).isEqualTo(BankApiFailure.INVALID_RESPONSE);
                    assertThat(exception.getOperation()).isEqualTo("balance_inquiry");
                });
        server.verify();
    }

    @Test
    void obtainsAndCachesOAuthClientCredentialsToken() {
        properties.getAuth().setType("oauth2");
        properties.getAuth().getOauth2().setTokenUrl("https://identity.bank.example/oauth/token");
        properties.getAuth().getOauth2().setClientId("client-id");
        properties.getAuth().getOauth2().setClientSecret("client-secret");
        properties.getAuth().getOauth2().setScope("accounts cards loans");

        RestClient.Builder tokenBuilder = RestClient.builder();
        MockRestServiceServer tokenServer = MockRestServiceServer.bindTo(tokenBuilder).build();
        String basic = Base64.getEncoder().encodeToString(
                "client-id:client-secret".getBytes(StandardCharsets.UTF_8)
        );
        tokenServer.expect(once(), requestTo("https://identity.bank.example/oauth/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic " + basic))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "grant_type=client_credentials"
                )))
                .andRespond(withSuccess("""
                        {
                          "access_token": "sandbox-access-token",
                          "token_type": "Bearer",
                          "expires_in": 300
                        }
                        """, MediaType.APPLICATION_JSON));

        OAuth2ClientCredentialsTokenProvider provider = new OAuth2ClientCredentialsTokenProvider(
                tokenBuilder.build(),
                properties
        );

        assertThat(provider.getAccessToken()).isEqualTo("sandbox-access-token");
        assertThat(provider.getAccessToken()).isEqualTo("sandbox-access-token");
        tokenServer.verify();
    }

    private static class NoOpTokenProvider implements BankApiAccessTokenProvider {
        @Override
        public String getAccessToken() {
            return "";
        }

        @Override
        public void invalidate() {
        }
    }
}
