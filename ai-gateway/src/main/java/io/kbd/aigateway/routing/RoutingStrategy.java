package io.kbd.aigateway.routing;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.routing.model.RouteResolution;

public interface RoutingStrategy {

    RouteResolution resolve(GatewayRequest request);
}
