package com.holos.provider.calendar;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CalendarIntegrationApiTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper mapper;

    @Test
    void connectionIsMaskedAndMockAvailabilityRemainsSafeByDefault() throws Exception {
        String tenant = "calendar-api";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/calendar/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ConnectCalendarRequest(
                                CalendarProvider.GOOGLE_CALENDAR, "google-secret-1234", "primary", null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("GOOGLE_CALENDAR")))
                .andExpect(jsonPath("$.maskedAccessToken", is("**************1234")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/calendar/availability")
                        .param("serviceType", "room booking")
                        .param("from", "2026-08-25T09:00:00Z")
                        .param("to", "2026-08-25T13:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slotId", is("mock_calendar-api_1787648400")));
    }
}
