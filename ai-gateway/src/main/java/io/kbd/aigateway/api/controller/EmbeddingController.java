package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.request.EmbeddingRequest;
import io.kbd.aigateway.api.dto.response.EmbeddingResponse;
import io.kbd.aigateway.domain.service.ChatService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "Embeddings", description = "OpenAI-compatible embedding endpoint")
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class EmbeddingController {

    private final ChatService chatService;

    @Operation(summary = "Create embeddings", description = "Generate vector embeddings for input text.")
    @PostMapping("/embeddings")
    public ResponseEntity<EmbeddingResponse> embed(
            @Valid @RequestBody EmbeddingRequest request,
            @AuthenticationPrincipal AuthenticatedClient client) {

        log.info("EMBED tenant={} model={}", client.tenantId(), request.model());
        return ResponseEntity.ok(chatService.embed(request, client));
    }
}
