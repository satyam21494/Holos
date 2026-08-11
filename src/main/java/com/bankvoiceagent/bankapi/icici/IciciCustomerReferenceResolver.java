package com.bankvoiceagent.bankapi.icici;

public interface IciciCustomerReferenceResolver {

    IciciCustomerReference resolve(String customerId, String operation);
}
