package io.kbd.aigateway.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Embedding generation request (OpenAI-compatible)")
public record EmbeddingRequest(
        @NotBlank
        @Schema(description = "Model alias to use", example = "text-embedding-3-small")
        String model,

        @NotNull
        @Schema(description = "Text or list of texts to embed", example = "The quick brown fox")
        Object input
) {}
