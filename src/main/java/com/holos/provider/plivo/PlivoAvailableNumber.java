package com.holos.provider.plivo;

import java.util.List;

public record PlivoAvailableNumber(
        String number,
        PlivoNumberType type,
        String countryIso,
        String city,
        String region,
        List<String> services
) {
}
