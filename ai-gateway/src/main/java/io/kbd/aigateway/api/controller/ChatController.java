package io.kbd.aigateway.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.api.dto.request.ChatRequest;
import io.kbd.aigateway.api.dto.response.ChatResponse;
import io.kbd.aigateway.api.dto.response.ChatStreamChunk;
import io.kbd.aigateway.api.dto.response.ContentPolicyViolationResponse;
import io.kbd.aigateway.domain.service.ChatService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Tag(name = "Chat", description = "OpenAI-compatible chat completions endpoint")
@RestController
@RequestMapping("/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ObjectMapper objectMapper;

    @Operation(summary = "Create chat completion (non-streaming)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successful response",
                    content = @Content(schema = @Schema(implementation = ChatResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized — invalid or missing API key"),
            @ApiResponse(responseCode = "422", description = "Content policy violation — request blocked before reaching the provider. Response includes `errorCode` for support tracing.",
                    content = @Content(schema = @Schema(implementation = ContentPolicyViolationResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
            @ApiResponse(responseCode = "502", description = "Provider error")
    })
    @PostMapping(value = "/completions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatResponse> completions(
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal AuthenticatedClient client) {

        log.info("CHAT tenant={} model={} stream=false", client.tenantId(), request.model());
        return ResponseEntity.ok(chatService.chat(request, client));
    }

    @Operation(summary = "Create chat completion (streaming SSE)",
            description = "Set Accept: text/event-stream header. Each chunk is a data: {json} SSE event. Stream ends with data: [DONE].")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SSE stream of ChatStreamChunk events"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized — invalid or missing API key"),
            @ApiResponse(responseCode = "422", description = "Content policy violation — request blocked before reaching the provider. Response includes `errorCode` for support tracing.",
                    content = @Content(schema = @Schema(implementation = ContentPolicyViolationResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @PostMapping(value = "/completions", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter completionsStream(
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal AuthenticatedClient client) {

        log.info("CHAT tenant={} model={} stream=true", client.tenantId(), request.model());

        SseEmitter emitter = new SseEmitter(0L); // provider timeout-ms governs; no emitter-level cutoff
        chatService.chatStream(request, client)
                .subscribe(
                        chunk -> sendChunk(emitter, chunk),
                        emitter::completeWithError,
                        () -> sendDone(emitter)
                );
        return emitter;
    }

    private void sendChunk(SseEmitter emitter, ChatStreamChunk chunk) {
        try {
            emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(chunk)));
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }

    private void sendDone(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().data("[DONE]"));
            emitter.complete();
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }
}
