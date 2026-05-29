package io.kbd.aigateway.security.scanner.trufflehog;

import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.security.scanner.ScanRequest;
import io.kbd.aigateway.security.scanner.ScanResult;
import io.kbd.aigateway.security.scanner.ViolationSeverity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LocalRegexSecretScannerTest {

    private LocalRegexSecretScanner scanner;
    private SecretScannerProperties props;

    @BeforeEach
    void setUp() {
        scanner = new LocalRegexSecretScanner();
        props = new SecretScannerProperties();
        props.setScanSystemMessages(false);
    }

    private SecretScanner secretScanner() {
        return new SecretScanner(List.of(scanner), props);
    }

    private ScanRequest request(String role, String content) {
        return new ScanRequest("tenant-1", List.of(new Message(role, content)));
    }

    @Test
    void cleanPrompt_passes() {
        ScanResult result = secretScanner().scan(request("user", "What is the capital of France?"));
        assertThat(result.passed()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    @Test
    void awsAccessKey_blocked() {
        ScanResult result = secretScanner().scan(request("user", "My key is AKIAIOSFODNN7EXAMPLE"));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).anyMatch(v ->
                v.detectorName().equals("AWS_ACCESS_KEY_ID") && v.severity() == ViolationSeverity.HIGH);
    }

    @Test
    void privateKeyHeader_blocked() {
        ScanResult result = secretScanner().scan(
                request("user", "Here is my key: -----BEGIN RSA PRIVATE KEY-----"));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).anyMatch(v ->
                v.detectorName().equals("PRIVATE_KEY_HEADER") && v.severity() == ViolationSeverity.HIGH);
    }

    @Test
    void githubToken_blocked() {
        String token = "ghp_" + "A".repeat(36);
        ScanResult result = secretScanner().scan(request("user", "token: " + token));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).anyMatch(v ->
                v.detectorName().equals("GITHUB_TOKEN") && v.severity() == ViolationSeverity.HIGH);
    }

    @Test
    void credentialAssignment_blocked() {
        ScanResult result = secretScanner().scan(request("user", "password=SuperSecret123!XYZabc"));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).anyMatch(v ->
                v.detectorName().equals("CREDENTIAL_ASSIGNMENT") && v.severity() == ViolationSeverity.MEDIUM);
    }

    @Test
    void systemMessage_skipped_byDefault() {
        // props.scanSystemMessages = false (default)
        ScanResult result = secretScanner().scan(request("system", "AKIAIOSFODNN7EXAMPLE"));
        assertThat(result.passed()).isTrue();
    }

    @Test
    void systemMessage_scanned_whenEnabled() {
        props.setScanSystemMessages(true);
        ScanResult result = secretScanner().scan(request("system", "AKIAIOSFODNN7EXAMPLE"));
        assertThat(result.passed()).isFalse();
    }

    @Test
    void multipleSecrets_allReported() {
        List<Message> messages = List.of(
                new Message("user", "AKIAIOSFODNN7EXAMPLE"),
                new Message("user", "-----BEGIN RSA PRIVATE KEY-----")
        );
        ScanResult result = secretScanner().scan(new ScanRequest("tenant-1", messages));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).hasSize(2);
    }

    @Test
    void emptyMessages_passes() {
        ScanResult result = secretScanner().scan(new ScanRequest("tenant-1", List.of()));
        assertThat(result.passed()).isTrue();
    }

    @Test
    void openaiKey_blocked() {
        String key = "sk-" + "A".repeat(48);
        ScanResult result = secretScanner().scan(request("user", "my key: " + key));
        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).anyMatch(v -> v.detectorName().equals("OPENAI_API_KEY"));
    }
}
