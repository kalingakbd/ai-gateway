package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.response.ModelListResponse;
import io.kbd.aigateway.config.SecurityConfig;
import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.domain.service.ModelRegistryService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ModelController.class)
@Import(SecurityConfig.class)
class ModelControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean ModelRegistryService modelRegistryService;
    @MockBean ApiKeyRepository apiKeyRepository;

    private final AuthenticatedClient mockClient = new AuthenticatedClient(
            "key-1", "tenant-1", "Test", false, 60);

    @Test
    void listModels_returns200WithModelList() throws Exception {
        when(modelRegistryService.listModels()).thenReturn(new ModelListResponse("list", List.of(
                new ModelListResponse.ModelData("gpt-4o", "model", 1700000000L, "LITELLM", "text"),
                new ModelListResponse.ModelData("nanobanana-v1", "model", 1700000000L, "NANOBANANA", "image")
        )));

        mockMvc.perform(get("/v1/models")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.object").value("list"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].id").value("gpt-4o"))
                .andExpect(jsonPath("$.data[1].id").value("nanobanana-v1"));
    }

    @Test
    void listModels_returns401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/v1/models"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listModels_returnsEmptyListWhenNoModels() throws Exception {
        when(modelRegistryService.listModels()).thenReturn(new ModelListResponse("list", List.of()));

        mockMvc.perform(get("/v1/models")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
