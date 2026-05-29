package io.kbd.aigateway.api.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Create API key request")
public record AdminApiKeyRequest(
        @Schema(example = "mobile-app-key") String label,
        @JsonProperty("rate_limit_rpm") @Schema(defaultValue = "60") Integer rateLimitRpm,
        @JsonProperty("admin_key") @Schema(defaultValue = "false") Boolean adminKey,
        @JsonProperty("expires_at") @Schema(description = "Omit for no expiry") Instant expiresAt
) {}
