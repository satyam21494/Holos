package com.holos.provider.datasource;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DataSourceRouter {
    private final DataSourceConnectionRepository repository;
    private final NotionDataSourceClient notion;
    private final AirtableDataSourceClient airtable;
    private final GoogleSheetsDataSourceClient sheets;
    private final PostgresDataSourceClient postgres;
    private final BigQueryDataSourceClient bigQuery;
    private final MongoDataSourceClient mongo;
    private final EventPublisher events;
    private final String mode;

    public DataSourceRouter(DataSourceConnectionRepository repository, NotionDataSourceClient notion,
                            AirtableDataSourceClient airtable, GoogleSheetsDataSourceClient sheets,
                            PostgresDataSourceClient postgres, BigQueryDataSourceClient bigQuery,
                            MongoDataSourceClient mongo, EventPublisher events,
                            @Value("${agent.provider.datasource:mock}") String mode) {
        this.repository = repository; this.notion = notion; this.airtable = airtable; this.sheets = sheets;
        this.postgres = postgres; this.bigQuery = bigQuery; this.mongo = mongo; this.events = events; this.mode = mode;
    }

    public DataSourceQueryResult query(String tenantId, String name, DataSourceQueryRequest request) {
        DataSourceConnection connection = repository.findByTenantIdAndName(tenantId, name)
                .filter(DataSourceConnection::isEnabled)
                .orElseThrow(() -> new IllegalArgumentException("No enabled data source named " + name + " for tenant: " + tenantId));
        DataSourceQueryPolicy.validate(connection, request);
        DataSourceQueryResult result = "tenant-routed".equalsIgnoreCase(mode)
                ? client(connection).query(connection, request) : DataSourceQueryResult.mock(connection);
        events.publish(DomainEvent.forTenant("datasource.query.executed", name, tenantId,
                Map.of("provider", connection.getProvider().name(), "rows", Integer.toString(result.rows().size()))));
        return result;
    }

    private DataSourceClient client(DataSourceConnection connection) {
        return switch (connection.getProvider()) {
            case NOTION -> notion;
            case AIRTABLE -> airtable;
            case GOOGLE_SHEETS -> sheets;
            case POSTGRESQL -> postgres;
            case BIGQUERY -> bigQuery;
            case MONGODB -> mongo;
        };
    }
}
