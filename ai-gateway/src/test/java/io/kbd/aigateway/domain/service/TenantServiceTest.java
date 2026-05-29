package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.admin.AdminTenantRequest;
import io.kbd.aigateway.api.dto.admin.AdminTenantResponse;
import io.kbd.aigateway.persistence.entity.TenantEntity;
import io.kbd.aigateway.persistence.repository.TenantJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock private TenantJpaRepository tenantRepository;
    @InjectMocks private TenantService tenantService;

    @Test
    void create_savesEntityWithActiveStatus() {
        TenantEntity saved = TenantEntity.builder()
                .id("t-1").name("Applova").status("ACTIVE").createdAt(Instant.now()).build();
        when(tenantRepository.save(any())).thenReturn(saved);

        AdminTenantResponse response = tenantService.create(new AdminTenantRequest("Applova"));

        ArgumentCaptor<TenantEntity> captor = ArgumentCaptor.forClass(TenantEntity.class);
        verify(tenantRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("ACTIVE");
        assertThat(captor.getValue().getName()).isEqualTo("Applova");
        assertThat(response.id()).isEqualTo("t-1");
        assertThat(response.status()).isEqualTo("ACTIVE");
    }

    @Test
    void listAll_returnsMappedTenants() {
        TenantEntity t1 = TenantEntity.builder().id("t-1").name("Alpha").status("ACTIVE").createdAt(Instant.now()).build();
        TenantEntity t2 = TenantEntity.builder().id("t-2").name("Beta").status("SUSPENDED").createdAt(Instant.now()).build();
        when(tenantRepository.findAll()).thenReturn(List.of(t1, t2));

        List<AdminTenantResponse> result = tenantService.listAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).name()).isEqualTo("Alpha");
        assertThat(result.get(1).status()).isEqualTo("SUSPENDED");
    }

    @Test
    void listAll_returnsEmptyListWhenNoTenants() {
        when(tenantRepository.findAll()).thenReturn(List.of());
        assertThat(tenantService.listAll()).isEmpty();
    }
}
