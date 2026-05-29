package io.kbd.aigateway.security.scanner;

import io.kbd.aigateway.api.dto.request.Message;

import java.util.List;

public record ScanRequest(
        String tenantId,
        List<Message> messages
) {}
