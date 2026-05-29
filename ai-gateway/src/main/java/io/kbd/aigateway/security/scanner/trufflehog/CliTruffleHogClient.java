package io.kbd.aigateway.security.scanner.trufflehog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.security.scanner.Violation;
import io.kbd.aigateway.security.scanner.ViolationSeverity;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * TruffleHogClient implementation that delegates to the real TruffleHog CLI.
 * Spawns `trufflehog stdin --json --no-verification`, pipes the text via stdin,
 * and parses the NDJSON output. Active when mode=cli.
 */
@Slf4j
@RequiredArgsConstructor
public class CliTruffleHogClient implements TruffleHogClient {

    private final SecretScannerProperties properties;
    private final ObjectMapper objectMapper;

    @PostConstruct
    void validateCliAvailable() {
        try {
            Process process = new ProcessBuilder(properties.getCliPath(), "--version")
                    .redirectErrorStream(true)
                    .start();
            process.waitFor(3, TimeUnit.SECONDS);
            log.info("TruffleHog CLI available at '{}'", properties.getCliPath());
        } catch (IOException e) {
            throw new IllegalStateException(
                    "TruffleHog CLI not found at '" + properties.getCliPath() +
                    "'. Install trufflehog or switch secret-scanning.mode to 'local'.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("TruffleHog version check interrupted");
        }
    }

    @Override
    public List<Violation> scan(String text) {
        if (text == null || text.isBlank()) return List.of();

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    properties.getCliPath(), "stdin", "--json", "--no-verification");
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process process = pb.start();

            try (OutputStream os = process.getOutputStream()) {
                os.write(text.getBytes(StandardCharsets.UTF_8));
            }

            List<Violation> violations = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    parseViolation(line).ifPresent(violations::add);
                }
            }

            boolean finished = process.waitFor(properties.getCliTimeoutMs(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("TruffleHog CLI timed out after {}ms", properties.getCliTimeoutMs());
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Secret scanning unavailable: CLI timeout");
            }

            return violations;

        } catch (ResponseStatusException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Secret scanning interrupted");
        } catch (IOException e) {
            log.error("TruffleHog CLI execution failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Secret scanning unavailable: " + e.getMessage());
        }
    }

    private Optional<Violation> parseViolation(String jsonLine) {
        try {
            JsonNode node = objectMapper.readTree(jsonLine);
            // Secret lines have DetectorName; the final summary line has scan_duration
            if (!node.has("DetectorName") || node.has("scan_duration")) {
                return Optional.empty();
            }
            String detectorName = node.get("DetectorName").asText();
            boolean verified = node.path("Verified").asBoolean(false);
            ViolationSeverity severity = verified ? ViolationSeverity.HIGH : ViolationSeverity.MEDIUM;
            return Optional.of(new Violation(
                    detectorName,
                    severity,
                    "Potential " + detectorName + " credential detected"));
        } catch (Exception e) {
            log.debug("Failed to parse TruffleHog output line: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
