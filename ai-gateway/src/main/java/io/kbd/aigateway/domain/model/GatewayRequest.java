package io.kbd.aigateway.domain.model;

import io.kbd.aigateway.api.dto.request.Message;
import lombok.Builder;
import lombok.Value;
import lombok.With;

import java.util.List;

@Value
@Builder
@With
public class GatewayRequest {
    String tenantId;
    String apiKeyId;
    String modelAlias;
    List<Message> messages;
    Boolean stream;
    Integer maxTokens;
    Double temperature;
    Double topP;
}
