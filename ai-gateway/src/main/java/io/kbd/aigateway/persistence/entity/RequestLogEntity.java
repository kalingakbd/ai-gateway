package io.kbd.aigateway.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "request_logs", indexes = {
        @Index(name = "idx_request_logs_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_request_logs_created_at", columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RequestLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "api_key_id")
    private String apiKeyId;

    @Column(name = "model_alias")
    private String modelAlias;

    @Column(name = "resolved_model")
    private String resolvedModel;

    @Column(name = "provider")
    private String provider;

    @Column(name = "prompt_tokens")
    private Integer promptTokens;

    @Column(name = "completion_tokens")
    private Integer completionTokens;

    @Column(name = "latency_ms")
    private Long latencyMs;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "block_reason")
    private String blockReason;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { this.createdAt = Instant.now(); }
}
