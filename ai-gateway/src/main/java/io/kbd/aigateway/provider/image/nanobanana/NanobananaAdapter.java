package io.kbd.aigateway.provider.image.nanobanana;

import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.Provider;
import io.kbd.aigateway.domain.port.ImageProviderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NanobananaAdapter implements ImageProviderPort {

    @Qualifier("nanobananaWebClient")
    private final WebClient webClient;
    private final NanobananaRequestMapper requestMapper;
    private final NanobananaResponseMapper responseMapper;

    @Override
    public String submit(ImageJob job) {
        log.info("→ Nanobanana POST /v1/images/generate jobId={} model={}", job.getId(), job.getModelAlias());
        Map<String, Object> body = requestMapper.toBody(job);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = (Map<String, Object>) webClient.post()
                    .uri("/v1/images/generate")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            String providerJobId = responseMapper.extractJobId(response);
            log.info("← Nanobanana job accepted jobId={} providerJobId={}", job.getId(), providerJobId);
            return providerJobId;
        } catch (WebClientResponseException e) {
            log.error("← Nanobanana HTTP {} jobId={} — {}", e.getStatusCode().value(), job.getId(), e.getMessage());
            throw e;
        }
    }

    @Override
    public ImageJob fetchResult(ImageJob job) {
        log.info("→ Nanobanana GET /v1/images/jobs/{} (poll jobId={})", job.getProviderJobId(), job.getId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = (Map<String, Object>) webClient.get()
                    .uri("/v1/images/jobs/" + job.getProviderJobId())
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            ImageJob updated = responseMapper.applyResult(job, response);
            log.info("← Nanobanana poll jobId={} status={}", job.getId(), updated.getStatus());
            return updated;
        } catch (WebClientResponseException e) {
            log.error("← Nanobanana poll HTTP {} jobId={} — {}", e.getStatusCode().value(), job.getId(), e.getMessage());
            throw e;
        }
    }

    @Override
    public boolean supportsAsyncPolling() {
        return true;
    }

    @Override
    public Provider provider() {
        return Provider.NANOBANANA;
    }
}
