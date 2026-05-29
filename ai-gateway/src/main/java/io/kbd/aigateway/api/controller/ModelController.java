package io.kbd.aigateway.api.controller;

import io.kbd.aigateway.api.dto.response.ModelListResponse;
import io.kbd.aigateway.domain.service.ModelRegistryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Models", description = "Model catalogue endpoint")
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ModelController {

    private final ModelRegistryService modelRegistryService;

    @Operation(summary = "List available models", description = "Returns all model aliases configured in the gateway.")
    @GetMapping("/models")
    public ResponseEntity<ModelListResponse> listModels() {
        return ResponseEntity.ok(modelRegistryService.listModels());
    }
}
