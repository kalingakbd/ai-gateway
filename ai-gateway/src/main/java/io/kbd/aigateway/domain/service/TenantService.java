package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.admin.AdminTenantRequest;
import io.kbd.aigateway.api.dto.admin.AdminTenantResponse;
import io.kbd.aigateway.persistence.entity.TenantEntity;
import io.kbd.aigateway.persistence.repository.TenantJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantJpaRepository tenantRepository;

    public AdminTenantResponse create(AdminTenantRequest request) {
        TenantEntity entity = TenantEntity.builder()
                .name(request.name())
                .status("ACTIVE")
                .build();
        TenantEntity saved = tenantRepository.save(entity);
        log.info("TENANT CREATED id={} name={}", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    public List<AdminTenantResponse> listAll() {
        List<TenantEntity> tenants = tenantRepository.findAll();
        log.debug("LIST TENANTS count={}", tenants.size());
        return tenants.stream().map(this::toResponse).toList();
    }

    private AdminTenantResponse toResponse(TenantEntity e) {
        return new AdminTenantResponse(e.getId(), e.getName(), e.getStatus(), e.getCreatedAt());
    }
}
