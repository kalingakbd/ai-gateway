package io.kbd.aigateway.domain.model;

import lombok.Builder;
import lombok.Value;
import lombok.With;

import java.time.Instant;
import java.util.List;

@Value
@Builder
@With
public class ImageJob {
    String id;
    String tenantId;
    String apiKeyId;
    Provider provider;
    String modelAlias;
    String prompt;
    String size;
    String quality;
    String style;
    Integer n;
    String webhookUrl;

    ImageJobStatus status;
    String providerJobId;
    List<String> imageUrls;
    String errorMessage;

    Instant createdAt;
    Instant updatedAt;
    Instant completedAt;
}
