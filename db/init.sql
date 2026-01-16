CREATE USER billing WITH PASSWORD 'billing';

CREATE DATABASE metering OWNER billing;
CREATE DATABASE invoice OWNER billing;
CREATE DATABASE ingestion OWNER billing;

\connect metering
SET ROLE billing;

CREATE TABLE IF NOT EXISTS aggregated_usage (
    id VARCHAR(200) PRIMARY KEY,
    customer_id VARCHAR(128) NOT NULL,
    metric VARCHAR(128) NOT NULL,
    event_date DATE NOT NULL,
    total_quantity NUMERIC(18, 6) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    window_end TIMESTAMPTZ NOT NULL,
    last_event_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_aggregated_usage_customer_metric_date
    ON aggregated_usage (customer_id, metric, event_date);

CREATE TABLE IF NOT EXISTS processed_events (
    event_id VARCHAR(200) PRIMARY KEY,
    customer_id VARCHAR(128) NOT NULL,
    metric VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

ALTER TABLE aggregated_usage OWNER TO billing;
ALTER TABLE processed_events OWNER TO billing;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO billing;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO billing;

RESET ROLE;

\connect invoice
SET ROLE billing;

CREATE TABLE IF NOT EXISTS pricing_rule (
    pricing_version VARCHAR(64) NOT NULL,
    metric VARCHAR(128) NOT NULL,
    price_per_unit NUMERIC(18, 6) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    effective_from DATE NOT NULL,
    PRIMARY KEY (pricing_version, metric)
);

INSERT INTO pricing_rule (pricing_version, metric, price_per_unit, currency, effective_from) VALUES
('pricing_v1', 'api_calls', 0.0001, 'EUR', '2026-01-01'),
('pricing_v2', 'api_calls', 0.00008, 'EUR', '2026-06-01')
ON CONFLICT DO NOTHING;

ALTER TABLE pricing_rule OWNER TO billing;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO billing;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO billing;

RESET ROLE;

\connect ingestion

SET ROLE billing;

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS outbox_event (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    event_id VARCHAR(200) UNIQUE NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);

ALTER TABLE outbox_event OWNER TO billing;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO billing;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO billing;

RESET ROLE;

CREATE INDEX IF NOT EXISTS idx_outbox_unpublished_created_at
    ON outbox_event (published_at, created_at);
