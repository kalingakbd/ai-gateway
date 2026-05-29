package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.model.SafetyResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "aigateway.security.safety.trufflehog", name = "enabled", havingValue = "true")
public class TruffleHogCheck implements SafetyCheck {

    @Override
    public SafetyResult check(GatewayRequest request) {
        // TODO: scan message content for secrets using TruffleHog patterns
        return SafetyResult.ok();
    }

    @Override
    public boolean isEnabled() { return true; }

    @Override
    public int order() { return 20; }
}
