package io.kbd.aigateway.security.scanner.trufflehog;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Wires secret scanning clients. When enabled=true:
 * - LocalRegexSecretScanner always runs (catches generic credential patterns TruffleHog CLI has no detector for)
 * - CliTruffleHogClient also runs when mode=cli (catches verified/structured secrets with higher precision)
 * Both run simultaneously when mode=cli; only regex runs when mode=local (default).
 */
@Configuration
@ConditionalOnProperty(prefix = "aigateway.security.secret-scanning", name = "enabled", havingValue = "true")
public class SecretScannerConfig {

    @Bean
    public LocalRegexSecretScanner localRegexSecretScanner() {
        return new LocalRegexSecretScanner();
    }

    @Bean
    @ConditionalOnProperty(prefix = "aigateway.security.secret-scanning", name = "mode", havingValue = "cli")
    public CliTruffleHogClient cliTruffleHogClient(SecretScannerProperties props, ObjectMapper objectMapper) {
        return new CliTruffleHogClient(props, objectMapper);
    }

    @Bean
    public SecretScanner secretScanner(List<TruffleHogClient> clients, SecretScannerProperties props) {
        return new SecretScanner(clients, props);
    }
}
