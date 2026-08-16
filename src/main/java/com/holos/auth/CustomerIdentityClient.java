package com.holos.auth;

public interface CustomerIdentityClient {

    CustomerIdentity lookupByCaller(String callerPhoneNumber);
}
