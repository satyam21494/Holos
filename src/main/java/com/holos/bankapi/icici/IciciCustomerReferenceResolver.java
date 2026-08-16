package com.holos.bankapi.icici;

public interface IciciCustomerReferenceResolver {

    IciciCustomerReference resolve(String customerId, String operation);
}
