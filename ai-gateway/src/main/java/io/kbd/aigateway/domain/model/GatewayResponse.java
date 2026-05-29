package io.kbd.aigateway.domain.model;

import io.kbd.aigateway.api.dto.response.ChatResponse;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class GatewayResponse {
    String id;
    String modelAlias;
    String resolvedModel;
    Provider provider;
    String content;
    String finishReason;
    Integer promptTokens;
    Integer completionTokens;
    Long latencyMs;
}
