package io.kbd.aigateway.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

public class SecurityBlockException extends ResponseStatusException {

    private final String blockReason;
    private final String errorCode;

    public SecurityBlockException(String blockReason) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "Content policy violation");
        this.blockReason = blockReason;
        this.errorCode = "GW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public String getBlockReason() {
        return blockReason;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
