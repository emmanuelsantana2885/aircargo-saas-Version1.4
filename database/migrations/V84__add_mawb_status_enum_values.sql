-- Espejo raíz de backend/aircargo-mawb-service/.../V8_5__add_mawb_status_enum_values.sql
-- Ver ese archivo para el detalle: añade LOADED / DISPATCHED / PARTIAL_DISPATCHED
-- al enum mawb_status para que V9 funcione en instalaciones desde cero.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_type WHERE typname = 'mawb_status') THEN
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'LOADED' BEFORE 'ARRIVED';
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'DISPATCHED' BEFORE 'ARRIVED';
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'PARTIAL_DISPATCHED' BEFORE 'ARRIVED';
    END IF;
END $$;
