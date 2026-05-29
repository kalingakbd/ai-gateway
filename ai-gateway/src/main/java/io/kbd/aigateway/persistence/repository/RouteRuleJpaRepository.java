package io.kbd.aigateway.persistence.repository;

import io.kbd.aigateway.persistence.entity.RouteRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RouteRuleJpaRepository extends JpaRepository<RouteRuleEntity, String> {

    Optional<RouteRuleEntity> findByModelAliasAndTenantId(String modelAlias, String tenantId);

    Optional<RouteRuleEntity> findByModelAliasAndTenantIdIsNull(String modelAlias);
}
