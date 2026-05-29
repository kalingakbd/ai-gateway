CREATE TABLE image_jobs (
    id               VARCHAR(36)  NOT NULL PRIMARY KEY,
    tenant_id        VARCHAR(36)  NOT NULL,
    api_key_id       VARCHAR(36),
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    provider         VARCHAR(50),
    model_alias      VARCHAR(255),
    provider_job_id  VARCHAR(255),
    prompt           TEXT,
    params_json      TEXT,
    image_urls_json  TEXT,
    error_message    TEXT,
    webhook_url      VARCHAR(2048),
    submitted_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ,
    completed_at     TIMESTAMPTZ
);

CREATE INDEX idx_image_jobs_tenant_id    ON image_jobs(tenant_id);
CREATE INDEX idx_image_jobs_status       ON image_jobs(status);
CREATE INDEX idx_image_jobs_submitted_at ON image_jobs(submitted_at);
