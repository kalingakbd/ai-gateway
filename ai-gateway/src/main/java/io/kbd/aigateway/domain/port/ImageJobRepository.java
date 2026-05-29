package io.kbd.aigateway.domain.port;

import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;

import java.util.List;
import java.util.Optional;

public interface ImageJobRepository {

    ImageJob save(ImageJob job);

    Optional<ImageJob> findById(String jobId);

    List<ImageJob> findByStatus(ImageJobStatus status);

    List<ImageJob> findStaleJobs(long olderThanMinutes);
}
