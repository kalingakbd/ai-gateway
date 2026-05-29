package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.request.ImageGenerationRequest;
import io.kbd.aigateway.api.dto.response.ImageJobResponse;
import io.kbd.aigateway.domain.service.ImageGenerationService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "Images", description = "Async image generation with polling")
@RestController
@RequestMapping("/v1/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageGenerationService imageGenerationService;

    @Operation(
            summary = "Submit image generation job",
            description = "Submits an async image generation job. Returns 202 with a job_id immediately. Poll /v1/images/jobs/{jobId} for status."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Job accepted — poll for completion"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @PostMapping("/generations")
    public ResponseEntity<ImageJobResponse> generate(
            @Valid @RequestBody ImageGenerationRequest request,
            @AuthenticationPrincipal AuthenticatedClient client) {

        log.info("IMAGE SUBMIT tenant={} model={} size={}", client.tenantId(), request.model(), request.size());
        ImageJobResponse response = imageGenerationService.submit(request, client);
        log.info("IMAGE JOB ACCEPTED jobId={} tenant={}", response.jobId(), client.tenantId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @Operation(
            summary = "Poll image job status",
            description = "Returns current job status. When status=COMPLETED, image_urls are populated. Recommended polling interval: every 3–5 seconds."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Job status"),
            @ApiResponse(responseCode = "404", description = "Job not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/jobs/{jobId}")
    public ResponseEntity<ImageJobResponse> getJobStatus(
            @Parameter(description = "Job ID returned from POST /v1/images/generations")
            @PathVariable String jobId,
            @AuthenticationPrincipal AuthenticatedClient client) {

        ImageJobResponse response = imageGenerationService.getJobStatus(jobId, client);
        log.info("IMAGE JOB STATUS jobId={} status={}", jobId, response.status());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Cancel a pending image job",
            description = "Cancels a job that has not yet started processing. Returns 204 on success."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Job cancelled"),
            @ApiResponse(responseCode = "409", description = "Job is already processing or completed"),
            @ApiResponse(responseCode = "404", description = "Job not found")
    })
    @DeleteMapping("/jobs/{jobId}")
    public ResponseEntity<Void> cancelJob(
            @PathVariable String jobId,
            @AuthenticationPrincipal AuthenticatedClient client) {

        log.info("IMAGE JOB CANCEL jobId={} tenant={}", jobId, client.tenantId());
        imageGenerationService.cancel(jobId, client);
        return ResponseEntity.noContent().build();
    }
}
