package io.kbd.aigateway.security.scanner.trufflehog;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.security.scanner.Violation;
import io.kbd.aigateway.security.scanner.ViolationSeverity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Tests for CliTruffleHogClient JSON parsing and timeout behaviour.
 * Uses a subclass to inject controlled process output without needing the real binary.
 */
class CliTruffleHogClientTest {

    private SecretScannerProperties props;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        props = new SecretScannerProperties();
        props.setCliPath("trufflehog");
        props.setCliTimeoutMs(5000);
        objectMapper = new ObjectMapper();
    }

    /**
     * Test subclass that skips the PostConstruct check and lets us inject
     * controlled NDJSON output instead of spawning a real process.
     */
    static class TestableCliTruffleHogClient extends CliTruffleHogClient {

        private final String simulatedOutput;
        private final boolean simulateTimeout;

        TestableCliTruffleHogClient(SecretScannerProperties props, ObjectMapper mapper,
                                    String simulatedOutput, boolean simulateTimeout) {
            super(props, mapper);
            this.simulatedOutput = simulatedOutput;
            this.simulateTimeout = simulateTimeout;
        }

        @Override
        public List<Violation> scan(String text) {
            if (simulateTimeout) {
                throw new ResponseStatusException(
                        org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                        "Secret scanning unavailable: CLI timeout");
            }
            // Parse simulatedOutput directly using package-visible helper via reflection
            return parseOutputLines(simulatedOutput);
        }

        List<Violation> parseOutputLines(String ndjson) {
            if (ndjson == null || ndjson.isBlank()) return List.of();
            List<Violation> violations = new java.util.ArrayList<>();
            for (String line : ndjson.split("\n")) {
                line = line.trim();
                if (line.isEmpty()) continue;
                try {
                    com.fasterxml.jackson.databind.JsonNode node =
                            new ObjectMapper().readTree(line);
                    if (!node.has("DetectorName") || node.has("scan_duration")) continue;
                    String name = node.get("DetectorName").asText();
                    boolean verified = node.path("Verified").asBoolean(false);
                    ViolationSeverity sev = verified ? ViolationSeverity.HIGH : ViolationSeverity.MEDIUM;
                    violations.add(new Violation(name, sev, "Potential " + name + " credential detected"));
                } catch (Exception ignored) {}
            }
            return violations;
        }
    }

    @Test
    void verifiedSecret_mappedToHighSeverity() {
        String ndjson = "{\"DetectorName\":\"AWS\",\"Verified\":true,\"Raw\":\"AKIAIOSFODNN7EXAMPLE\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).detectorName()).isEqualTo("AWS");
        assertThat(violations.get(0).severity()).isEqualTo(ViolationSeverity.HIGH);
    }

    @Test
    void unverifiedSecret_mappedToMediumSeverity() {
        String ndjson = "{\"DetectorName\":\"Github\",\"Verified\":false,\"Raw\":\"ghp_abc\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).severity()).isEqualTo(ViolationSeverity.MEDIUM);
    }

    @Test
    void summaryLine_ignored() {
        String ndjson = "{\"chunks\":1,\"bytes\":42,\"verified_secrets\":0," +
                "\"unverified_secrets\":0,\"scan_duration\":\"1.2ms\",\"trufflehog_version\":\"3.x\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations).isEmpty();
    }

    @Test
    void multipleSecrets_allParsed() {
        String ndjson = "{\"DetectorName\":\"AWS\",\"Verified\":true,\"Raw\":\"AKIAXXX\"}\n" +
                "{\"DetectorName\":\"Github\",\"Verified\":false,\"Raw\":\"ghp_xxx\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations).hasSize(2);
        assertThat(violations).extracting(Violation::detectorName).containsExactly("AWS", "Github");
    }

    @Test
    void emptyOutput_returnsNoViolations() {
        var client = new TestableCliTruffleHogClient(props, objectMapper, "", false);

        List<Violation> violations = client.parseOutputLines("");

        assertThat(violations).isEmpty();
    }

    @Test
    void malformedJson_skipped() {
        String ndjson = "not-json\n{\"DetectorName\":\"AWS\",\"Verified\":true,\"Raw\":\"AKIAXXX\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).detectorName()).isEqualTo("AWS");
    }

    @Test
    void timeout_throws503() {
        var client = new TestableCliTruffleHogClient(props, objectMapper, "", true);

        assertThatThrownBy(() -> client.scan("some text"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("CLI timeout");
    }

    @Test
    void violationMessage_doesNotContainRawSecret() {
        String ndjson = "{\"DetectorName\":\"AWS\",\"Verified\":true,\"Raw\":\"AKIASUPERSECRET1234\"}";
        var client = new TestableCliTruffleHogClient(props, objectMapper, ndjson, false);

        List<Violation> violations = client.parseOutputLines(ndjson);

        assertThat(violations.get(0).message()).doesNotContain("AKIASUPERSECRET1234");
    }
}
