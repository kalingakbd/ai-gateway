package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.request.ChatRequest;
import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.api.dto.response.ChatResponse;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ProviderPort;
import io.kbd.aigateway.observability.RequestAuditLogger;
import io.kbd.aigateway.routing.RoutingStrategy;
import io.kbd.aigateway.routing.model.RouteResolution;
import io.kbd.aigateway.security.SecurityBlockException;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import io.kbd.aigateway.security.pipeline.SafetyPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock private ProviderPort litellmProvider;
    @Mock private RoutingStrategy routingStrategy;
    @Mock private SafetyPipeline safetyPipeline;
    @Mock private RequestAuditLogger auditLogger;

    private ChatService chatService;

    private final AuthenticatedClient client = new AuthenticatedClient(
            "key-1", "tenant-1", "Test Tenant", false, 60);

    @BeforeEach
    void setUp() {
        lenient().when(litellmProvider.provider()).thenReturn(Provider.LITELLM);
        chatService = new ChatService(List.of(litellmProvider), routingStrategy, safetyPipeline, auditLogger);
    }

    @Test
    void chat_routesToProviderAndReturnsResponse() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "Hello")),
                false, null, null, null);
        GatewayResponse fakeResponse = GatewayResponse.builder()
                .id("resp-1").modelAlias("gpt-4o").resolvedModel("gpt-4o")
                .provider(Provider.LITELLM).content("Hi there").finishReason("stop")
                .promptTokens(10).completionTokens(5).latencyMs(200L)
                .build();

        when(routingStrategy.resolve(any())).thenReturn(new RouteResolution(Provider.LITELLM, "gpt-4o"));
        when(litellmProvider.chat(any())).thenReturn(fakeResponse);

        ChatResponse result = chatService.chat(request, client);

        assertThat(result).isNotNull();
        assertThat(result.choices()).hasSize(1);
        assertThat(result.choices().get(0).message().content()).isEqualTo("Hi there");
        verify(safetyPipeline).checkInput(any(GatewayRequest.class));
        verify(auditLogger).log(any(), any(), eq("CHAT"));
    }

    @Test
    void chat_passesCorrectTenantToGatewayRequest() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "Hello")),
                false, null, null, null);
        when(routingStrategy.resolve(any())).thenReturn(new RouteResolution(Provider.LITELLM, "gpt-4o"));
        when(litellmProvider.chat(any())).thenReturn(GatewayResponse.builder()
                .id("r").modelAlias("gpt-4o").provider(Provider.LITELLM)
                .content("").finishReason("stop").promptTokens(1).completionTokens(1).latencyMs(10L).build());

        chatService.chat(request, client);

        verify(litellmProvider).chat(argThat(r -> "tenant-1".equals(r.getTenantId())));
    }

    @Test
    void chat_blocksSafetyViolation() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "bad content")),
                false, null, null, null);
        doThrow(new RuntimeException("Safety violation")).when(safetyPipeline).checkInput(any());

        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> chatService.chat(request, client));

        verifyNoInteractions(litellmProvider);
    }

    @Test
    void chat_logsBlockedAndRethrowsOnSecurityException() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "secret prompt")),
                false, null, null, null);
        doThrow(new SecurityBlockException("SECRET_DETECTED"))
                .when(safetyPipeline).checkInput(any());

        org.junit.jupiter.api.Assertions.assertThrows(SecurityBlockException.class,
                () -> chatService.chat(request, client));

        verify(auditLogger).logBlocked(any(GatewayRequest.class), eq("SECRET_DETECTED"), anyString(), eq("CHAT"));
        verifyNoInteractions(litellmProvider);
    }

    @Test
    void chat_logsErrorAndRethrowsWhenProviderFails() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "Hello")),
                false, null, null, null);
        when(routingStrategy.resolve(any())).thenReturn(new RouteResolution(Provider.LITELLM, "gpt-4o"));
        doThrow(new RuntimeException("Provider timeout")).when(litellmProvider).chat(any());

        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> chatService.chat(request, client));

        verify(auditLogger).logError(any(GatewayRequest.class), eq("Provider timeout"), eq("CHAT"));
    }

    @Test
    void chat_propagatesTenantAndApiKeyIdToGatewayRequest() {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(new Message("user", "Hi")),
                false, null, null, null);
        when(routingStrategy.resolve(any())).thenReturn(new RouteResolution(Provider.LITELLM, "gpt-4o"));
        when(litellmProvider.chat(any())).thenReturn(GatewayResponse.builder()
                .id("r").modelAlias("gpt-4o").provider(Provider.LITELLM)
                .content("").finishReason("stop").promptTokens(1).completionTokens(1).latencyMs(10L).build());

        chatService.chat(request, client);

        verify(litellmProvider).chat(argThat(r ->
                "tenant-1".equals(r.getTenantId()) && "key-1".equals(r.getApiKeyId())));
    }
}
