package io.kbd.aigateway.security.scanner.trufflehog;

import io.kbd.aigateway.security.scanner.Violation;

import java.util.List;

/**
 * Seam for secret scanning backends. Swap implementations to switch between
 * local regex (development) and the real TruffleHog CLI (production).
 */
public interface TruffleHogClient {

    List<Violation> scan(String text);
}
