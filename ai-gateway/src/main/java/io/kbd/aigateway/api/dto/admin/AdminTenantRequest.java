package io.kbd.aigateway.api.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Create tenant request")
public record AdminTenantRequest(
        @NotBlank
        @Schema(example = "Applova Mobile") String name
) {}
