package io.kbd.aigateway.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Returned when a request is blocked by content policy (HTTP 422)")
public record ContentPolicyViolationResponse(

        @Schema(example = "422")
        int status,

        @Schema(example = "Content policy violation")
        String title,

        @Schema(example = "Your request was blocked. Reference: GW-A1B2C3D4",
                description = "Human-readable reason. Provide the errorCode to support for investigation.")
        String detail,

        @Schema(example = "GW-A1B2C3D4",
                description = "Opaque reference code. Look up in request_logs.error_code to retrieve full details.")
        String errorCode
) {}
