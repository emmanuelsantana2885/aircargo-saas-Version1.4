-- Limpieza de la tabla huérfana public.domain_events.
--
-- V30 creó `domain_events` sin calificar el esquema (Flyway usa
-- default-schema=public) y V31 creó la correcta en `auth`, que es la que valida
-- Hibernate (hibernate.default_schema=auth). La copia de public no la usa
-- ninguna entidad.
--
-- Solo se elimina si está VACÍA; si tuviera eventos se conserva.
-- El SELECT va en SQL dinámico (EXECUTE): en PL/pgSQL el planner resuelve la
-- subconsulta al planificar el IF aunque to_regclass sea NULL, así que una
-- referencia directa a public.domain_events falla en BD donde la tabla no
-- existe. Con EXECUTE solo se planifica si la tabla existe.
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
