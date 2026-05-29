package io.kbd.aigateway.routing;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.persistence.entity.RouteRuleEntity;
import io.kbd.aigateway.persistence.repository.RouteRuleJpaRepository;
import io.kbd.aigateway.routing.model.RouteResolution;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfigDrivenRouterTest {

    @Mock private RouteRuleJpaRepository routeRuleRepository;
    @InjectMocks private ConfigDrivenRouter router;

    private final GatewayRequest request = GatewayRequest.builder()
            .tenantId("t-1").apiKeyId("k-1").modelAlias("gpt-4o").build();

    @Test
    void resolve_usesTenantSpecificRuleWhenPresent() {
        RouteRuleEntity tenantRule = RouteRuleEntity.builder()
                .modelAlias("gpt-4o").provider("LITELLM").targetModel("gpt-4o-tenant-ft").build();
        when(routeRuleRepository.findByModelAliasAndTenantId("gpt-4o", "t-1"))
                .thenReturn(Optional.of(tenantRule));

        RouteResolution resolution = router.resolve(request);

        assertThat(resolution.provider()).isEqualTo(Provider.LITELLM);
        assertThat(resolution.resolvedModel()).isEqualTo("gpt-4o-tenant-ft");
    }

    @Test
    void resolve_fallsBackToGlobalRuleWhenNoTenantRule() {
        RouteRuleEntity globalRule = RouteRuleEntity.builder()
                .modelAlias("gpt-4o").provider("LITELLM").targetModel("gpt-4o-2024-08-06").build();
        when(routeRuleRepository.findByModelAliasAndTenantId("gpt-4o", "t-1"))
                .thenReturn(Optional.empty());
        when(routeRuleRepository.findByModelAliasAndTenantIdIsNull("gpt-4o"))
                .thenReturn(Optional.of(globalRule));

        RouteResolution resolution = router.resolve(request);

        assertThat(resolution.provider()).isEqualTo(Provider.LITELLM);
        assertThat(resolution.resolvedModel()).isEqualTo("gpt-4o-2024-08-06");
    }

    @Test
    void resolve_usesDefaultProviderWhenNoRuleMatches() {
        ReflectionTestUtils.setField(router, "defaultTextProvider", "LITELLM");
        when(routeRuleRepository.findByModelAliasAndTenantId("gpt-4o", "t-1"))
                .thenReturn(Optional.empty());
        when(routeRuleRepository.findByModelAliasAndTenantIdIsNull("gpt-4o"))
                .thenReturn(Optional.empty());

        RouteResolution resolution = router.resolve(request);

        assertThat(resolution.provider()).isEqualTo(Provider.LITELLM);
        assertThat(resolution.resolvedModel()).isEqualTo("gpt-4o");
    }

    @Test
    void resolve_tenantRuleTakesPriorityOverGlobalRule() {
        RouteRuleEntity tenantRule = RouteRuleEntity.builder()
                .modelAlias("gpt-4o").provider("LITELLM").targetModel("tenant-model").build();
        RouteRuleEntity globalRule = RouteRuleEntity.builder()
                .modelAlias("gpt-4o").provider("LITELLM").targetModel("global-model").build();
        when(routeRuleRepository.findByModelAliasAndTenantId("gpt-4o", "t-1"))
                .thenReturn(Optional.of(tenantRule));

        RouteResolution resolution = router.resolve(request);

        assertThat(resolution.resolvedModel()).isEqualTo("tenant-model");
    }
}
