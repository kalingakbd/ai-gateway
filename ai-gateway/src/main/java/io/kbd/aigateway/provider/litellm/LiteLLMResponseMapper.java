package io.kbd.aigateway.provider.litellm;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.model.Provider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class LiteLLMResponseMapper {

    private final ObjectMapper objectMapper;

    @SuppressWarnings("unchecked")
    public GatewayResponse fromChatResponse(Map<String, Object> raw, String modelAlias, long latencyMs) {
        if (raw == null) throw new IllegalStateException("Empty response from LiteLLM");

        String id = (String) raw.getOrDefault("id", UUID.randomUUID().toString());

        List<Map<String, Object>> choices = (List<Map<String, Object>>) raw.get("choices");
        Map<String, Object> firstChoice = (choices != null && !choices.isEmpty()) ? choices.get(0) : Map.of();

        Map<String, Object> message = (Map<String, Object>) firstChoice.getOrDefault("message", Map.of());
        String content = (String) message.getOrDefault("content", "");
        String finishReason = (String) firstChoice.getOrDefault("finish_reason", "stop");

        Map<String, Object> usage = (Map<String, Object>) raw.getOrDefault("usage", Map.of());
        Integer promptTokens = (Integer) usage.getOrDefault("prompt_tokens", 0);
        Integer completionTokens = (Integer) usage.getOrDefault("completion_tokens", 0);
        String resolvedModel = (String) raw.getOrDefault("model", modelAlias);

        return GatewayResponse.builder()
                .id(id)
                .modelAlias(modelAlias)
                .resolvedModel(resolvedModel)
                .provider(Provider.LITELLM)
                .content(content)
                .finishReason(finishReason)
                .promptTokens(promptTokens)
                .completionTokens(completionTokens)
                .latencyMs(latencyMs)
                .build();
    }

    public GatewayResponse fromStreamChunk(String json, String modelAlias) {
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<>() {});
            return fromChatResponse(raw, modelAlias, 0L);
        } catch (Exception e) {
            log.warn("Failed to parse stream chunk: {}", json, e);
            return GatewayResponse.builder()
                    .modelAlias(modelAlias)
                    .provider(Provider.LITELLM)
                    .content("")
                    .build();
        }
    }
}
