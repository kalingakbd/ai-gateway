package io.kbd.aigateway.persistence.adapter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ImageJobRepository;
import io.kbd.aigateway.persistence.entity.ImageJobEntity;
import io.kbd.aigateway.persistence.repository.ImageJobJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ImageJobRepositoryAdapter implements ImageJobRepository {

    private final ImageJobJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    @Override
    public ImageJob save(ImageJob job) {
        ImageJobEntity entity = toEntity(job);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<ImageJob> findById(String jobId) {
        return jpaRepository.findById(jobId).map(this::toDomain);
    }

    @Override
    public List<ImageJob> findByStatus(ImageJobStatus status) {
        return jpaRepository.findByStatus(status.name()).stream().map(this::toDomain).toList();
    }

    @Override
    public List<ImageJob> findStaleJobs(long olderThanMinutes) {
        Instant cutoff = Instant.now().minusSeconds(olderThanMinutes * 60);
        return jpaRepository.findStaleProcessingJobs(cutoff).stream().map(this::toDomain).toList();
    }

    @SneakyThrows
    private ImageJobEntity toEntity(ImageJob job) {
        ImageJobEntity e = new ImageJobEntity();
        e.setId(job.getId());
        e.setTenantId(job.getTenantId());
        e.setApiKeyId(job.getApiKeyId());
        e.setStatus(job.getStatus().name());
        e.setProvider(job.getProvider() != null ? job.getProvider().name() : null);
        e.setModelAlias(job.getModelAlias());
        e.setProviderJobId(job.getProviderJobId());
        e.setPrompt(job.getPrompt());
        e.setImageUrlsJson(job.getImageUrls() != null ? objectMapper.writeValueAsString(job.getImageUrls()) : null);
        e.setErrorMessage(job.getErrorMessage());
        e.setWebhookUrl(job.getWebhookUrl());
        e.setUpdatedAt(job.getUpdatedAt());
        e.setCompletedAt(job.getCompletedAt());
        return e;
    }

    @SneakyThrows
    private ImageJob toDomain(ImageJobEntity e) {
        List<String> urls = e.getImageUrlsJson() != null
                ? objectMapper.readValue(e.getImageUrlsJson(), new TypeReference<>() {})
                : null;
        return ImageJob.builder()
                .id(e.getId())
                .tenantId(e.getTenantId())
                .apiKeyId(e.getApiKeyId())
                .status(ImageJobStatus.valueOf(e.getStatus()))
                .provider(e.getProvider() != null ? Provider.valueOf(e.getProvider()) : null)
                .modelAlias(e.getModelAlias())
                .providerJobId(e.getProviderJobId())
                .prompt(e.getPrompt())
                .imageUrls(urls)
                .errorMessage(e.getErrorMessage())
                .webhookUrl(e.getWebhookUrl())
                .createdAt(e.getSubmittedAt())
                .updatedAt(e.getUpdatedAt())
                .completedAt(e.getCompletedAt())
                .build();
    }
}
