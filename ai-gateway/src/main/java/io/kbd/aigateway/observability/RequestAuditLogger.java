package io.kbd.aigateway.observability;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kbd.aigateway.config.ObservabilityProperties;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.domain.model.GatewayResponse;
import io.kbd.aigateway.persistence.entity.RequestLogEntity;
import io.kbd.aigateway.persistence.entity.RequestPayloadLogEntity;
import io.kbd.aigateway.persistence.repository.RequestLogJpaRepository;
import io.kbd.aigateway.persistence.repository.RequestPayloadLogJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RequestAuditLogger {

    private final RequestLogJpaRepository requestLogRepository;
    private final RequestPayloadLogJpaRepository payloadLogRepository;
    private final ObservabilityProperties observabilityProperties;
    private final ObjectMapper objectMapper;

    @Async("providerCallExecutor")
    public void log(GatewayRequest request, GatewayResponse response, String endpointType) {
        try {
            RequestLogEntity entity = new RequestLogEntity();
            entity.setTenantId(request.getTenantId());
            entity.setApiKeyId(request.getApiKeyId());
            entity.setModelAlias(request.getModelAlias());
            entity.setResolvedModel(response.getResolvedModel());
            entity.setProvider(response.getProvider() != null ? response.getProvider().name() : null);
            entity.setPromptTokens(response.getPromptTokens());
            entity.setCompletionTokens(response.getCompletionTokens());
            entity.setLatencyMs(response.getLatencyMs());
            entity.setStatus("SUCCESS");
            entity.setCreatedAt(Instant.now());
            requestLogRepository.save(entity);

            if (observabilityProperties.isPayloadLog()) {
                savePayload(entity.getId(), endpointType, request, response, null);
            }
        } catch (Exception e) {
            log.warn("Failed to persist audit log: {}", e.getMessage());
        }
    }

    @Async("providerCallExecutor")
    public void logBlocked(GatewayRequest request, String blockReason, String errorCode, String endpointType) {
        try {
            RequestLogEntity entity = new RequestLogEntity();
            entity.setTenantId(request.getTenantId());
            entity.setApiKeyId(request.getApiKeyId());
            entity.setModelAlias(request.getModelAlias());
            entity.setStatus("BLOCKED");
            entity.setBlockReason(blockReason);
            entity.setErrorCode(errorCode);
            entity.setCreatedAt(Instant.now());
            requestLogRepository.save(entity);
            log.info("AUDIT BLOCKED tenant={} reason={} errorCode={}", request.getTenantId(), blockReason, errorCode);
        } catch (Exception e) {
            log.warn("Failed to persist block audit log: {}", e.getMessage());
        }
    }

    @Async("providerCallExecutor")
    public void logError(GatewayRequest request, String errorMessage, String endpointType) {
        try {
            RequestLogEntity entity = new RequestLogEntity();
            entity.setTenantId(request.getTenantId());
            entity.setApiKeyId(request.getApiKeyId());
            entity.setModelAlias(request.getModelAlias());
            entity.setStatus("ERROR");
            entity.setCreatedAt(Instant.now());
            requestLogRepository.save(entity);

            if (observabilityProperties.isPayloadLog()) {
                savePayload(entity.getId(), endpointType, request, null, errorMessage);
            }
        } catch (Exception e) {
            log.warn("Failed to persist error audit log: {}", e.getMessage());
        }
    }

    private void savePayload(String requestLogId, String endpointType,
                             GatewayRequest request, GatewayResponse response, String errorMessage) {
        try {
            String requestJson = serializeRequest(request);
            String responseJson = response != null ? serializeResponse(response) : null;

            RequestPayloadLogEntity payload = RequestPayloadLogEntity.builder()
                    .requestLogId(requestLogId)
                    .endpointType(endpointType)
                    .requestJson(requestJson)
                    .responseJson(responseJson)
                    .errorMessage(errorMessage)
                    .build();
            payloadLogRepository.save(payload);
        } catch (Exception e) {
            log.warn("Failed to persist payload log: {}", e.getMessage());
        }
    }

    private String serializeRequest(GatewayRequest request) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("model", request.getModelAlias());
        map.put("messages", request.getMessages());
        map.put("stream", request.getStream());
        map.put("max_tokens", request.getMaxTokens());
        map.put("temperature", request.getTemperature());
        map.put("top_p", request.getTopP());
        return objectMapper.writeValueAsString(map);
    }

    private String serializeResponse(GatewayResponse response) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", response.getId());
        map.put("resolved_model", response.getResolvedModel());
        map.put("provider", response.getProvider() != null ? response.getProvider().name() : null);
        map.put("content", response.getContent());
        map.put("finish_reason", response.getFinishReason());
        map.put("usage", Map.of(
                "prompt_tokens", response.getPromptTokens() != null ? response.getPromptTokens() : 0,
                "completion_tokens", response.getCompletionTokens() != null ? response.getCompletionTokens() : 0
        ));
        return objectMapper.writeValueAsString(map);
    }
}
