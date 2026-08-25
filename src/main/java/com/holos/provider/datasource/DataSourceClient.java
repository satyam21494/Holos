package com.holos.provider.datasource;

public interface DataSourceClient {
    DataSourceProvider provider();
    DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request);
}
