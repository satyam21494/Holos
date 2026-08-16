package com.holos.bankapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.auth.CustomerIdentityClient;
import com.holos.auth.DeviceRiskClient;
import com.holos.auth.HttpCustomerIdentityClient;
import com.holos.auth.HttpDeviceRiskClient;
import com.holos.auth.HttpOtpServiceClient;
import com.holos.auth.HttpVoiceBiometricClient;
import com.holos.auth.OtpServiceClient;
import com.holos.auth.VoiceBiometricClient;
import com.holos.balance.BankAccountClient;
import com.holos.balance.HttpBankAccountClient;
import com.holos.card.BankCardClient;
import com.holos.card.HttpBankCardClient;
import com.holos.config.BankApiProperties;
import com.holos.loan.BankLoanClient;
import com.holos.loan.HttpBankLoanClient;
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
