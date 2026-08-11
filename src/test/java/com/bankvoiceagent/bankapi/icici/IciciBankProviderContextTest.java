package com.bankvoiceagent.bankapi.icici;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.CustomerIdentityClient;
import com.bankvoiceagent.auth.MockCustomerIdentityClient;
import com.bankvoiceagent.balance.BankAccountClient;
import com.bankvoiceagent.balance.IciciBankAccountClient;
import com.bankvoiceagent.card.BankCardClient;
import com.bankvoiceagent.card.IciciBankCardClient;
import com.bankvoiceagent.loan.BankLoanClient;
import com.bankvoiceagent.loan.IciciBankLoanClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "agent.bank-api.provider=http",
        "agent.bank-api.vendor=icici",
        "agent.bank-api.base-url=https://localhost:1",
        "agent.bank-api.auth.type=none",
        "agent.bank-api.auth.api-key=test-only",
        "agent.bank-api.auth.api-key-header=apikey",
        "agent.bank-api.icici.crypto.enabled=false",
        "agent.bank-api.icici.crypto.allow-plaintext-response=true",
        "agent.customer-auth.provider=mock"
})
class IciciBankProviderContextTest {

    @Autowired
    private CustomerIdentityClient identityClient;

    @Autowired
    private BankAccountClient accountClient;

    @Autowired
    private BankCardClient cardClient;

    @Autowired
    private BankLoanClient loanClient;

    @Test
    void selectsIciciWorkflowAdaptersAndIndependentMockAuthentication() {
        assertThat(identityClient).isInstanceOf(MockCustomerIdentityClient.class);
        assertThat(accountClient).isInstanceOf(IciciBankAccountClient.class);
        assertThat(cardClient).isInstanceOf(IciciBankCardClient.class);
        assertThat(loanClient).isInstanceOf(IciciBankLoanClient.class);
    }
}
