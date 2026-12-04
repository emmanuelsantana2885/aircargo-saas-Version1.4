-- Event store (event sourcing) EN el esquema del servicio.
--
-- V4 creó `domain_events` en `public` porque Flyway usa default-schema=public,
-- pero Hibernate arranca con hibernate.default_schema=flight y valida
-- `flight.domain_events`; el servicio abortaba con:
--   Schema-validation: missing table [domain_events]
--
-- Esta migración (nueva versión, no edita V4 ya aplicada → sin checksum
-- mismatch) crea la tabla en el esquema correcto. Idempotente.
CREATE SCHEMA IF NOT EXISTS flight;

CREATE TABLE IF NOT EXISTS flight.domain_events (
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

CREATE INDEX IF NOT EXISTS idx_domain_events_aggregate ON flight.domain_events(aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_domain_events_type ON flight.domain_events(event_type);
CREATE INDEX IF NOT EXISTS idx_domain_events_created_at ON flight.domain_events(created_at);
CREATE INDEX IF NOT EXISTS idx_domain_events_user ON flight.domain_events(user_id);
