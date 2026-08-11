package com.bankvoiceagent.bankapi.icici;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class IciciApiGateway {

    private final CoreBankingHttpGateway gateway;
    private final IciciHybridPayloadCodec payloadCodec;

    public IciciApiGateway(
            CoreBankingHttpGateway gateway,
            IciciHybridPayloadCodec payloadCodec
    ) {
        this.gateway = gateway;
        this.payloadCodec = payloadCodec;
    }

    public JsonNode post(
            String operation,
            String path,
            String service,
            Object request,
            boolean idempotent
    ) {
        String requestId = UUID.randomUUID().toString();
        JsonNode encodedRequest = payloadCodec.encode(service, requestId, request);
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-Request-Id", requestId);
        if (idempotent) {
            headers.put("Idempotency-Key", requestId);
        }
        JsonNode encodedResponse = gateway.post(
                operation,
                path,
                Map.of(),
                encodedRequest,
                headers
        );
        return payloadCodec.decode(encodedResponse);
    }
}
