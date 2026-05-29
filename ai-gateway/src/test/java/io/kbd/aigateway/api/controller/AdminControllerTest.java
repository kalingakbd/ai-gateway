package io.kbd.aigateway.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.api.dto.admin.AdminApiKeyRequest;
import io.kbd.aigateway.api.dto.admin.AdminApiKeyResponse;
import io.kbd.aigateway.api.dto.admin.AdminTenantRequest;
import io.kbd.aigateway.api.dto.admin.AdminTenantResponse;
import io.kbd.aigateway.config.SecurityConfig;
import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.domain.service.ApiKeyService;
import io.kbd.aigateway.domain.service.TenantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "aigateway.security.master-key=test-master-key")
class AdminControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean TenantService tenantService;
    @MockBean ApiKeyService apiKeyService;
    @MockBean ApiKeyRepository apiKeyRepository;

    private static final String MASTER_KEY = "test-master-key";

    @Test
    void createTenant_returns201WithMasterKey() throws Exception {
        AdminTenantResponse response = new AdminTenantResponse("t-1", "Acme", "ACTIVE", Instant.now());
        when(tenantService.create(any())).thenReturn(response);

        mockMvc.perform(post("/admin/tenants")
                        .header("X-Master-Key", MASTER_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminTenantRequest("Acme"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("t-1"))
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createTenant_returns401WithoutMasterKey() throws Exception {
        mockMvc.perform(post("/admin/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminTenantRequest("Acme"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createTenant_returns400WhenNameBlank() throws Exception {
        mockMvc.perform(post("/admin/tenants")
                        .header("X-Master-Key", MASTER_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminTenantRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listTenants_returns200WithMasterKey() throws Exception {
        when(tenantService.listAll()).thenReturn(List.of(
                new AdminTenantResponse("t-1", "Acme", "ACTIVE", Instant.now())));

        mockMvc.perform(get("/admin/tenants")
                        .header("X-Master-Key", MASTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("t-1"));
    }

    @Test
    void createApiKey_returns201WithMasterKey() throws Exception {
        AdminApiKeyResponse response = new AdminApiKeyResponse(
                "k-1", "t-1", "test-key", "ACTIVE", 60, false, null, Instant.now(), "ak-rawraw");
        when(apiKeyService.create(eq("t-1"), any())).thenReturn(response);

        mockMvc.perform(post("/admin/tenants/t-1/api-keys")
                        .header("X-Master-Key", MASTER_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AdminApiKeyRequest("test-key", 60, false, null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("k-1"))
                .andExpect(jsonPath("$.raw_key").value("ak-rawraw"));
    }

    @Test
    void revokeApiKey_returns204WithMasterKey() throws Exception {
        mockMvc.perform(delete("/admin/api-keys/k-1")
                        .header("X-Master-Key", MASTER_KEY))
                .andExpect(status().isNoContent());

        verify(apiKeyService).revoke("k-1");
    }

    @Test
    void revokeApiKey_returns401WithWrongMasterKey() throws Exception {
        mockMvc.perform(delete("/admin/api-keys/k-1")
                        .header("X-Master-Key", "wrong-key"))
                .andExpect(status().isUnauthorized());
    }
}
