package io.kbd.aigateway.security.filter;

import io.kbd.aigateway.domain.port.ApiKeyRepository;
import io.kbd.aigateway.persistence.entity.ApiKeyEntity;
import io.kbd.aigateway.persistence.entity.TenantEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyAuthFilterTest {

    @Mock private ApiKeyRepository apiKeyRepository;
    @InjectMocks private ApiKeyAuthFilter filter;

    @BeforeEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void setsAuthenticationWhenValidApiKey() throws Exception {
        TenantEntity tenant = TenantEntity.builder()
                .id("t-1").name("Test Tenant").status("ACTIVE").build();
        ApiKeyEntity key = ApiKeyEntity.builder()
                .id("k-1").tenant(tenant).keyHash("any-hash")
                .status("ACTIVE").adminKey(false).rateLimitRpm(60).build();

        when(apiKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.of(key));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/chat/completions");
        request.addHeader("X-API-Key", "sk-test-key-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
                .isEqualTo("t-1:k-1");
    }

    @Test
    void doesNotSetAuthenticationWhenApiKeyMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/chat/completions");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void doesNotSetAuthenticationWhenApiKeyRevoked() throws Exception {
        TenantEntity tenant = TenantEntity.builder().id("t-1").name("Test").status("ACTIVE").build();
        ApiKeyEntity key = ApiKeyEntity.builder()
                .id("k-1").tenant(tenant).keyHash("hash")
                .status("REVOKED").adminKey(false).build();

        when(apiKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.of(key));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/chat/completions");
        request.addHeader("X-API-Key", "sk-revoked-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
