package io.kbd.aigateway.persistence.repository;

import io.kbd.aigateway.persistence.entity.RequestPayloadLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestPayloadLogJpaRepository extends JpaRepository<RequestPayloadLogEntity, String> {
}
