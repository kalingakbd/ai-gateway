package io.kbd.aigateway.security.filter;

import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.persistence.entity.ApiKeyEntity;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";
    private static final String MASTER_KEY_HEADER = "X-Master-Key";

    private final ApiKeyRepository apiKeyRepository;

    @org.springframework.beans.factory.annotation.Value("${aigateway.security.master-key:}")
    private String masterKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String rawKey = request.getHeader(API_KEY_HEADER);

        String providedMasterKey = request.getHeader(MASTER_KEY_HEADER);
        if (masterKey != null && !masterKey.isBlank() && masterKey.equals(providedMasterKey)) {
            AuthenticatedClient admin = new AuthenticatedClient("master", "system", "System", true, Integer.MAX_VALUE);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
            log.info("AUTH OK [{}] {} — master key", request.getMethod(), request.getRequestURI());
            chain.doFilter(request, response);
            return;
        }

        if (rawKey == null || rawKey.isBlank()) {
            log.warn("AUTH REJECTED [{}] {} — no X-API-Key header", request.getMethod(), request.getRequestURI());
        } else {
            String keyHash = sha256(rawKey);
            var found = apiKeyRepository.findByKeyHash(keyHash);

            if (found.isEmpty()) {
                log.warn("AUTH REJECTED [{}] {} — key not found", request.getMethod(), request.getRequestURI());
            } else {
                var keyEntity = found.get();
                if (!keyEntity.getStatus().equals("ACTIVE")) {
                    log.warn("AUTH REJECTED [{}] {} — key status is {}", request.getMethod(), request.getRequestURI(), keyEntity.getStatus());
                } else if (keyEntity.getExpiresAt() != null && !keyEntity.getExpiresAt().isAfter(Instant.now())) {
                    log.warn("AUTH REJECTED [{}] {} — key expired", request.getMethod(), request.getRequestURI());
                } else {
                    AuthenticatedClient client = toClient(keyEntity);
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(client, null, client.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    log.info("AUTH OK [{}] {} — tenant={}", request.getMethod(), request.getRequestURI(), client.tenantId());
                }
            }
        }

        chain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui") || path.startsWith("/api-docs") || path.startsWith("/actuator");
    }

    private AuthenticatedClient toClient(ApiKeyEntity key) {
        return new AuthenticatedClient(
                key.getId(),
                key.getTenant().getId(),
                key.getTenant().getName(),
                Boolean.TRUE.equals(key.getAdminKey()),
                key.getRateLimitRpm() != null ? key.getRateLimitRpm() : 60
        );
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
