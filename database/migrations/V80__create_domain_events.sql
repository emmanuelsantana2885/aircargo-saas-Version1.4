-- Event store (event sourcing, Paso 3 del SDD): append-only facts, fuente de verdad
-- del estado de los aggregates. Cada mutación de un aggregate publica un evento
-- aquí; las tablas de estado actual son proyecciones reconstruibles por replay.
-- Espejo de backend/aircargo-auth-service/.../db/migration/V30__create_domain_events.sql

CREATE TABLE IF NOT EXISTS domain_events (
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
CREATE INDEX IF NOT EXISTS idx_domain_events_aggregate ON domain_events(aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_domain_events_type ON domain_events(event_type);
CREATE INDEX IF NOT EXISTS idx_domain_events_created_at ON domain_events(created_at);
CREATE INDEX IF NOT EXISTS idx_domain_events_user ON domain_events(user_id);