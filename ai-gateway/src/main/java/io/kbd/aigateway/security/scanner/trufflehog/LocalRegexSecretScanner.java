package io.kbd.aigateway.security.scanner.trufflehog;

import io.kbd.aigateway.security.scanner.Violation;
import io.kbd.aigateway.security.scanner.ViolationSeverity;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Regex-based secret scanner modelled on TruffleHog OSS detector definitions.
 * Active when mode=local (default). No external binary or network required.
 */
@Slf4j
public class LocalRegexSecretScanner implements TruffleHogClient {

    private record SecretPattern(String detectorName, ViolationSeverity severity, Pattern regex) {}

    private static final List<SecretPattern> PATTERNS = List.of(
            new SecretPattern("AWS_ACCESS_KEY_ID", ViolationSeverity.HIGH,
                    Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b")),
            new SecretPattern("GITHUB_TOKEN", ViolationSeverity.HIGH,
                    Pattern.compile("\\b(?:ghp_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{22,}|ghs_[A-Za-z0-9]{36})\\b")),
            new SecretPattern("OPENAI_API_KEY", ViolationSeverity.HIGH,
                    Pattern.compile("\\bsk-[A-Za-z0-9]{48}\\b")),
            new SecretPattern("GOOGLE_API_KEY", ViolationSeverity.HIGH,
                    Pattern.compile("\\bAIza[0-9A-Za-z\\-_]{35}\\b")),
            new SecretPattern("PRIVATE_KEY_HEADER", ViolationSeverity.HIGH,
                    Pattern.compile("-----BEGIN (?:RSA |EC |DSA |OPENSSH )?PRIVATE KEY(?: BLOCK)?-----")),
            new SecretPattern("SLACK_TOKEN", ViolationSeverity.HIGH,
                    Pattern.compile("\\bxox[baprs]-[0-9A-Za-z\\-]{10,}\\b")),
            new SecretPattern("STRIPE_SECRET_KEY", ViolationSeverity.HIGH,
                    Pattern.compile("\\b(?:sk_live_|rk_live_)[0-9A-Za-z]{24,}\\b")),
            new SecretPattern("CREDENTIAL_ASSIGNMENT", ViolationSeverity.MEDIUM,
                    Pattern.compile("(?i)(?:password|secret|api[-_]?key|access[-_]?token)\\s*[:=]\\s*[\"']?[A-Za-z0-9/+!@#$%]{16,}[\"']?"))
    );

    @Override
    public List<Violation> scan(String text) {
        if (text == null || text.isBlank()) return List.of();

        List<Violation> violations = new ArrayList<>();
        for (SecretPattern sp : PATTERNS) {
            if (sp.regex().matcher(text).find()) {
                log.debug("LocalRegexSecretScanner matched detector: {}", sp.detectorName());
                violations.add(new Violation(
                        sp.detectorName(),
                        sp.severity(),
                        "Potential " + sp.detectorName() + " credential detected"));
            }
        }
        return violations;
    }
}
