package io.kbd.aigateway.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.api.dto.request.ChatRequest;
import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.api.dto.response.ChatResponse;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
@Import(SecurityConfig.class)
class ChatControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ChatService chatService;
    @MockBean ApiKeyRepository apiKeyRepository;

    private final AuthenticatedClient mockClient = new AuthenticatedClient(
            "key-1", "tenant-1", "Test", false, 60);

    @Test
    void completions_returns200WithValidRequest() throws Exception {
        ChatRequest request = new ChatRequest("gpt-4o",
                List.of(new Message("user", "Hello")), false, null, null, null);

        ChatResponse fakeResponse = new ChatResponse("id-1", "chat.completion",
                System.currentTimeMillis() / 1000, "gpt-4o",
                List.of(new ChatResponse.Choice(0, "stop",
                        new ChatResponse.ResponseMessage("assistant", "Hello back!"))),
                new ChatResponse.Usage(10, 5, 15));

        when(chatService.chat(any(), any())).thenReturn(fakeResponse);

        mockMvc.perform(post("/v1/chat/completions")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.choices[0].message.content").value("Hello back!"));
    }

    @Test
    void completions_returns400WhenMessagesEmpty() throws Exception {
        ChatRequest request = new ChatRequest("gpt-4o", List.of(), false, null, null, null);

        mockMvc.perform(post("/v1/chat/completions")
                        .with(SecurityMockMvcRequestPostProcessors.user(mockClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void completions_returns401WhenUnauthenticated() throws Exception {
        ChatRequest request = new ChatRequest("gpt-4o",
                List.of(new Message("user", "Hello")), false, null, null, null);

        mockMvc.perform(post("/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}
