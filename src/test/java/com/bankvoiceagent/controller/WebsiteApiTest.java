package com.bankvoiceagent.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class WebsiteApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesHolosVoiceAgentHomepageAndAssets() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        String page = mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents")
                .contains("Every customer heard.")
                .contains("Financial services")
                .contains("Conversation operations")
                .contains("/assets/motion-system.css")
                .contains("/assets/home-motion.js")
                .contains("data-conversation-stage")
                .contains("/voice/demo")
                .contains("/admin/dashboard");

        mockMvc.perform(get("/assets/foundation.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/motion-system.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/home.js"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/home-motion.js"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedFinancialServicesExperience() throws Exception {
        mockMvc.perform(get("/industries/financial-services"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/financial-services.html"));

        String page = mockMvc.perform(get("/financial-services.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for financial services")
                .contains("Block card")
                .contains("Balance inquiry")
                .contains("Loan / EMI inquiry")
                .contains("/assets/finance-vault.js");

        mockMvc.perform(get("/assets/financial-services.css"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedConsumerServicesExperience() throws Exception {
        mockMvc.perform(get("/industries/consumer-services"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/consumer-services.html"));

        String page = mockMvc.perform(get("/consumer-services.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for consumer services")
                .contains("Appointments")
                .contains("Field dispatch")
                .contains("Payment support")
                .contains("/assets/consumer-services-scene.js");

        mockMvc.perform(get("/assets/consumer-services-page.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/consumer-services-hero.png"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedHealthcareExperience() throws Exception {
        mockMvc.perform(get("/industries/healthcare"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/healthcare.html"));

        String page = mockMvc.perform(get("/healthcare.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for healthcare")
                .contains("appointment_book")
                .contains("care_navigation")
                .contains("human_handoff")
                .contains("/assets/healthcare-helix.js");

        mockMvc.perform(get("/assets/healthcare.css"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedInsuranceExperience() throws Exception {
        mockMvc.perform(get("/industries/insurance"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/insurance.html"));

        String page = mockMvc.perform(get("/insurance.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for insurance")
                .contains("First notice of loss")
                .contains("Policy support")
                .contains("Adjuster handoff")
                .contains("/assets/insurance-scene.js");

        mockMvc.perform(get("/assets/insurance.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/insurance-claims-hero.jpg"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedRetailExperience() throws Exception {
        mockMvc.perform(get("/industries/retail"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/retail.html"));

        String page = mockMvc.perform(get("/retail.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for retail")
                .contains("Order status")
                .contains("Returns")
                .contains("Product support")
                .contains("/assets/retail-scene.js");

        mockMvc.perform(get("/assets/retail.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/retail-operations-hero.jpg"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedUtilitiesExperience() throws Exception {
        mockMvc.perform(get("/industries/utilities"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/utilities.html"));

        String page = mockMvc.perform(get("/utilities.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for utilities")
                .contains("Outage updates")
                .contains("Move service")
                .contains("Billing support")
                .contains("/assets/utilities-scene.js");

        mockMvc.perform(get("/assets/utilities.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/utilities-service-hero.jpg"))
                .andExpect(status().isOk());
    }

    @Test
    void servesDedicatedRestaurantGroupExperience() throws Exception {
        mockMvc.perform(get("/industries/restaurants"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/restaurants.html"));

        String page = mockMvc.perform(get("/restaurants.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("AI voice agents for every restaurant location")
                .contains("menu_faq")
                .contains("reservation_book")
                .contains("order_status")
                .contains("delivery_issue")
                .contains("human_handoff")
                .contains("/assets/restaurants-motion.js");

        mockMvc.perform(get("/assets/restaurants.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/restaurant-service-line.jpg"))
                .andExpect(status().isOk());
    }
}
