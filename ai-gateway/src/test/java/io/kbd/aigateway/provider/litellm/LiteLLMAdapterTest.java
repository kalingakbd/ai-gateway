package io.kbd.aigateway.provider.litellm;

import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.model.Provider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class LiteLLMAdapterTest {

    @Mock private WebClient webClient;
    @Mock private LiteLLMRequestMapper requestMapper;
    @Mock private LiteLLMResponseMapper responseMapper;

    @InjectMocks
    private LiteLLMAdapter adapter;

    @Test
    void provider_returnsLiteLLM() {
        assertThat(adapter.provider()).isEqualTo(Provider.LITELLM);
    }

    @Test
    void requestMapper_buildsCorrectBody() {
        LiteLLMRequestMapper mapper = new LiteLLMRequestMapper();
        GatewayRequest request = GatewayRequest.builder()
                .modelAlias("gpt-4o")
                .messages(List.of(new Message("user", "Hello")))
                .temperature(0.7)
                .maxTokens(512)
                .build();

        var body = mapper.toBody(request, false);

        assertThat(body.get("model")).isEqualTo("gpt-4o");
        assertThat(body.get("stream")).isEqualTo(false);
        assertThat(body.get("temperature")).isEqualTo(0.7);
        assertThat(body.get("max_tokens")).isEqualTo(512);
    }

    @Test
    void responseMapper_parsesChatResponse() {
        LiteLLMResponseMapper mapper = new LiteLLMResponseMapper(new com.fasterxml.jackson.databind.ObjectMapper());

        java.util.Map<String, Object> raw = new java.util.HashMap<>();
        raw.put("id", "chatcmpl-123");
        raw.put("model", "gpt-4o-2024-11-20");
        raw.put("choices", List.of(
                new java.util.HashMap<>(java.util.Map.of(
                        "index", 0,
                        "finish_reason", "stop",
                        "message", java.util.Map.of("role", "assistant", "content", "Hello!")
                ))
        ));
        raw.put("usage", java.util.Map.of("prompt_tokens", 10, "completion_tokens", 5));

        GatewayResponse response = mapper.fromChatResponse(raw, "gpt-4o", 300L);

        assertThat(response.getId()).isEqualTo("chatcmpl-123");
        assertThat(response.getContent()).isEqualTo("Hello!");
        assertThat(response.getFinishReason()).isEqualTo("stop");
        assertThat(response.getPromptTokens()).isEqualTo(10);
        assertThat(response.getProvider()).isEqualTo(Provider.LITELLM);
    }
}
