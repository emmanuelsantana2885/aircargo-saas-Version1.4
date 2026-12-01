-- Fase 2 — bloqueo optimista en Booking.
ALTER TABLE booking.booking ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN booking.booking.version IS 'Bloqueo optimista (Hibernate @Version).';
