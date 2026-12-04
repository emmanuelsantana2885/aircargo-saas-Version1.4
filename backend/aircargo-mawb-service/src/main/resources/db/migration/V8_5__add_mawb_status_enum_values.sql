-- Estados reales del dominio (MawbStatus: LOADED / DISPATCHED / PARTIAL_DISPATCHED).
--
-- V1 creó el enum con los valores antiguos (MANIFESTED / DEPARTED) y en la base
-- de datos histórica los tres valores nuevos se añadieron a mano, fuera de
-- Flyway. Por eso V9 (que migra MANIFESTED->LOADED y DEPARTED->DISPATCHED)
-- funcionaba en esa base pero fallaba en una instalación nueva con:
--   invalid input value for enum mawb_status: "LOADED"
--
-- Esta migración va numerada 8.5 para ejecutarse ENTRE V8 y V9 (Flyway ejecuta
-- V8_5 como versión 8.5). Es idempotente: en bases existentes los valores ya
-- están y ADD VALUE IF NOT EXISTS no hace nada. Se usa BEFORE 'ARRIVED' para
-- respetar el orden del enum de producción en instalaciones nuevas.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_type WHERE typname = 'mawb_status') THEN
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'LOADED' BEFORE 'ARRIVED';
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'DISPATCHED' BEFORE 'ARRIVED';
        ALTER TYPE mawb_status ADD VALUE IF NOT EXISTS 'PARTIAL_DISPATCHED' BEFORE 'ARRIVED';
    END IF;
END $$;
