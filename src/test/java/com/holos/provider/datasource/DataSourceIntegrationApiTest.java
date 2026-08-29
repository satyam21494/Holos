package com.holos.provider.datasource;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DataSourceIntegrationApiTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper mapper;

    @Test
    void namedConnectionsCanBeListedAndQueriedWithoutCallingAProviderInMockMode() throws Exception {
        String tenant = "datasource-api";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/data-sources/support/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ConnectDataSourceRequest(
                                DataSourceProvider.NOTION, "notion-secret-1234", null, null, null, true, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("support")))
                .andExpect(jsonPath("$.maskedAccessToken", is("**************1234")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/data-sources"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].provider", is("NOTION")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/data-sources/support/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new DataSourceQueryRequest("database-id", null, Map.of(), 10))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows", is(java.util.List.of())))
                .andExpect(jsonPath("$.message", is("Data-source routing is in mock mode; enable agent.provider.datasource=tenant-routed for live reads.")));
    }

    @Test
    void sqlQueriesRejectWritesAndMultipleStatements() {
        DataSourceConnection connection = new DataSourceConnection("tenant", "warehouse", DataSourceProvider.POSTGRESQL,
                "password", "user", "jdbc:postgresql://localhost/db", null, true);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> DataSourceQueryPolicy.validate(connection, new DataSourceQueryRequest("public", "UPDATE users SET x=1", Map.of(), 10)));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> DataSourceQueryPolicy.validate(connection, new DataSourceQueryRequest("public", "SELECT 1; DROP TABLE users", Map.of(), 10)));
    }
}
