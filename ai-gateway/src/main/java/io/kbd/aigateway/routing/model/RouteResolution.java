package io.kbd.aigateway.routing.model;

import io.kbd.aigateway.domain.model.Provider;

public record RouteResolution(
        Provider provider,
        String resolvedModel
) {}
