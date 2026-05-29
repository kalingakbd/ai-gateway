package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.request.ChatRequest;
import io.kbd.aigateway.api.dto.response.ChatResponse;
import io.kbd.aigateway.api.dto.response.ChatStreamChunk;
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
import reactor.core.publisher.Flux;

@Slf4j
@Tag(name = "Chat", description = "OpenAI-compatible chat completions endpoint")
@RestController
@RequestMapping("/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(
            summary = "Create chat completion",
            description = "Non-streaming: returns a single ChatResponse. Streaming: set stream=true and consume SSE events."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successful response",
                    content = @Content(schema = @Schema(implementation = ChatResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized — invalid or missing API key"),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
            @ApiResponse(responseCode = "502", description = "Provider error")
    })
    @PostMapping(value = "/completions",
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_EVENT_STREAM_VALUE})
    public ResponseEntity<?> completions(
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal AuthenticatedClient client) {

        boolean streaming = Boolean.TRUE.equals(request.stream());
        log.info("CHAT tenant={} model={} stream={}", client.tenantId(), request.model(), streaming);

        if (streaming) {
            Flux<ChatStreamChunk> stream = chatService.chatStream(request, client);
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .body(stream);
        }

        return ResponseEntity.ok(chatService.chat(request, client));
    }
}
