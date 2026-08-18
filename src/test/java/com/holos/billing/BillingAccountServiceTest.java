package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class BillingAccountServiceTest {

    private final TenantBillingAccountRepository repository = mock(TenantBillingAccountRepository.class);
    private final RazorpayGatewayPort gateway = mock(RazorpayGatewayPort.class);
    private final BillingAccountService service = new BillingAccountService(repository, gateway);

    @Test
    void creatingANewAccountAsksTheGatewayForARealCustomer() {
        when(repository.findByTenantId("billing-acct-new")).thenReturn(Optional.empty());
        when(gateway.createCustomer("Acme Co", "owner@acme.example", null)).thenReturn(Optional.of("cust_1"));
        when(repository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        TenantBillingAccount account = service.ensureAccount("billing-acct-new", BillingPlan.STARTER, "Acme Co", "owner@acme.example");

        assertThat(account.getPlan()).isEqualTo(BillingPlan.STARTER);
        assertThat(account.getRazorpayCustomerId()).isEqualTo("cust_1");
        verify(gateway).createCustomer("Acme Co", "owner@acme.example", null);
    }

    @Test
    void reEnsuringAnExistingAccountChangesThePlanWithoutCreatingAnotherCustomer() {
        TenantBillingAccount existing = new TenantBillingAccount("billing-acct-existing", BillingPlan.FREE, "cust_existing");
        when(repository.findByTenantId("billing-acct-existing")).thenReturn(Optional.of(existing));

        TenantBillingAccount account = service.ensureAccount("billing-acct-existing", BillingPlan.GROWTH, "Acme Co", "owner@acme.example");

        assertThat(account.getPlan()).isEqualTo(BillingPlan.GROWTH);
        assertThat(account.getRazorpayCustomerId()).isEqualTo("cust_existing");
        verify(gateway, never()).createCustomer(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void underTheMockGatewayNoRealCustomerIdIsFabricated() {
        when(repository.findByTenantId("billing-acct-mock")).thenReturn(Optional.empty());
        when(gateway.createCustomer(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Optional.empty());
        when(repository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        TenantBillingAccount account = service.ensureAccount("billing-acct-mock", BillingPlan.FREE, "Acme Co", "owner@acme.example");

        assertThat(account.getRazorpayCustomerId()).isNull();
    }
}
