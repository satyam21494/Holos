package com.bankvoiceagent.auth;

public interface CustomerIdentityClient {

    CustomerIdentity lookupByCaller(String callerPhoneNumber);
}
