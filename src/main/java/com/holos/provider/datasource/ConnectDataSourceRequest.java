package com.holos.provider.datasource;

public record ConnectDataSourceRequest(
        DataSourceProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain,
        String configurationJson,
        Boolean readOnly,
        // C4: only used as the rotation-audit actor when no real authenticated principal is
        // present. Optional; a real deployment never needs to set this.
        String rotatedBy
) {
}
