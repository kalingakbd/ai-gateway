package io.kbd.aigateway.persistence.repository;

import io.kbd.aigateway.persistence.entity.RequestLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestLogJpaRepository extends JpaRepository<RequestLogEntity, String> {}
