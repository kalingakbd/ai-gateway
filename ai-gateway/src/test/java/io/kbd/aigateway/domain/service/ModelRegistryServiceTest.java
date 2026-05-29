package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.response.ModelListResponse;
import io.kbd.aigateway.persistence.entity.RouteRuleEntity;
import io.kbd.aigateway.persistence.repository.RouteRuleJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModelRegistryServiceTest {

    @Mock private RouteRuleJpaRepository routeRuleRepository;
    @InjectMocks private ModelRegistryService modelRegistryService;

    @Test
    void listModels_mapsRouteRulesToModelData() {
        RouteRuleEntity rule = RouteRuleEntity.builder()
                .id("r-1").modelAlias("gpt-4o").provider("LITELLM")
                .targetModel("gpt-4o-2024-08-06").modelType("text")
                .createdAt(Instant.now()).build();
        when(routeRuleRepository.findAll()).thenReturn(List.of(rule));

        ModelListResponse response = modelRegistryService.listModels();

        assertThat(response.object()).isEqualTo("list");
        assertThat(response.data()).hasSize(1);
        assertThat(response.data().get(0).id()).isEqualTo("gpt-4o");
        assertThat(response.data().get(0).ownedBy()).isEqualTo("LITELLM");
        assertThat(response.data().get(0).type()).isEqualTo("text");
        assertThat(response.data().get(0).object()).isEqualTo("model");
    }

    @Test
    void listModels_returnsEmptyDataWhenNoRules() {
        when(routeRuleRepository.findAll()).thenReturn(List.of());

        ModelListResponse response = modelRegistryService.listModels();

        assertThat(response.object()).isEqualTo("list");
        assertThat(response.data()).isEmpty();
    }

    @Test
    void listModels_handlesNullCreatedAt() {
        RouteRuleEntity rule = RouteRuleEntity.builder()
                .id("r-1").modelAlias("gpt-4o").provider("LITELLM")
                .targetModel("gpt-4o").modelType("text")
                .createdAt(null).build();
        when(routeRuleRepository.findAll()).thenReturn(List.of(rule));

        ModelListResponse response = modelRegistryService.listModels();

        assertThat(response.data().get(0).created()).isEqualTo(0L);
    }
}
