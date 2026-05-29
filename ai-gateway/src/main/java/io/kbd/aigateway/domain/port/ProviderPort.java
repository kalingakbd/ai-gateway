package io.kbd.aigateway.domain.port;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.domain.model.Provider;
import reactor.core.publisher.Flux;

public interface ProviderPort {

    GatewayResponse chat(GatewayRequest request);

    Flux<GatewayResponse> chatStream(GatewayRequest request);

    GatewayResponse embed(GatewayRequest request);

    Provider provider();
}
