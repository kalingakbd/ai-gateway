package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.request.ChatRequest;
import io.kbd.aigateway.api.dto.request.EmbeddingRequest;
import io.kbd.aigateway.api.dto.response.ChatResponse;
import io.kbd.aigateway.api.dto.response.ChatStreamChunk;
import io.kbd.aigateway.api.dto.response.EmbeddingResponse;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.port.ProviderPort;
import io.kbd.aigateway.observability.RequestAuditLogger;
import io.kbd.aigateway.routing.RoutingStrategy;
import io.kbd.aigateway.routing.model.RouteResolution;
import io.kbd.aigateway.security.SecurityBlockException;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import io.kbd.aigateway.security.pipeline.SafetyPipeline;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final List<ProviderPort> providers;
    private final RoutingStrategy routingStrategy;
    private final SafetyPipeline safetyPipeline;
    private final RequestAuditLogger auditLogger;

    public ChatResponse chat(ChatRequest request, AuthenticatedClient client) {
        GatewayRequest gatewayRequest = toGatewayRequest(request, client);

        try {
            safetyPipeline.checkInput(gatewayRequest);
        } catch (SecurityBlockException e) {
            auditLogger.logBlocked(gatewayRequest, e.getBlockReason(), e.getErrorCode(), "CHAT");
            throw e;
        }

        RouteResolution route = routingStrategy.resolve(gatewayRequest);
        ProviderPort provider = providerFor(route);

        GatewayResponse response;
        try {
            response = provider.chat(gatewayRequest.withModelAlias(route.resolvedModel()));
        } catch (Exception e) {
            auditLogger.logError(gatewayRequest, e.getMessage(), "CHAT");
            throw e;
        }
        auditLogger.log(gatewayRequest, response, "CHAT");
        log.info("CHAT DONE tenant={} model={} provider={} {}ms prompt={} completion={}",
                gatewayRequest.getTenantId(), gatewayRequest.getModelAlias(),
                response.getProvider(), response.getLatencyMs(),
                response.getPromptTokens(), response.getCompletionTokens());

        return toChatResponse(response);
    }

    public Flux<ChatStreamChunk> chatStream(ChatRequest request, AuthenticatedClient client) {
        GatewayRequest gatewayRequest = toGatewayRequest(request, client);

        try {
            safetyPipeline.checkInput(gatewayRequest);
        } catch (SecurityBlockException e) {
            auditLogger.logBlocked(gatewayRequest, e.getBlockReason(), e.getErrorCode(), "CHAT_STREAM");
            throw e;
        }

        RouteResolution route = routingStrategy.resolve(gatewayRequest);
        ProviderPort provider = providerFor(route);

        auditLogger.logError(gatewayRequest, null, "CHAT_STREAM");

        return provider.chatStream(gatewayRequest.withModelAlias(route.resolvedModel()))
                .map(this::toStreamChunk);
    }

    public EmbeddingResponse embed(EmbeddingRequest request, AuthenticatedClient client) {
        // TODO: implement embedding flow similar to chat()
        throw new UnsupportedOperationException("Not yet implemented");
    }

    private GatewayRequest toGatewayRequest(ChatRequest req, AuthenticatedClient client) {
        return GatewayRequest.builder()
                .tenantId(client.tenantId())
                .apiKeyId(client.apiKeyId())
                .modelAlias(req.model())
                .messages(req.messages())
                .stream(req.stream())
                .maxTokens(req.maxTokens())
                .temperature(req.temperature())
                .topP(req.topP())
                .build();
    }

    private ProviderPort providerFor(RouteResolution route) {
        return providers.stream()
                .filter(p -> p.provider() == route.provider())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No provider registered for: " + route.provider()));
    }

    private ChatResponse toChatResponse(GatewayResponse r) {
        // TODO: full mapping
        return new ChatResponse(
                r.getId(), "chat.completion", System.currentTimeMillis() / 1000,
                r.getModelAlias(),
                List.of(new ChatResponse.Choice(0, r.getFinishReason(),
                        new ChatResponse.ResponseMessage("assistant", r.getContent()))),
                new ChatResponse.Usage(r.getPromptTokens(), r.getCompletionTokens(),
                        r.getPromptTokens() + r.getCompletionTokens())
        );
    }

    private ChatStreamChunk toStreamChunk(GatewayResponse r) {
        return new ChatStreamChunk(r.getId(), "chat.completion.chunk",
                System.currentTimeMillis() / 1000, r.getModelAlias(),
                List.of(new ChatStreamChunk.StreamChoice(0,
                        new ChatStreamChunk.Delta("assistant", r.getContent()),
                        r.getFinishReason()))
        );
    }
}
