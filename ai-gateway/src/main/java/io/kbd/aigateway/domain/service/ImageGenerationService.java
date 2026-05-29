package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.request.ImageGenerationRequest;
import io.kbd.aigateway.api.dto.response.ImageJobResponse;
import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ImageJobRepository;
import io.kbd.aigateway.domain.port.ImageProviderPort;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.routing.RoutingStrategy;
import io.kbd.aigateway.routing.model.RouteResolution;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageGenerationService {

    private final List<ImageProviderPort> imageProviders;
    private final ImageJobRepository jobRepository;
    private final RoutingStrategy routingStrategy;

    public ImageJobResponse submit(ImageGenerationRequest request, AuthenticatedClient client) {
        RouteResolution route = routingStrategy.resolve(
                GatewayRequest.builder()
                        .tenantId(client.tenantId())
                        .apiKeyId(client.apiKeyId())
                        .modelAlias(request.model())
                        .build());

        ImageJob job = ImageJob.builder()
                .id(UUID.randomUUID().toString())
                .tenantId(client.tenantId())
                .apiKeyId(client.apiKeyId())
                .provider(route.provider())
                .modelAlias(request.model())
                .prompt(request.prompt())
                .size(request.size() != null ? request.size() : "1024x1024")
                .quality(request.quality() != null ? request.quality() : "standard")
                .style(request.style())
                .n(request.n() != null ? request.n() : 1)
                .webhookUrl(request.webhookUrl())
                .status(ImageJobStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        ImageJob saved = jobRepository.save(job);
        log.info("IMAGE JOB PENDING jobId={} tenant={} provider={} model={}",
                saved.getId(), saved.getTenantId(), saved.getProvider(), saved.getModelAlias());
        dispatchAsync(saved);

        return toResponse(saved, 20);
    }

    public ImageJobResponse getJobStatus(String jobId, AuthenticatedClient client) {
        ImageJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> {
                    log.warn("IMAGE JOB NOT FOUND jobId={} tenant={}", jobId, client.tenantId());
                    return new IllegalArgumentException("Job not found: " + jobId);
                });

        if (!job.getTenantId().equals(client.tenantId())) {
            log.warn("IMAGE JOB ACCESS DENIED jobId={} requestingTenant={} ownerTenant={}",
                    jobId, client.tenantId(), job.getTenantId());
            throw new SecurityException("Access denied to job: " + jobId);
        }

        log.debug("IMAGE JOB STATUS jobId={} status={}", jobId, job.getStatus());
        return toResponse(job, null);
    }

    public void cancel(String jobId, AuthenticatedClient client) {
        ImageJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> {
                    log.warn("IMAGE JOB CANCEL FAILED — not found jobId={} tenant={}", jobId, client.tenantId());
                    return new IllegalArgumentException("Job not found: " + jobId);
                });

        if (!job.getTenantId().equals(client.tenantId())) {
            log.warn("IMAGE JOB CANCEL ACCESS DENIED jobId={} requestingTenant={}", jobId, client.tenantId());
            throw new SecurityException("Access denied to job: " + jobId);
        }

        if (job.getStatus() != ImageJobStatus.PENDING) {
            log.warn("IMAGE JOB CANCEL REJECTED jobId={} status={} — only PENDING jobs can be cancelled",
                    jobId, job.getStatus());
            throw new IllegalStateException("Only PENDING jobs can be cancelled");
        }

        jobRepository.save(job.withStatus(ImageJobStatus.CANCELLED).withUpdatedAt(Instant.now()));
        log.info("IMAGE JOB CANCELLED jobId={} tenant={}", jobId, client.tenantId());
    }

    @Async("imageJobExecutor")
    public void dispatchAsync(ImageJob job) {
        log.info("→ IMAGE DISPATCH jobId={} provider={}", job.getId(), job.getProvider());
        try {
            ImageProviderPort provider = providerFor(job.getProvider());
            ImageJob processing = job.withStatus(ImageJobStatus.PROCESSING).withUpdatedAt(Instant.now());
            jobRepository.save(processing);
            log.info("IMAGE JOB PROCESSING jobId={}", job.getId());

            String providerJobId = provider.submit(processing);
            log.info("← IMAGE PROVIDER ACCEPTED jobId={} providerJobId={}", job.getId(), providerJobId);

            if (provider.supportsAsyncPolling()) {
                jobRepository.save(processing.withProviderJobId(providerJobId));
            }
        } catch (Exception e) {
            log.error("IMAGE JOB FAILED jobId={} — {}", job.getId(), e.getMessage(), e);
            jobRepository.save(job.withStatus(ImageJobStatus.FAILED)
                    .withErrorMessage(e.getMessage())
                    .withUpdatedAt(Instant.now()));
        }
    }

    /** Sweep PROCESSING jobs that have not completed within TTL. */
    @Scheduled(fixedDelayString = "${aigateway.image.reaper-interval-ms:60000}")
    @SchedulerLock(name = "reaperSweep", lockAtMostFor = "55s", lockAtLeastFor = "10s")
    public void reaperSweep() {
        List<ImageJob> stale = jobRepository.findStaleJobs(60);
        if (!stale.isEmpty()) {
            log.info("REAPER sweeping {} stale image job(s)", stale.size());
        }
        for (ImageJob job : stale) {
            try {
                ImageProviderPort provider = providerFor(job.getProvider());
                ImageJob updated = provider.fetchResult(job);
                jobRepository.save(updated);
                log.info("REAPER updated jobId={} status={}", job.getId(), updated.getStatus());
            } catch (Exception e) {
                log.warn("REAPER failed to fetch result for jobId={} — {}", job.getId(), e.getMessage());
            }
        }
    }

    private ImageProviderPort providerFor(Provider provider) {
        return imageProviders.stream()
                .filter(p -> p.provider() == provider)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No image provider registered for: " + provider));
    }

    private ImageJobResponse toResponse(ImageJob job, Integer estimatedSeconds) {
        return new ImageJobResponse(
                job.getId(),
                job.getStatus(),
                job.getImageUrls(),
                estimatedSeconds,
                job.getErrorMessage(),
                job.getProvider() != null ? job.getProvider().name() : null,
                job.getModelAlias(),
                job.getCreatedAt(),
                job.getCompletedAt()
        );
    }
}
