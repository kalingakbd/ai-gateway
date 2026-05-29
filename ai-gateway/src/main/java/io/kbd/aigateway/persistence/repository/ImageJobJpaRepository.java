package io.kbd.aigateway.persistence.repository;

import io.kbd.aigateway.persistence.entity.ImageJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ImageJobJpaRepository extends JpaRepository<ImageJobEntity, String> {

    List<ImageJobEntity> findByStatus(String status);

    @Query("SELECT j FROM ImageJobEntity j WHERE j.status = 'PROCESSING' AND j.submittedAt < :cutoff")
    List<ImageJobEntity> findStaleProcessingJobs(@Param("cutoff") Instant cutoff);
}
