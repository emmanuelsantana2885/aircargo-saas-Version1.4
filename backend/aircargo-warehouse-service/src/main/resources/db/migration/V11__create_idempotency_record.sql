-- Fase 2.2 — idempotencia de la emisión de recibos.
-- El cliente manda `Idempotency-Key`; un reintento (timeout, proxy, doble submit)
-- devuelve la MISMA respuesta en vez de crear un segundo recibo con su evento y
-- sus notificaciones.
CREATE TABLE IF NOT EXISTS warehouse.idempotency_record (
    idempotency_key VARCHAR(120) PRIMARY KEY,
    endpoint        VARCHAR(120) NOT NULL,
    response_status INT,
    response_body   TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_warehouse_idempotency_created
    ON warehouse.idempotency_record (created_at);
