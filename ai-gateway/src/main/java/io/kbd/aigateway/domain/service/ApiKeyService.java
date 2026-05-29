package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.admin.AdminApiKeyRequest;
import io.kbd.aigateway.api.dto.admin.AdminApiKeyResponse;
import io.kbd.aigateway.persistence.entity.ApiKeyEntity;
import io.kbd.aigateway.persistence.entity.TenantEntity;
import io.kbd.aigateway.persistence.repository.ApiKeyJpaRepository;
import io.kbd.aigateway.persistence.repository.TenantJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final ApiKeyJpaRepository apiKeyRepository;
    private final TenantJpaRepository tenantRepository;

    public AdminApiKeyResponse create(String tenantId, AdminApiKeyRequest request) {
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> {
                    log.warn("API key creation failed — tenant not found: {}", tenantId);
                    return new IllegalArgumentException("Tenant not found: " + tenantId);
                });

        String rawKey = "ak-" + UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
        String keyHash = sha256(rawKey);

        ApiKeyEntity entity = ApiKeyEntity.builder()
                .tenant(tenant)
                .keyHash(keyHash)
                .label(request.label())
                .status("ACTIVE")
                .rateLimitRpm(request.rateLimitRpm() != null ? request.rateLimitRpm() : 60)
                .adminKey(Boolean.TRUE.equals(request.adminKey()))
                .expiresAt(request.expiresAt())
                .build();

        ApiKeyEntity saved = apiKeyRepository.save(entity);
        log.info("API KEY CREATED keyId={} tenant={} label={} admin={} rpmLimit={}",
                saved.getId(), tenantId, saved.getLabel(), saved.getAdminKey(), saved.getRateLimitRpm());
        return toResponse(saved, rawKey);
    }

    public List<AdminApiKeyResponse> listForTenant(String tenantId) {
        if (!tenantRepository.existsById(tenantId)) {
            log.warn("API key list failed — tenant not found: {}", tenantId);
            throw new IllegalArgumentException("Tenant not found: " + tenantId);
        }
        List<ApiKeyEntity> keys = apiKeyRepository.findByTenantId(tenantId);
        log.debug("LIST API KEYS tenant={} count={}", tenantId, keys.size());
        return keys.stream().map(k -> toResponse(k, null)).toList();
    }

    public void revoke(String keyId) {
        ApiKeyEntity key = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> {
                    log.warn("API key revocation failed — key not found: {}", keyId);
                    return new IllegalArgumentException("API key not found: " + keyId);
                });
        String previousStatus = key.getStatus();
        key.setStatus("REVOKED");
        apiKeyRepository.save(key);
        log.info("API KEY REVOKED keyId={} previousStatus={}", keyId, previousStatus);
    }

    private AdminApiKeyResponse toResponse(ApiKeyEntity e, String rawKey) {
        return new AdminApiKeyResponse(
                e.getId(), e.getTenant().getId(), e.getLabel(), e.getStatus(),
                e.getRateLimitRpm(), e.getAdminKey(), e.getExpiresAt(), e.getCreatedAt(),
                rawKey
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
