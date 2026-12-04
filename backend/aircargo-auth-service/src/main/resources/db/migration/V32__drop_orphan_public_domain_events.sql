-- Limpieza de la tabla huérfana public.domain_events.
--
-- V30 creó `domain_events` sin calificar el esquema (Flyway usa
-- default-schema=public) y V31 creó la correcta en `auth`, que es la que valida
-- Hibernate (hibernate.default_schema=auth). La copia de public no la usa
-- ninguna entidad.
--
-- Solo se elimina si está VACÍA; si tuviera eventos se conserva.
DO $$
BEGIN
    IF to_regclass('public.domain_events') IS NOT NULL
       AND NOT EXISTS (SELECT 1 FROM public.domain_events LIMIT 1) THEN
        DROP TABLE public.domain_events;
    END IF;
END $$;
