package com.holos.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Confirms the real {@code /voice/twilio/status} webhook — the same endpoint every inbound and
 * demo call already reports through — resolves a {@link CampaignTarget} by {@code CallSid} when
 * one exists, closing the loop {@link CampaignDispatcher} opens when it dials out. */
@SpringBootTest
@AutoConfigureMockMvc
class CampaignConversionWebhookApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private CampaignTargetRepository targetRepository;

    @Test
    void aCompletedStatusAboveTheMinimumDurationResolvesTheMatchingTarget() throws Exception {
        Campaign campaign = campaignService.create(
                "campaign-webhook-tenant", "spring-promo", java.util.List.of("+15550000001"), 3);
        CampaignTarget target = campaignService.targetsFor(campaign.getId()).get(0);
        target.markCalling("CA-webhook-1");
        targetRepository.save(target);

        mockMvc.perform(post("/voice/twilio/status")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "CA-webhook-1")
                        .param("CallStatus", "completed")
                        .param("CallDuration", "60"))
                .andExpect(status().isOk());

        CampaignTarget resolved = targetRepository.findByCallSid("CA-webhook-1").orElseThrow();
        assertThat(resolved.getStatus()).isEqualTo(CampaignTargetStatus.COMPLETED);
        assertThat(resolved.getOutcome()).isEqualTo(CampaignTargetOutcome.ANSWERED_CONVERTED);
    }

    @Test
    void aCallSidNotBelongingToAnyCampaignStillReturnsOkay() throws Exception {
        mockMvc.perform(post("/voice/twilio/status")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "CA-not-a-campaign-call")
                        .param("CallStatus", "completed")
                        .param("CallDuration", "60"))
                .andExpect(status().isOk());
    }
}
