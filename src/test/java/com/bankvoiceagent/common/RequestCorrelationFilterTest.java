package com.bankvoiceagent.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class RequestCorrelationFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void echoesProvidedCorrelationId() throws Exception {
        MvcResult result = mockMvc.perform(get("/health")
                        .header(RequestCorrelationFilter.CORRELATION_ID_HEADER, "test-correlation-id"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER))
                .isEqualTo("test-correlation-id");
    }

    @Test
    void generatesCorrelationIdWhenMissing() throws Exception {
        MvcResult result = mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER))
                .isNotBlank();
    }
}
