package io.kbd.aigateway.provider.image.nanobanana;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "aigateway.provider.nanobanana")
public class NanobananaProperties {
    private String baseUrl;
    private String apiKey;
    private int timeoutMs = 120000;
}
