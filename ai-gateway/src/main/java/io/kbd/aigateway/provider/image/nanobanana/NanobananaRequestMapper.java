package io.kbd.aigateway.provider.image.nanobanana;

import io.kbd.aigateway.domain.model.ImageJob;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class NanobananaRequestMapper {

    public Map<String, Object> toBody(ImageJob job) {
        Map<String, Object> body = new HashMap<>();
        body.put("prompt", job.getPrompt());
        body.put("model", job.getModelAlias());
        if (job.getSize() != null) body.put("size", job.getSize());
        if (job.getQuality() != null) body.put("quality", job.getQuality());
        if (job.getStyle() != null) body.put("style", job.getStyle());
        if (job.getN() != null) body.put("n", job.getN());
        // TODO: map nanobanana-specific fields once API contract is known
        return body;
    }
}
