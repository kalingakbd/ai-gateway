package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.admin.AdminApiKeyRequest;
import io.kbd.aigateway.api.dto.admin.AdminApiKeyResponse;
import io.kbd.aigateway.persistence.entity.ApiKeyEntity;
import io.kbd.aigateway.persistence.entity.TenantEntity;
import io.kbd.aigateway.persistence.repository.ApiKeyJpaRepository;
import io.kbd.aigateway.persistence.repository.TenantJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock private ApiKeyJpaRepository apiKeyRepository;
    @Mock private TenantJpaRepository tenantRepository;
    @InjectMocks private ApiKeyService apiKeyService;

    private final TenantEntity tenant = TenantEntity.builder()
            .id("t-1").name("Acme").status("ACTIVE").build();

    @Test
    void create_generatesRawKeyAndStoresHash() {
        when(tenantRepository.findById("t-1")).thenReturn(Optional.of(tenant));
        when(apiKeyRepository.save(any())).thenAnswer(inv -> {
            ApiKeyEntity e = inv.getArgument(0);
            e.setId("k-1");
            return e;
        });

        AdminApiKeyResponse response = apiKeyService.create("t-1",
                new AdminApiKeyRequest("test-key", 120, false, null));

        ArgumentCaptor<ApiKeyEntity> captor = ArgumentCaptor.forClass(ApiKeyEntity.class);
        verify(apiKeyRepository).save(captor.capture());

        assertThat(response.rawKey()).startsWith("ak-");
        assertThat(response.rawKey()).hasSizeGreaterThan(40);
        assertThat(captor.getValue().getKeyHash()).isNotEqualTo(response.rawKey());
        assertThat(captor.getValue().getKeyHash()).hasSize(64); // SHA-256 hex
        assertThat(captor.getValue().getStatus()).isEqualTo("ACTIVE");
        assertThat(captor.getValue().getRateLimitRpm()).isEqualTo(120);
    }

    @Test
    void create_defaultsRateLimitTo60WhenNotProvided() {
        when(tenantRepository.findById("t-1")).thenReturn(Optional.of(tenant));
        when(apiKeyRepository.save(any())).thenAnswer(inv -> {
            ApiKeyEntity e = inv.getArgument(0);
            e.setId("k-1");
            return e;
        });

        apiKeyService.create("t-1", new AdminApiKeyRequest("label", null, false, null));

        ArgumentCaptor<ApiKeyEntity> captor = ArgumentCaptor.forClass(ApiKeyEntity.class);
        verify(apiKeyRepository).save(captor.capture());
        assertThat(captor.getValue().getRateLimitRpm()).isEqualTo(60);
    }

    @Test
    void create_throwsWhenTenantNotFound() {
        when(tenantRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> apiKeyService.create("missing",
                new AdminApiKeyRequest("label", null, false, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void create_rawKeyNotReturnedOnListCall() {
        when(tenantRepository.findById("t-1")).thenReturn(Optional.of(tenant));
        when(apiKeyRepository.save(any())).thenAnswer(inv -> {
            ApiKeyEntity e = inv.getArgument(0);
            e.setId("k-1");
            return e;
        });
        when(tenantRepository.existsById("t-1")).thenReturn(true);
        ApiKeyEntity stored = ApiKeyEntity.builder().id("k-1").tenant(tenant)
                .keyHash("hash").label("label").status("ACTIVE").rateLimitRpm(60)
                .adminKey(false).createdAt(Instant.now()).build();
        when(apiKeyRepository.findByTenantId("t-1")).thenReturn(List.of(stored));

        apiKeyService.create("t-1", new AdminApiKeyRequest("label", null, false, null));
        List<AdminApiKeyResponse> keys = apiKeyService.listForTenant("t-1");

        assertThat(keys.get(0).rawKey()).isNull();
    }

    @Test
    void listForTenant_throwsWhenTenantNotFound() {
        when(tenantRepository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> apiKeyService.listForTenant("missing"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void revoke_setsStatusToRevoked() {
        ApiKeyEntity key = ApiKeyEntity.builder().id("k-1").tenant(tenant)
                .keyHash("hash").label("label").status("ACTIVE")
                .rateLimitRpm(60).adminKey(false).build();
        when(apiKeyRepository.findById("k-1")).thenReturn(Optional.of(key));
        when(apiKeyRepository.save(any())).thenReturn(key);

        apiKeyService.revoke("k-1");

        assertThat(key.getStatus()).isEqualTo("REVOKED");
        verify(apiKeyRepository).save(key);
    }

    @Test
    void revoke_throwsWhenKeyNotFound() {
        when(apiKeyRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> apiKeyService.revoke("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing");
    }
}
