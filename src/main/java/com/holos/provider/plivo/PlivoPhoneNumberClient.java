package com.holos.provider.plivo;

import java.util.List;

public interface PlivoPhoneNumberClient {

    List<PlivoAvailableNumber> search(PlivoCredentials credentials, PlivoNumberSearchRequest request);

    PlivoPurchasedNumber purchase(PlivoCredentials credentials, String number, String alias, String appId);

    void release(PlivoCredentials credentials, String number);
}
