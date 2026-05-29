package io.kbd.aigateway.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "A single message in a conversation")
public record Message(
        @NotBlank
        @Schema(description = "Role of the message author", allowableValues = {"system", "user", "assistant"}, example = "user")
        String role,

        @NotBlank
        @Schema(description = "Content of the message", example = "What is the capital of France?")
        String content
) {}
