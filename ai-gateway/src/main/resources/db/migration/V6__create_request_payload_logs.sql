CREATE TABLE request_payload_logs (
    id               VARCHAR(36)  NOT NULL PRIMARY KEY,
    request_log_id   VARCHAR(36)  NOT NULL REFERENCES request_logs(id) ON DELETE CASCADE,
    endpoint_type    VARCHAR(20)  NOT NULL,
    request_json     TEXT,
    response_json    TEXT,
    error_message    TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_request_payload_logs_request_log_id ON request_payload_logs(request_log_id);
