package io.kbd.aigateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("aigateway.observability")
@Data
public class ObservabilityProperties {
    private boolean auditLog = true;
    private boolean payloadLog = false;
    private boolean tokenTracking = true;
}
