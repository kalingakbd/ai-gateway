package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.request.ImageGenerationRequest;
import io.kbd.aigateway.api.dto.response.ImageJobResponse;
import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ImageJobRepository;
import io.kbd.aigateway.domain.port.ImageProviderPort;
import io.kbd.aigateway.routing.RoutingStrategy;
import io.kbd.aigateway.routing.model.RouteResolution;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageGenerationServiceTest {

    @Mock private ImageProviderPort nanobananaProvider;
    @Mock private ImageJobRepository jobRepository;
    @Mock private RoutingStrategy routingStrategy;

    private ImageGenerationService service;

    private final AuthenticatedClient client = new AuthenticatedClient(
            "key-1", "tenant-1", "Test Tenant", false, 60);

    @BeforeEach
    void setUp() {
        lenient().when(nanobananaProvider.provider()).thenReturn(Provider.NANOBANANA);
        service = new ImageGenerationService(List.of(nanobananaProvider), jobRepository, routingStrategy);
    }

    @Test
    void submit_returnsAcceptedJobWithPendingStatus() {
        ImageGenerationRequest request = new ImageGenerationRequest(
                "nanobanana-v1", "A sunset over mountains", "1024x1024", "standard", null, 1, null);

        when(routingStrategy.resolve(any())).thenReturn(new RouteResolution(Provider.NANOBANANA, "nanobanana-v1"));
        when(jobRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ImageJobResponse response = service.submit(request, client);

        assertThat(response).isNotNull();
        assertThat(response.jobId()).isNotBlank();
        assertThat(response.status()).isEqualTo(ImageJobStatus.PENDING);
        assertThat(response.estimatedSeconds()).isEqualTo(20);
    }

    @Test
    void getJobStatus_throwsWhenJobNotFound() {
        when(jobRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getJobStatus("unknown", client))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Job not found");
    }

    @Test
    void getJobStatus_throwsWhenTenantMismatch() {
        ImageJob job = ImageJob.builder()
                .id("img-1").tenantId("other-tenant").status(ImageJobStatus.PROCESSING)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(jobRepository.findById("img-1")).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> service.getJobStatus("img-1", client))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void cancel_throwsWhenJobAlreadyProcessing() {
        ImageJob job = ImageJob.builder()
                .id("img-2").tenantId("tenant-1").status(ImageJobStatus.PROCESSING)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(jobRepository.findById("img-2")).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> service.cancel("img-2", client))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PENDING");
    }

    @Test
    void cancel_successfullyCancelsPendingJob() {
        ImageJob job = ImageJob.builder()
                .id("img-3").tenantId("tenant-1").status(ImageJobStatus.PENDING)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(jobRepository.findById("img-3")).thenReturn(Optional.of(job));
        when(jobRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.cancel("img-3", client);

        verify(jobRepository).save(argThat(j -> j.getStatus() == ImageJobStatus.CANCELLED));
    }

    @Test
    void getJobStatus_returnsCompletedJobWithImageUrls() {
        ImageJob job = ImageJob.builder()
                .id("img-4").tenantId("tenant-1").status(ImageJobStatus.COMPLETED)
                .imageUrls(List.of("https://storage.example.com/img.png"))
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(jobRepository.findById("img-4")).thenReturn(Optional.of(job));

        var response = service.getJobStatus("img-4", client);

        assertThat(response.status()).isEqualTo(ImageJobStatus.COMPLETED);
        assertThat(response.imageUrls()).containsExactly("https://storage.example.com/img.png");
    }

    @Test
    void getJobStatus_returnsFailedJobWithErrorMessage() {
        ImageJob job = ImageJob.builder()
                .id("img-5").tenantId("tenant-1").status(ImageJobStatus.FAILED)
                .errorMessage("Provider timeout")
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(jobRepository.findById("img-5")).thenReturn(Optional.of(job));

        var response = service.getJobStatus("img-5", client);

        assertThat(response.status()).isEqualTo(ImageJobStatus.FAILED);
        assertThat(response.errorMessage()).isEqualTo("Provider timeout");
    }
}
