package io.kbd.aigateway.domain.port;

import io.kbd.aigateway.persistence.entity.ApiKeyEntity;

import java.util.Optional;

public interface ApiKeyRepository {

    Optional<ApiKeyEntity> findByKeyHash(String keyHash);

    Optional<ApiKeyEntity> findById(String id);
}
