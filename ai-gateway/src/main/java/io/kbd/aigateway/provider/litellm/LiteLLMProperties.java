package io.kbd.aigateway.provider.litellm;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "aigateway.provider.litellm")
public class LiteLLMProperties {
    private String baseUrl;
    private String apiKey;
    private int timeoutMs = 60000;
}
