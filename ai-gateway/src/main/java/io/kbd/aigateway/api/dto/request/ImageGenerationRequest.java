package io.kbd.aigateway.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Async image generation request")
public record ImageGenerationRequest(
        @NotBlank
        @Schema(description = "Model alias to use", example = "nanobanana-v1")
        String model,

        @NotBlank
        @Schema(description = "Text prompt describing the image to generate", example = "A futuristic city at sunset, cinematic lighting")
        String prompt,

        @Schema(description = "Image dimensions", allowableValues = {"256x256", "512x512", "1024x1024", "1792x1024", "1024x1792"}, defaultValue = "1024x1024")
        String size,

        @Schema(description = "Image quality hint", allowableValues = {"standard", "hd"}, defaultValue = "standard")
        String quality,

        @Schema(description = "Image style hint", example = "vivid")
        String style,

        @Schema(description = "Number of images to generate (1–4)", defaultValue = "1")
        Integer n,

        @JsonProperty("webhook_url")
        @Schema(description = "Optional webhook URL to notify on completion instead of polling")
        String webhookUrl
) {}
