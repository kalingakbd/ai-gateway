CREATE TABLE request_logs (
    id                VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id         VARCHAR(36) NOT NULL,
    api_key_id        VARCHAR(36),
    model_alias       VARCHAR(255),
    resolved_model    VARCHAR(255),
    provider          VARCHAR(50),
    prompt_tokens     INTEGER,
    completion_tokens INTEGER,
    latency_ms        BIGINT,
    status            VARCHAR(20) NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_request_logs_tenant_id  ON request_logs(tenant_id);
CREATE INDEX idx_request_logs_created_at ON request_logs(created_at);
