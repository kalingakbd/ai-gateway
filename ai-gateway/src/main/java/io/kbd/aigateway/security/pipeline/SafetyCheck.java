package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.model.SafetyResult;

public interface SafetyCheck {

    SafetyResult check(GatewayRequest request);

    boolean isEnabled();

    int order();

    default String blockReason() {
        return "SAFETY_VIOLATION";
    }
}
