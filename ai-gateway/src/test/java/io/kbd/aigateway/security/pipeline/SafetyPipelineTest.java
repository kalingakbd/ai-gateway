package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.api.dto.request.Message;
import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.model.SafetyResult;
import io.kbd.aigateway.security.model.SafetyViolation;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SafetyPipelineTest {

    private GatewayRequest makeRequest(String content) {
        return GatewayRequest.builder()
                .tenantId("t-1").apiKeyId("k-1").modelAlias("gpt-4o")
                .messages(List.of(new Message("user", content))).build();
    }

    @Test
    void checkInput_passesWhenAllChecksPass() {
        SafetyCheck alwaysPass = new SafetyCheck() {
            public SafetyResult check(GatewayRequest r) { return SafetyResult.ok(); }
            public boolean isEnabled() { return true; }
            public int order() { return 1; }
        };

        SafetyPipeline pipeline = new SafetyPipeline(List.of(alwaysPass));
        assertThatCode(() -> pipeline.checkInput(makeRequest("safe content"))).doesNotThrowAnyException();
    }

    @Test
    void checkInput_throwsWhenCheckFails() {
        SafetyCheck alwaysFail = new SafetyCheck() {
            public SafetyResult check(GatewayRequest r) {
                return SafetyResult.failed(List.of(new SafetyViolation("TEST", "HIGH", "test violation")));
            }
            public boolean isEnabled() { return true; }
            public int order() { return 1; }
        };

        SafetyPipeline pipeline = new SafetyPipeline(List.of(alwaysFail));
        assertThatThrownBy(() -> pipeline.checkInput(makeRequest("bad content")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void checkInput_skipsDisabledChecks() {
        SafetyCheck disabled = new SafetyCheck() {
            public SafetyResult check(GatewayRequest r) {
                return SafetyResult.failed(List.of(new SafetyViolation("DISABLED", "HIGH", "should not run")));
            }
            public boolean isEnabled() { return false; }
            public int order() { return 1; }
        };

        SafetyPipeline pipeline = new SafetyPipeline(List.of(disabled));
        assertThatCode(() -> pipeline.checkInput(makeRequest("anything"))).doesNotThrowAnyException();
    }

    @Test
    void checkInput_runsChecksInOrder() {
        java.util.List<Integer> executionOrder = new java.util.ArrayList<>();

        SafetyCheck first = new SafetyCheck() {
            public SafetyResult check(GatewayRequest r) { executionOrder.add(1); return SafetyResult.ok(); }
            public boolean isEnabled() { return true; }
            public int order() { return 10; }
        };
        SafetyCheck second = new SafetyCheck() {
            public SafetyResult check(GatewayRequest r) { executionOrder.add(2); return SafetyResult.ok(); }
            public boolean isEnabled() { return true; }
            public int order() { return 20; }
        };

        // Register in reverse order to verify sorting
        SafetyPipeline pipeline = new SafetyPipeline(List.of(second, first));
        pipeline.checkInput(makeRequest("test"));

        org.assertj.core.api.Assertions.assertThat(executionOrder).containsExactly(1, 2);
    }
}
