-- Fase 2 — bloqueo optimista en el recibo de bodega.
-- El recibo es el documento que dos operadores editan a la vez con más frecuencia
-- (edición rápida + emisión desde otra pestaña); con @Version la segunda
-- escritura falla con 409 en lugar de perder los cambios de la primera.
ALTER TABLE warehouse.warehouse_receipt ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN warehouse.warehouse_receipt.version IS 'Bloqueo optimista (Hibernate @Version).';
