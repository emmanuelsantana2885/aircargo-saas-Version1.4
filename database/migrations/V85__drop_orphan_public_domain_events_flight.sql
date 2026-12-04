-- Espejo raíz de backend/aircargo-flight-service/.../V6__drop_orphan_public_domain_events.sql
-- Elimina public.domain_events (creada por V4 sin calificar esquema) solo si está vacía.
DO $$
BEGIN
    IF to_regclass('public.domain_events') IS NOT NULL
       AND NOT EXISTS (SELECT 1 FROM public.domain_events LIMIT 1) THEN
        DROP TABLE public.domain_events;
    END IF;
END $$;
