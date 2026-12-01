-- Fase 2.2 — idempotencia del registro de piezas por escaneo.
-- Un reintento del mismo escaneo (red lenta, doble envío) no debe sumar una
-- segunda pieza al ULD.
CREATE TABLE IF NOT EXISTS uld.idempotency_record (
    idempotency_key VARCHAR(120) PRIMARY KEY,
    endpoint        VARCHAR(120) NOT NULL,
    response_status INT,
    response_body   TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_uld_idempotency_created
    ON uld.idempotency_record (created_at);
