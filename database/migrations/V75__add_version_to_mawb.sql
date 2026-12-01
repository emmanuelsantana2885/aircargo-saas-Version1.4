-- Fase 2 — bloqueo optimista en MAWB (estado, pesos y documentos se editan en paralelo).
ALTER TABLE mawb.mawb ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN mawb.mawb.version IS 'Bloqueo optimista (Hibernate @Version).';
