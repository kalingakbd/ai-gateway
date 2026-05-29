package io.kbd.aigateway.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.api.dto.request.EmbeddingRequest;
import io.kbd.aigateway.config.SecurityConfig;
import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.domain.service.ChatService;
import io.kbd.aigateway.security.model.AuthenticatedClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmbeddingController.class)
@Import(SecurityConfig.class)
class EmbeddingControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ChatService chatService;
    @MockBean ApiKeyRepository apiKeyRepository;

    private final AuthenticatedClient mockClient = new AuthenticatedClient(
            "key-1", "tenant-1", "Test", false, 60);

    @Test
    void embed_returns401WhenUnauthenticated() throws Exception {
        mockMvc.perform(post("/v1/embeddings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new EmbeddingRequest("text-embedding-3-small", "hello world"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void embed_returns400WhenModelBlank() throws Exception {
        mockMvc.perform(post("/v1/embeddings")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new EmbeddingRequest("", "hello world"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void embed_returns400WhenInputNull() throws Exception {
        mockMvc.perform(post("/v1/embeddings")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"model\":\"text-embedding-3-small\"}"))
                .andExpect(status().isBadRequest());
    }
}
