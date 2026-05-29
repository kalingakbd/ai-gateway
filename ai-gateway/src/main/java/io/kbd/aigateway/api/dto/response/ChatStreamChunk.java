package io.kbd.aigateway.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Single SSE chunk in a streaming chat response")
public record ChatStreamChunk(
        String id,
        String object,
        Long created,
        String model,
        List<StreamChoice> choices
) {
    public record StreamChoice(
            Integer index,
            Delta delta,
            @JsonProperty("finish_reason") String finishReason
    ) {}

    public record Delta(String role, String content) {}
}
