package com.bankvoiceagent.bankapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.CustomerIdentityClient;
import com.bankvoiceagent.auth.DeviceRiskClient;
import com.bankvoiceagent.auth.HttpCustomerIdentityClient;
import com.bankvoiceagent.auth.HttpDeviceRiskClient;
import com.bankvoiceagent.auth.HttpOtpServiceClient;
import com.bankvoiceagent.auth.HttpVoiceBiometricClient;
import com.bankvoiceagent.auth.OtpServiceClient;
import com.bankvoiceagent.auth.VoiceBiometricClient;
import com.bankvoiceagent.balance.BankAccountClient;
import com.bankvoiceagent.balance.HttpBankAccountClient;
import com.bankvoiceagent.card.BankCardClient;
import com.bankvoiceagent.card.HttpBankCardClient;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.loan.BankLoanClient;
import com.bankvoiceagent.loan.HttpBankLoanClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "agent.bank-api.provider=http",
        "agent.customer-auth.provider=http",
        "agent.bank-api.base-url=http://localhost:1",
        "agent.bank-api.auth.type=none"
})
class HttpBankProviderContextTest {

    @Autowired
    private BankApiProperties properties;

    @Autowired
    private CustomerIdentityClient identityClient;

    @Autowired
    private OtpServiceClient otpServiceClient;

    @Autowired
    private DeviceRiskClient deviceRiskClient;

    @Autowired
    private VoiceBiometricClient voiceBiometricClient;

    @Autowired
    private BankAccountClient accountClient;

    @Autowired
    private BankCardClient cardClient;

    @Autowired
    private BankLoanClient loanClient;

    @Test
    void selectsAllHttpBankAdapters() {
        assertThat(identityClient).isInstanceOf(HttpCustomerIdentityClient.class);
        assertThat(otpServiceClient).isInstanceOf(HttpOtpServiceClient.class);
        assertThat(deviceRiskClient).isInstanceOf(HttpDeviceRiskClient.class);
        assertThat(voiceBiometricClient).isInstanceOf(HttpVoiceBiometricClient.class);
        assertThat(accountClient).isInstanceOf(HttpBankAccountClient.class);
        assertThat(cardClient).isInstanceOf(HttpBankCardClient.class);
        assertThat(loanClient).isInstanceOf(HttpBankLoanClient.class);
        assertThat(properties.getEndpoints().getCustomerLookupPath())
                .isEqualTo("/customers/lookup");
        assertThat(properties.getEndpoints().getOtpChallengePath())
                .isEqualTo("/customers/{customerId}/otp/challenges");
        assertThat(properties.getEndpoints().getBalancePath())
                .isEqualTo("/customers/{customerId}/accounts/balance");
    }
}
