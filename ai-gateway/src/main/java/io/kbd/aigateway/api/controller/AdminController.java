package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.admin.AdminApiKeyRequest;
import io.kbd.aigateway.api.dto.admin.AdminApiKeyResponse;
import io.kbd.aigateway.api.dto.admin.AdminTenantRequest;
import io.kbd.aigateway.api.dto.admin.AdminTenantResponse;
import io.kbd.aigateway.domain.service.ApiKeyService;
import io.kbd.aigateway.domain.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Tag(name = "Admin", description = "Tenant and API key management. Requires ADMIN key or GATEWAY_MASTER_KEY header.")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final TenantService tenantService;
    private final ApiKeyService apiKeyService;

    @Value("${aigateway.security.master-key:}")
    private String masterKey;

    // ── Tenants ───────────────────────────────────────────────────────────────

    @Operation(summary = "Create tenant",
            description = "Can be called with X-Master-Key header (no DB key required — useful for bootstrapping).")
    @PostMapping("/tenants")
    public ResponseEntity<AdminTenantResponse> createTenant(
            @Valid @RequestBody AdminTenantRequest request,
            @RequestHeader(value = "X-Master-Key", required = false) String providedMasterKey) {

        requireMasterKeyOrAdmin(providedMasterKey);
        AdminTenantResponse response = tenantService.create(request);
        log.info("TENANT CREATED id={} name={}", response.id(), response.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List all tenants")
    @GetMapping("/tenants")
    public ResponseEntity<List<AdminTenantResponse>> listTenants(
            @RequestHeader(value = "X-Master-Key", required = false) String providedMasterKey) {

        requireMasterKeyOrAdmin(providedMasterKey);
        List<AdminTenantResponse> tenants = tenantService.listAll();
        log.debug("LIST TENANTS count={}", tenants.size());
        return ResponseEntity.ok(tenants);
    }

    // ── API Keys ──────────────────────────────────────────────────────────────

    @Operation(summary = "Create API key for a tenant",
            description = "Returns the raw key value once — store it securely, it cannot be retrieved again.")
    @PostMapping("/tenants/{tenantId}/api-keys")
    public ResponseEntity<AdminApiKeyResponse> createApiKey(
            @PathVariable String tenantId,
            @RequestBody AdminApiKeyRequest request,
            @RequestHeader(value = "X-Master-Key", required = false) String providedMasterKey) {

        requireMasterKeyOrAdmin(providedMasterKey);
        AdminApiKeyResponse response = apiKeyService.create(tenantId, request);
        log.info("API KEY CREATED keyId={} tenant={} label={} admin={}", response.id(), tenantId, response.label(), response.adminKey());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List API keys for a tenant")
    @GetMapping("/tenants/{tenantId}/api-keys")
    public ResponseEntity<List<AdminApiKeyResponse>> listApiKeys(
            @PathVariable String tenantId,
            @RequestHeader(value = "X-Master-Key", required = false) String providedMasterKey) {

        requireMasterKeyOrAdmin(providedMasterKey);
        List<AdminApiKeyResponse> keys = apiKeyService.listForTenant(tenantId);
        log.debug("LIST API KEYS tenant={} count={}", tenantId, keys.size());
        return ResponseEntity.ok(keys);
    }

    @Operation(summary = "Revoke an API key")
    @DeleteMapping("/api-keys/{keyId}")
    public ResponseEntity<Void> revokeApiKey(
            @PathVariable String keyId,
            @RequestHeader(value = "X-Master-Key", required = false) String providedMasterKey) {

        requireMasterKeyOrAdmin(providedMasterKey);
        apiKeyService.revoke(keyId);
        log.info("API KEY REVOKED keyId={}", keyId);
        return ResponseEntity.noContent().build();
    }

    // ── Auth helper ───────────────────────────────────────────────────────────

    private void requireMasterKeyOrAdmin(String providedMasterKey) {
        if (masterKey != null && !masterKey.isBlank() && masterKey.equals(providedMasterKey)) {
            return;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            log.warn("ADMIN ACCESS DENIED — no valid master key or admin role");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Requires X-Master-Key header or an admin API key");
        }
    }
}
