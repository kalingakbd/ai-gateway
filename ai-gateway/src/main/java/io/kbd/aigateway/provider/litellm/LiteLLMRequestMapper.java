package io.kbd.aigateway.provider.litellm;

import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.domain.model.GatewayRequest;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class LiteLLMRequestMapper {

    public Map<String, Object> toBody(GatewayRequest request, boolean stream) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", request.getModelAlias());
        body.put("messages", toMessageList(request.getMessages()));
        body.put("stream", stream);

        if (request.getMaxTokens() != null) body.put("max_tokens", request.getMaxTokens());
        if (request.getTemperature() != null) body.put("temperature", request.getTemperature());
        if (request.getTopP() != null) body.put("top_p", request.getTopP());

        return body;
    }

    private List<Map<String, String>> toMessageList(List<Message> messages) {
        return messages.stream()
                .map(m -> Map.of("role", m.role(), "content", m.content()))
                .toList();
    }
}
