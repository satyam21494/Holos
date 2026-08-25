package com.holos.provider.datasource;

public record ConnectDataSourceRequest(
        DataSourceProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain,
        String configurationJson,
        Boolean readOnly
) {
}
