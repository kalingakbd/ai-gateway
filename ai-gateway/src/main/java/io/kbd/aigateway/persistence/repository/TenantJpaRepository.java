package io.kbd.aigateway.persistence.repository;

import io.kbd.aigateway.persistence.entity.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantJpaRepository extends JpaRepository<TenantEntity, String> {}
