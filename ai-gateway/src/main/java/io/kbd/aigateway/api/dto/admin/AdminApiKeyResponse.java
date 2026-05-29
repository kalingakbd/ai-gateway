package io.kbd.aigateway.api.dto.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "API key response")
public record AdminApiKeyResponse(
        String id,
        @JsonProperty("tenant_id") String tenantId,
        String label,
        String status,
        @JsonProperty("rate_limit_rpm") Integer rateLimitRpm,
        @JsonProperty("admin_key") Boolean adminKey,
        @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("created_at") Instant createdAt,

        @Schema(description = "Raw key value — only returned on creation, never again. Store it securely.")
        @JsonProperty("raw_key") String rawKey
) {}
