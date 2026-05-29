package io.kbd.aigateway.security.scanner.trufflehog;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "aigateway.security.secret-scanning")
public class SecretScannerProperties {

    private boolean enabled = false;

    /** "local" uses built-in regex patterns; "cli" spawns the TruffleHog binary. */
    private String mode = "local";

    /** When false, system-role messages (app-controlled prompts) are skipped. */
    private boolean scanSystemMessages = false;

    /** Path to the trufflehog binary; only used when mode=cli. */
    private String cliPath = "trufflehog";

    /** Subprocess timeout in milliseconds; only used when mode=cli. */
    private long cliTimeoutMs = 5000;
}
