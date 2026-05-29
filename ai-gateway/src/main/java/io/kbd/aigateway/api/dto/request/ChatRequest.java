package io.kbd.aigateway.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

@Schema(description = "Chat completion request (OpenAI-compatible)")
public record ChatRequest(
        @NotBlank
        @Schema(description = "Model alias to use", example = "gpt-4o")
        String model,

        @NotEmpty
        @Valid
        @Schema(description = "Conversation messages")
        List<Message> messages,

        @Schema(description = "Whether to stream the response via SSE", defaultValue = "false")
        Boolean stream,

        @JsonProperty("max_tokens")
        @Schema(description = "Maximum tokens to generate", example = "1024")
        Integer maxTokens,

        @Schema(description = "Sampling temperature (0.0–2.0)", example = "0.7")
        Double temperature,

        @JsonProperty("top_p")
        @Schema(description = "Top-p sampling", example = "1.0")
        Double topP
) {}
