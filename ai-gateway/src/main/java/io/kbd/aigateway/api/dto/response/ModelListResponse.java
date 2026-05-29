package io.kbd.aigateway.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "List of available models (OpenAI-compatible)")
public record ModelListResponse(
        String object,
        List<ModelData> data
) {
    public record ModelData(
            String id,
            String object,
            Long created,
            @Schema(description = "Provider owning this model alias") String ownedBy,
            @Schema(description = "Capability: text, image") String type
    ) {}
}
