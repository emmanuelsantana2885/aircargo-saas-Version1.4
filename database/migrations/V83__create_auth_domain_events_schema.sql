-- Espejo de backend/aircargo-auth-service/src/main/resources/db/migration/V31__create_domain_events_in_auth_schema.sql
-- domain_events en el esquema del servicio (Hibernate default_schema=auth).
CREATE SCHEMA IF NOT EXISTS auth;

CREATE TABLE IF NOT EXISTS auth.domain_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT,
    version INT NOT NULL DEFAULT 1,
    user_id UUID,
    ip_address VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_domain_events_aggregate ON auth.domain_events(aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_domain_events_type ON auth.domain_events(event_type);
CREATE INDEX IF NOT EXISTS idx_domain_events_created_at ON auth.domain_events(created_at);
CREATE INDEX IF NOT EXISTS idx_domain_events_user ON auth.domain_events(user_id);
