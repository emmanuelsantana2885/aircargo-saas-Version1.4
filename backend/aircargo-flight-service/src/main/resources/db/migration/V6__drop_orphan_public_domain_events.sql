-- Limpieza de la tabla huérfana public.domain_events.
--
-- V4 creó `domain_events` sin calificar el esquema, así que Flyway la dejó en
-- su default-schema (public). V5 creó la buena en `flight` (la que valida
-- Hibernate con hibernate.default_schema=flight). La copia de public no la usa
-- ninguna entidad.
--
-- Solo se elimina si está VACÍA: si tuviera eventos, se conserva (no se
-- destruye historia por una limpieza cosmética).
DO $$
BEGIN
    IF to_regclass('public.domain_events') IS NOT NULL
       AND NOT EXISTS (SELECT 1 FROM public.domain_events LIMIT 1) THEN
        DROP TABLE public.domain_events;
    END IF;
END $$;
