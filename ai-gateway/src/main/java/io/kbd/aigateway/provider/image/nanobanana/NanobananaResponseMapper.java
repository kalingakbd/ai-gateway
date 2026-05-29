package io.kbd.aigateway.provider.image.nanobanana;

import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class NanobananaResponseMapper {

    public String extractJobId(Map<String, Object> response) {
        if (response == null) throw new IllegalStateException("Null response from Nanobanana on submit");
        // TODO: align with actual Nanobanana API response shape
        Object jobId = response.get("job_id");
        if (jobId == null) jobId = response.get("id");
        if (jobId == null) throw new IllegalStateException("No job ID in Nanobanana response");
        return jobId.toString();
    }

    public ImageJob applyResult(ImageJob job, Map<String, Object> response) {
        if (response == null) return job.withStatus(ImageJobStatus.FAILED).withErrorMessage("Null response from provider");

        // TODO: align with actual Nanobanana API response shape
        String statusStr = response.getOrDefault("status", "PROCESSING").toString().toUpperCase();
        ImageJobStatus status = switch (statusStr) {
            case "COMPLETED", "SUCCEEDED", "SUCCESS" -> ImageJobStatus.COMPLETED;
            case "FAILED", "ERROR" -> ImageJobStatus.FAILED;
            default -> ImageJobStatus.PROCESSING;
        };

        List<String> urls = extractUrls(response);
        String error = status == ImageJobStatus.FAILED ? (String) response.get("error") : null;

        return job.withStatus(status)
                .withImageUrls(urls.isEmpty() ? null : urls)
                .withErrorMessage(error)
                .withUpdatedAt(Instant.now())
                .withCompletedAt(status == ImageJobStatus.COMPLETED ? Instant.now() : null);
    }

    @SuppressWarnings("unchecked")
    private List<String> extractUrls(Map<String, Object> response) {
        Object urls = response.get("image_urls");
        if (urls instanceof List<?> list) {
            return list.stream().map(Object::toString).toList();
        }
        Object url = response.get("image_url");
        return url != null ? List.of(url.toString()) : List.of();
    }
}
