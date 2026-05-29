package io.kbd.aigateway.routing;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.persistence.repository.RouteRuleJpaRepository;
import io.kbd.aigateway.routing.model.RouteResolution;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigDrivenRouter implements RoutingStrategy {

    private final RouteRuleJpaRepository routeRuleRepository;

    @Value("${aigateway.routing.default-text-provider:LITELLM}")
    private String defaultTextProvider;

    @Override
    public RouteResolution resolve(GatewayRequest request) {
        return routeRuleRepository
                .findByModelAliasAndTenantId(request.getModelAlias(), request.getTenantId())
                .map(rule -> {
                    RouteResolution resolution = new RouteResolution(Provider.valueOf(rule.getProvider()), rule.getTargetModel());
                    log.info("ROUTE {} → {}:{} (tenant rule)", request.getModelAlias(), resolution.provider(), resolution.resolvedModel());
                    return resolution;
                })
                .or(() -> routeRuleRepository.findByModelAliasAndTenantIdIsNull(request.getModelAlias())
                        .map(rule -> {
                            RouteResolution resolution = new RouteResolution(Provider.valueOf(rule.getProvider()), rule.getTargetModel());
                            log.info("ROUTE {} → {}:{} (global rule)", request.getModelAlias(), resolution.provider(), resolution.resolvedModel());
                            return resolution;
                        }))
                .orElseGet(() -> {
                    RouteResolution resolution = new RouteResolution(Provider.valueOf(defaultTextProvider), request.getModelAlias());
                    log.info("ROUTE {} → {}:{} (default fallback)", request.getModelAlias(), resolution.provider(), resolution.resolvedModel());
                    return resolution;
                });
    }
}
