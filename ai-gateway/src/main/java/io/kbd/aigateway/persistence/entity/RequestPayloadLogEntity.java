package io.kbd.aigateway.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "request_payload_logs", indexes = {
        @Index(name = "idx_request_payload_logs_request_log_id", columnList = "request_log_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RequestPayloadLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "request_log_id", nullable = false)
    private String requestLogId;

    @Column(name = "endpoint_type", nullable = false)
    private String endpointType;

    @Column(name = "request_json", columnDefinition = "TEXT")
    private String requestJson;

    @Column(name = "response_json", columnDefinition = "TEXT")
    private String responseJson;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { this.createdAt = Instant.now(); }
}
