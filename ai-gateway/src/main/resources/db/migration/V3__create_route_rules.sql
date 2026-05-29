CREATE TABLE route_rules (
    id           VARCHAR(36)  NOT NULL PRIMARY KEY,
    tenant_id    VARCHAR(36),
    model_alias  VARCHAR(255) NOT NULL,
    provider     VARCHAR(50)  NOT NULL,
    target_model VARCHAR(255) NOT NULL,
    model_type   VARCHAR(20)  NOT NULL DEFAULT 'text',
    priority     INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_route_rules_alias ON route_rules(model_alias, tenant_id);
