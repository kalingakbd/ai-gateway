package io.kbd.aigateway.persistence.adapter;

import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.persistence.entity.ApiKeyEntity;
import io.kbd.aigateway.persistence.repository.ApiKeyJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ApiKeyRepositoryAdapter implements ApiKeyRepository {

    private final ApiKeyJpaRepository jpaRepository;

    @Override
    public Optional<ApiKeyEntity> findByKeyHash(String keyHash) {
        return jpaRepository.findByKeyHash(keyHash);
    }

    @Override
    public Optional<ApiKeyEntity> findById(String id) {
        return jpaRepository.findById(id);
    }
}
