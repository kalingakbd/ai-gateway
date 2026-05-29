package io.kbd.aigateway.domain.service;

import io.kbd.aigateway.api.dto.response.ModelListResponse;
import io.kbd.aigateway.persistence.repository.RouteRuleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ModelRegistryService {

    private final RouteRuleJpaRepository routeRuleRepository;

    public ModelListResponse listModels() {
        List<ModelListResponse.ModelData> models = routeRuleRepository.findAll().stream()
                .map(rule -> new ModelListResponse.ModelData(
                        rule.getModelAlias(),
                        "model",
                        rule.getCreatedAt() != null ? rule.getCreatedAt().toEpochMilli() / 1000 : 0L,
                        rule.getProvider(),
                        rule.getModelType()
                ))
                .toList();

        return new ModelListResponse("list", models);
    }
}
