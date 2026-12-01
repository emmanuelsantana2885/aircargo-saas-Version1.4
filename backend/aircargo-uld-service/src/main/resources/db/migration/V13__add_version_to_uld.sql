-- Fase 2 — bloqueo optimista.
-- Dos operadores editando el mismo ULD dejan de pisarse en silencio: la segunda
-- escritura falla con 409 en vez de "gana el último que guarda".
-- Idempotente: se puede reintentar sin efectos.
ALTER TABLE uld.uld ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN uld.uld.version IS 'Bloqueo optimista (Hibernate @Version).';
