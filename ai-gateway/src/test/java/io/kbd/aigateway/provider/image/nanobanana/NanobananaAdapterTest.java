package io.kbd.aigateway.provider.image.nanobanana;

import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.model.Provider;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NanobananaAdapterTest {

    private final NanobananaResponseMapper responseMapper = new NanobananaResponseMapper();

    private final ImageJob baseJob = ImageJob.builder()
            .id("job-1").tenantId("t-1").providerJobId("prov-99")
            .status(ImageJobStatus.PROCESSING).provider(Provider.NANOBANANA)
            .createdAt(Instant.now()).updatedAt(Instant.now()).build();

    @Test
    void responseMapper_extractsJobId() {
        Map<String, Object> response = Map.of("job_id", "prov-abc");
        assertThat(responseMapper.extractJobId(response)).isEqualTo("prov-abc");
    }

    @Test
    void responseMapper_fallsBackToIdField() {
        Map<String, Object> response = Map.of("id", "prov-xyz");
        assertThat(responseMapper.extractJobId(response)).isEqualTo("prov-xyz");
    }

    @Test
    void responseMapper_mapsCompletedStatus() {
        Map<String, Object> response = Map.of(
                "status", "COMPLETED",
                "image_urls", java.util.List.of("https://example.com/img.png"));

        ImageJob updated = responseMapper.applyResult(baseJob, response);

        assertThat(updated.getStatus()).isEqualTo(ImageJobStatus.COMPLETED);
        assertThat(updated.getImageUrls()).containsExactly("https://example.com/img.png");
        assertThat(updated.getCompletedAt()).isNotNull();
    }

    @Test
    void responseMapper_mapsFailedStatus() {
        Map<String, Object> response = Map.of("status", "FAILED", "error", "Out of quota");

        ImageJob updated = responseMapper.applyResult(baseJob, response);

        assertThat(updated.getStatus()).isEqualTo(ImageJobStatus.FAILED);
        assertThat(updated.getErrorMessage()).isEqualTo("Out of quota");
    }

    @Test
    void responseMapper_handlesNullResponse() {
        ImageJob updated = responseMapper.applyResult(baseJob, null);
        assertThat(updated.getStatus()).isEqualTo(ImageJobStatus.FAILED);
    }
}
