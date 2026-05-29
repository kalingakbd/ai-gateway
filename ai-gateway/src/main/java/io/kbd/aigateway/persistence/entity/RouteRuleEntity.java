package io.kbd.aigateway.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "route_rules")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RouteRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "tenant_id")
    private String tenantId;

    @Column(name = "model_alias", nullable = false)
    private String modelAlias;

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "target_model", nullable = false)
    private String targetModel;

    @Column(name = "model_type", nullable = false)
    private String modelType;

    @Column(name = "priority")
    private Integer priority;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { this.createdAt = Instant.now(); }
}
