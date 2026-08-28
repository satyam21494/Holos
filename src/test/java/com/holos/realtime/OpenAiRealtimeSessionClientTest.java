package com.holos.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.holos.config.AgentProperties;
import com.holos.domain.CallSession;
import com.holos.service.CustomerAuthService;
import com.holos.service.WorkflowToolRouter;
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

    @Test
    void aSessionWithNoPerAgentModelResolvesToThePlatformDefault() throws Exception {
        AgentProperties properties = new AgentProperties();
        properties.getRealtime().setOpenaiModel("gpt-realtime-1.5");
        OpenAiRealtimeSessionClient client = newClient(properties);
        CallSession session = new CallSession("session-1", "+15550002222");

        assertThat(resolveModel(client, session)).isEqualTo("gpt-realtime-1.5");
    }

    /** The actual fix: {@code AgentVersion.llmModel} was captured on every version but nothing in
     * the runtime ever read it back -- before this, every call ran the one platform-wide model
     * regardless of what a tenant configured per agent. */
    @Test
    void aSessionWithAPerAgentModelResolvesToThatModelInsteadOfThePlatformDefault() throws Exception {
        AgentProperties properties = new AgentProperties();
        properties.getRealtime().setOpenaiModel("gpt-realtime-1.5");
        OpenAiRealtimeSessionClient client = newClient(properties);
        CallSession session = new CallSession("session-2", "+15550002222");
        session.setLlmModel("gpt-realtime-mini");

        assertThat(resolveModel(client, session)).isEqualTo("gpt-realtime-mini");
    }

    @Test
    void aBlankPerAgentModelFallsBackToThePlatformDefaultRatherThanConnectingWithAnEmptyModel() throws Exception {
        AgentProperties properties = new AgentProperties();
        properties.getRealtime().setOpenaiModel("gpt-realtime-1.5");
        OpenAiRealtimeSessionClient client = newClient(properties);
        CallSession session = new CallSession("session-3", "+15550002222");
        session.setLlmModel("   ");

        assertThat(resolveModel(client, session)).isEqualTo("gpt-realtime-1.5");
    }

    @Test
    void theResolvedModelIsWhatActuallyEndsUpInTheSessionUpdatePayload() throws Exception {
        OpenAiRealtimeSessionClient client = newClient();
        CallSession session = new CallSession("session-4", "+15550002222");
        session.setLlmModel("gpt-realtime-mini");

        JsonNode update = sessionUpdate(client, resolveModel(client, session));

        assertThat(update.path("session").path("model").asText()).isEqualTo("gpt-realtime-mini");
    }

    private OpenAiRealtimeSessionClient newClient() {
        return newClient(new AgentProperties());
    }

    private OpenAiRealtimeSessionClient newClient(AgentProperties properties) {
        return new OpenAiRealtimeSessionClient(
                properties,
                new ObjectMapper(),
                mock(WorkflowToolRouter.class),
                mock(CustomerAuthService.class)
        );
    }

    private JsonNode sessionUpdate(OpenAiRealtimeSessionClient client) throws Exception {
        return sessionUpdate(client, "test-model");
    }

    private JsonNode sessionUpdate(OpenAiRealtimeSessionClient client, String model) throws Exception {
        Method sessionUpdate =
                OpenAiRealtimeSessionClient.class.getDeclaredMethod("sessionUpdate", String.class, String.class);
        sessionUpdate.setAccessible(true);
        return (JsonNode) sessionUpdate.invoke(client, "test policy", model);
    }

    private String resolveModel(OpenAiRealtimeSessionClient client, CallSession session) throws Exception {
        Method resolveModel = OpenAiRealtimeSessionClient.class.getDeclaredMethod("resolveModel", CallSession.class);
        resolveModel.setAccessible(true);
        return (String) resolveModel.invoke(client, session);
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
