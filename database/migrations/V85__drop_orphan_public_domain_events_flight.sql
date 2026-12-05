-- Espejo raíz de backend/aircargo-flight-service/.../V6__drop_orphan_public_domain_events.sql
-- Elimina public.domain_events (creada por V4 sin calificar esquema) solo si está vacía.
-- SELECT dinámico (EXECUTE): evita el error de planning en BD sin public.domain_events.
DO $$
DECLARE
    has_rows boolean;
BEGIN
    IF to_regclass('public.domain_events') IS NOT NULL THEN
        EXECUTE 'SELECT EXISTS (SELECT 1 FROM public.domain_events LIMIT 1)' INTO has_rows;
        IF NOT has_rows THEN
            DROP TABLE public.domain_events;
        END IF;
    END IF;
END $$;
