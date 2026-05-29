package io.kbd.aigateway.provider.litellm;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ProviderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class LiteLLMAdapter implements ProviderPort {

    @Qualifier("litellmWebClient")
    private final WebClient webClient;
    private final LiteLLMRequestMapper requestMapper;
    private final LiteLLMResponseMapper responseMapper;

    @Override
    public GatewayResponse chat(GatewayRequest request) {
        log.info("→ LiteLLM POST /chat/completions model={}", request.getModelAlias());
        long start = System.currentTimeMillis();
        Map<String, Object> body = requestMapper.toBody(request, false);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> raw = (Map<String, Object>) webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            GatewayResponse response = responseMapper.fromChatResponse(raw, request.getModelAlias(), System.currentTimeMillis() - start);
            log.info("← LiteLLM {}ms prompt={} completion={}", response.getLatencyMs(), response.getPromptTokens(), response.getCompletionTokens());
            return response;
        } catch (WebClientResponseException e) {
            log.error("← LiteLLM HTTP {} {}ms — {}", e.getStatusCode().value(), System.currentTimeMillis() - start, e.getMessage());
            throw e;
        }
    }

    @Override
    public Flux<GatewayResponse> chatStream(GatewayRequest request) {
        log.info("→ LiteLLM POST /chat/completions model={} stream=true", request.getModelAlias());
        Map<String, Object> body = requestMapper.toBody(request, true);

        return webClient.post()
                .uri("/chat/completions")
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(line -> line.startsWith("data: ") && !line.equals("data: [DONE]"))
                .map(line -> line.substring(6))
                .map(json -> responseMapper.fromStreamChunk(json, request.getModelAlias()));
    }

    @Override
    public GatewayResponse embed(GatewayRequest request) {
        // TODO: implement embedding call to LiteLLM
        throw new UnsupportedOperationException("Embedding not yet implemented for LiteLLM adapter");
    }

    @Override
    public Provider provider() {
        return Provider.LITELLM;
    }
}
