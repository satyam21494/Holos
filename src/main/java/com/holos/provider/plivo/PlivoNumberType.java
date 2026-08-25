package com.holos.provider.plivo;

public enum PlivoNumberType {
    LOCAL("local"),
    MOBILE("mobile"),
    TOLLFREE("tollfree"),
    NATIONAL("national"),
    FIXED("fixed");

    private final String apiValue;

    PlivoNumberType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
