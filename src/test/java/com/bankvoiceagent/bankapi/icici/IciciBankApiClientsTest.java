package com.bankvoiceagent.bankapi.icici;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.bankvoiceagent.balance.AccountBalance;
import com.bankvoiceagent.balance.IciciBankAccountClient;
import com.bankvoiceagent.bankapi.BankApiAccessTokenProvider;
import com.bankvoiceagent.bankapi.BankApiAuthenticator;
import com.bankvoiceagent.bankapi.BankApiException;
import com.bankvoiceagent.bankapi.BankApiFailure;
import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.card.IciciBankCardClient;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.config.IciciBankApiProperties;
import com.bankvoiceagent.loan.IciciBankLoanClient;
import com.bankvoiceagent.loan.LoanEmiSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class IciciBankApiClientsTest {

    private static final String CUSTOMER_ID = "cust-sandbox";

    private MockRestServiceServer server;
    private IciciBankAccountClient accountClient;
    private IciciBankCardClient cardClient;
    private IciciBankLoanClient loanClient;

    @BeforeEach
    void setUp() {
        BankApiProperties bankProperties = new BankApiProperties();
        bankProperties.setProvider("http");
        bankProperties.setVendor("icici");
        bankProperties.setBaseUrl("https://icici-uat.example");
        bankProperties.getAuth().setApiKey("sanitized-api-key");
        bankProperties.getAuth().setApiKeyHeader("apikey");
        bankProperties.getHttp().setMaxAttempts(1);
        bankProperties.getHttp().setRetryBackoff(Duration.ZERO);
        bankProperties.getEndpoints().setBalancePath("/api/v0/checkbalance");
        bankProperties.getEndpoints().setCardBlockPath("/api/v0/blockcard");
        bankProperties.getEndpoints().setLoanEmiPath("/api/v0/getLoanAccountDetails");

        IciciBankApiProperties iciciProperties = new IciciBankApiProperties();
        iciciProperties.getCrypto().setEnabled(false);
        iciciProperties.getCrypto().setAllowPlaintextResponse(true);
        IciciBankApiProperties.SandboxCustomer customer = iciciProperties.getSandboxCustomer();
        customer.setCustomerId(CUSTOMER_ID);
        customer.setMobileNumber("9999990001");
        customer.setAccountNumber("000000001234");
        customer.setCardNumber("4000000000009876");
        customer.setCardType("DB");
        customer.setLoanType("HOME_LOAN");
        customer.setLoanFsid(22);
        customer.setLoanNumber("TESTLOAN0004321");

        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.baseUrl(bankProperties.getBaseUrl()).build();
        CoreBankingHttpGateway coreGateway = new CoreBankingHttpGateway(
                restClient,
                new BankApiAuthenticator(bankProperties, new NoOpTokenProvider()),
                bankProperties,
                new SimpleMeterRegistry()
        );
        IciciHybridPayloadCodec codec = IciciHybridPayloadCodec.forTesting(
                new ObjectMapper(),
                iciciProperties,
                null,
                null,
                new SecureRandom()
        );
        IciciApiGateway iciciGateway = new IciciApiGateway(coreGateway, codec);
        IciciCustomerReferenceResolver resolver = new ConfiguredIciciCustomerReferenceResolver(
                iciciProperties
        );
        accountClient = new IciciBankAccountClient(
                iciciGateway,
                bankProperties,
                iciciProperties,
                resolver
        );
        cardClient = new IciciBankCardClient(
                iciciGateway,
                bankProperties,
                iciciProperties,
                resolver
        );
        loanClient = new IciciBankLoanClient(
                iciciGateway,
                bankProperties,
                iciciProperties,
                resolver
        );
    }

    @Test
    void sendsIciciCheckBalanceContractAndNormalizesResponse() {
        server.expect(once(), requestTo("https://icici-uat.example/api/v0/checkbalance"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", "sanitized-api-key"))
                .andExpect(header("X-Channel", "AI_VOICE"))
                .andExpect(content().json("""
                        {
                          "Type": "DC",
                          "MobileNumber": "9999990001",
                          "AccountNumber": "000000001234"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "AccountNumber": ["000000001234"],
                          "Balance": "8125.50"
                        }
                        """, MediaType.APPLICATION_JSON));

        AccountBalance balance = accountClient.getBalance(CUSTOMER_ID, "SAVINGS");

        assertThat(balance.maskedAccountNumber()).isEqualTo("****1234");
        assertThat(balance.availableBalance()).isEqualByComparingTo("8125.50");
        assertThat(balance.ledgerBalance()).isEqualByComparingTo("8125.50");
        assertThat(balance.currency()).isEqualTo("INR");
        server.verify();
    }

    @Test
    void sendsIciciBlockCardContractAndReturnsMaskedReference() {
        server.expect(once(), requestTo("https://icici-uat.example/api/v0/blockcard"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", "sanitized-api-key"))
                .andExpect(request -> assertThat(
                        request.getHeaders().getFirst("Idempotency-Key")
                ).isNotBlank())
                .andExpect(content().json("""
                        {
                          "cardNumber": "4000000000009876",
                          "MobileNumber": "9999990001",
                          "block": "Permanent",
                          "type": "DB"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "Success": "true",
                          "Code": 200,
                          "Message": "Card blocked"
                        }
                        """, MediaType.APPLICATION_JSON));

        String maskedCard = cardClient.blockPrimaryCard(
                CUSTOMER_ID,
                "Customer reported a stolen card"
        );

        assertThat(maskedCard).isEqualTo("****9876");
        server.verify();
    }

    @Test
    void mapsIciciLoanDetailsToLoanEmiSnapshot() {
        server.expect(once(), requestTo("https://icici-uat.example/api/v0/getLoanAccountDetails"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "FSID": 22,
                          "LoanNumber": "TESTLOAN0004321"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "AsOnDate": "20260726",
                          "LoanDetails": [
                            {
                              "ProductName": "Home Loan",
                              "OutstandingPrincipal": 2450000.00,
                              "NextEmiAmount": 42150.00,
                              "NextDueDate": "20260805"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        LoanEmiSnapshot snapshot = loanClient.getEmiSnapshot(CUSTOMER_ID, "HOME_LOAN");

        assertThat(snapshot.maskedLoanAccountNumber()).isEqualTo("****4321");
        assertThat(snapshot.productName()).isEqualTo("Home Loan");
        assertThat(snapshot.outstandingPrincipal()).isEqualByComparingTo("2450000.00");
        assertThat(snapshot.nextEmiAmount()).isEqualByComparingTo("42150.00");
        assertThat(snapshot.nextDueDate()).isEqualTo(LocalDate.of(2026, 8, 5));
        assertThat(snapshot.currency()).isEqualTo("INR");
        server.verify();
    }

    @Test
    void rejectsFailedIciciCardBlockResponse() {
        server.expect(once(), requestTo("https://icici-uat.example/api/v0/blockcard"))
                .andRespond(withSuccess("""
                        {
                          "Success": false,
                          "Code": 8004,
                          "Message": "Missing required field"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> cardClient.blockPrimaryCard(CUSTOMER_ID, "Lost card"))
                .isInstanceOfSatisfying(BankApiException.class, exception -> {
                    assertThat(exception.getFailure()).isEqualTo(BankApiFailure.REJECTED);
                    assertThat(exception.getProviderStatus()).isEqualTo(8004);
                });
        server.verify();
    }

    private static final class NoOpTokenProvider implements BankApiAccessTokenProvider {
        @Override
        public String getAccessToken() {
            return "";
        }

        @Override
        public void invalidate() {
        }
    }
}
