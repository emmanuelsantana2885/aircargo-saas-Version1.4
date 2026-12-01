-- Migración de estados de MAWB tras cambio de enum:
--   MANIFESTED -> LOADED  (cargada en ULD, lista para despacho)
--   DEPARTED   -> DISPATCHED (despachada completamente, vuelo salió)
-- Idempotente: no hace nada si no hay filas con los valores viejos.
UPDATE mawb SET status = 'LOADED' WHERE status = 'MANIFESTED';
UPDATE mawb SET status = 'DISPATCHED' WHERE status = 'DEPARTED';
