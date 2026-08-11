package com.bankvoiceagent.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.service.CustomerAuthService;
import com.bankvoiceagent.service.WorkflowToolRouter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class OpenAiRealtimeSessionClientTest {

    @Test
    void cardBlockToolContainsOnlyBusinessArguments() throws Exception {
        OpenAiRealtimeSessionClient client = newClient();

        JsonNode update = sessionUpdate(client);

        JsonNode cardTool = findTool(update, "block_card");
        assertThat(cardTool.path("parameters").path("required"))
                .extracting(JsonNode::asText)
                .containsExactly("reason");
        assertThat(cardTool.path("parameters").path("properties").has("last_four_digits")).isFalse();
        assertThat(cardTool.path("parameters").path("properties").has("otp_code")).isFalse();
        assertThat(cardTool.path("parameters").path("properties").has("reason")).isTrue();
    }

    @Test
    void balanceToolContainsOnlyBusinessArguments() throws Exception {
        OpenAiRealtimeSessionClient client = newClient();

        JsonNode update = sessionUpdate(client);

        JsonNode balanceTool = findTool(update, "get_balance");
        assertThat(balanceTool.path("parameters").path("required"))
                .extracting(JsonNode::asText)
                .containsExactly("account_type");
        assertThat(balanceTool.path("parameters").path("properties").has("last_four_digits")).isFalse();
        assertThat(balanceTool.path("parameters").path("properties").has("otp_code")).isFalse();
        assertThat(balanceTool.path("parameters").path("properties").has("account_type")).isTrue();
    }

    @Test
    void loanToolContainsOnlyBusinessArguments() throws Exception {
        OpenAiRealtimeSessionClient client = newClient();

        JsonNode update = sessionUpdate(client);

        JsonNode loanTool = findTool(update, "get_loan_details");
        assertThat(loanTool.path("parameters").path("required"))
                .extracting(JsonNode::asText)
                .containsExactly("loan_type");
        assertThat(loanTool.path("parameters").path("properties").has("last_four_digits")).isFalse();
        assertThat(loanTool.path("parameters").path("properties").has("otp_code")).isFalse();
        assertThat(loanTool.path("parameters").path("properties").has("loan_type")).isTrue();
    }

    private OpenAiRealtimeSessionClient newClient() {
        return new OpenAiRealtimeSessionClient(
                new AgentProperties(),
                new ObjectMapper(),
                mock(WorkflowToolRouter.class),
                mock(CustomerAuthService.class)
        );
    }

    private JsonNode sessionUpdate(OpenAiRealtimeSessionClient client) throws Exception {
        Method sessionUpdate = OpenAiRealtimeSessionClient.class.getDeclaredMethod("sessionUpdate", String.class);
        sessionUpdate.setAccessible(true);
        return (JsonNode) sessionUpdate.invoke(client, "test policy");
    }


    private JsonNode findTool(JsonNode update, String name) {
        for (JsonNode tool : update.path("session").path("tools")) {
            if (name.equals(tool.path("name").asText())) {
                return tool;
            }
        }
        throw new AssertionError("Tool not found: " + name);
    }
}
