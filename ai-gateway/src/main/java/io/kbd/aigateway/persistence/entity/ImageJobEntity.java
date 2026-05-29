package io.kbd.aigateway.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "image_jobs", indexes = {
        @Index(name = "idx_image_jobs_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_image_jobs_status", columnList = "status")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ImageJobEntity {

    @Id
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "api_key_id")
    private String apiKeyId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "provider")
    private String provider;

    @Column(name = "model_alias")
    private String modelAlias;

    @Column(name = "provider_job_id")
    private String providerJobId;

    @Column(name = "prompt", columnDefinition = "TEXT")
    private String prompt;

    @Column(name = "params_json", columnDefinition = "TEXT")
    private String paramsJson;

    @Column(name = "image_urls_json", columnDefinition = "TEXT")
    private String imageUrlsJson;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "webhook_url")
    private String webhookUrl;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void onCreate() { this.submittedAt = Instant.now(); }
}
