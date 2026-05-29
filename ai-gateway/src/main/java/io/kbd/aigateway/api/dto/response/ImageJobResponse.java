package io.kbd.aigateway.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Image generation job response")
public record ImageJobResponse(
        @JsonProperty("job_id")
        @Schema(description = "Unique job identifier for polling", example = "img_abc123")
        String jobId,

        @Schema(description = "Current job status")
        ImageJobStatus status,

        @JsonProperty("image_urls")
        @Schema(description = "Generated image URLs, populated when status is COMPLETED")
        List<String> imageUrls,

        @JsonProperty("estimated_seconds")
        @Schema(description = "Estimated seconds to completion, populated on submission")
        Integer estimatedSeconds,

        @JsonProperty("error_message")
        @Schema(description = "Error detail, populated when status is FAILED")
        String errorMessage,

        String provider,
        String model,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("completed_at")
        Instant completedAt
) {}
