package io.kbd.aigateway.observability;

import io.kbd.aigateway.domain.model.GatewayResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TokenUsageRecorder {

    public void record(String tenantId, String modelAlias, GatewayResponse response) {
        // TODO: push to metrics backend (Prometheus counter, Datadog, etc.)
        log.debug("tokens tenant={} model={} prompt={} completion={}",
                tenantId, modelAlias, response.getPromptTokens(), response.getCompletionTokens());
    }
}
