package io.kbd.aigateway.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.api.dto.request.ImageGenerationRequest;
import io.kbd.aigateway.api.dto.response.ImageJobResponse;
import io.kbd.aigateway.config.SecurityConfig;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.domain.service.ImageGenerationService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ImageController.class)
@Import(SecurityConfig.class)
class ImageControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ImageGenerationService imageGenerationService;
    @MockBean ApiKeyRepository apiKeyRepository;

    private final AuthenticatedClient mockClient = new AuthenticatedClient(
            "key-1", "tenant-1", "Test", false, 60);

    @Test
    void generate_returns202WithJobId() throws Exception {
        ImageGenerationRequest request = new ImageGenerationRequest(
                "nanobanana-v1", "A sunset", "1024x1024", "standard", null, 1, null);

        ImageJobResponse jobResponse = new ImageJobResponse(
                "img-abc123", ImageJobStatus.PENDING, null, 20,
                null, "NANOBANANA", "nanobanana-v1", Instant.now(), null);

        when(imageGenerationService.submit(any(), any())).thenReturn(jobResponse);

        mockMvc.perform(post("/v1/images/generations")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.job_id").value("img-abc123"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.estimated_seconds").value(20));
    }

    @Test
    void generate_returns400WhenPromptMissing() throws Exception {
        ImageGenerationRequest request = new ImageGenerationRequest(
                "nanobanana-v1", "", null, null, null, null, null);

        mockMvc.perform(post("/v1/images/generations")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getJobStatus_returns200WithCurrentStatus() throws Exception {
        ImageJobResponse jobResponse = new ImageJobResponse(
                "img-abc123", ImageJobStatus.COMPLETED,
                java.util.List.of("https://storage.example.com/img-abc123.png"),
                null, null, "NANOBANANA", "nanobanana-v1", Instant.now(), Instant.now());

        when(imageGenerationService.getJobStatus(any(), any())).thenReturn(jobResponse);

        mockMvc.perform(get("/v1/images/jobs/img-abc123")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.image_urls[0]").exists());
    }

    @Test
    void cancelJob_returns204() throws Exception {
        mockMvc.perform(delete("/v1/images/jobs/img-abc123")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient)))
                .andExpect(status().isNoContent());
    }
}
