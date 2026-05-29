package io.kbd.aigateway.api.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Tenant response")
public record AdminTenantResponse(
        String id,
        String name,
        String status,
        @JsonProperty("created_at") Instant createdAt
) {}
