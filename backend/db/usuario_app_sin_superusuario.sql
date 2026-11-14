-- ============================================================
-- Usuario de la API sin privilegios: ucsm_app.
-- appucsm es el superusuario de arranque de PostgreSQL (POSTGRES_USER) y no se le puede quitar ese atributo.
-- Un superusuario ignora todos los permisos, así que mientras la API se conecte con él, la separación del
-- esquema auth no protege nada. La API pasa a usar ucsm_app; appucsm queda solo para administrar.
--
-- ORDEN (desde el servidor, en /opt/UCSMConecta_v2):
--   0. Respaldo:  ./backup_antes_auth.sh
--   1. Cambia 'CAMBIAR_CONTRASEÑA' (línea de abajo) por una clave propia, solo letras y números (openssl rand -hex 24).
--   2. docker exec -i ucsmconecta_db psql -U appucsm -d ucsmconecta_db -v ON_ERROR_STOP=1 < backend/db/usuario_app_sin_superusuario.sql
--   3. En el docker-compose.yml de ucsmconecta_app: DB_USERNAME: ucsm_app  y  DB_PASSWORD: "la clave del paso 1"
--      (AUTH_DB_USERNAME / AUTH_DB_PASSWORD no cambian).
--   4. docker compose up -d --no-deps ucsmconecta_app   y probar login, panel, importación y reportes.
--
-- VOLVER ATRÁS (inmediato): en el compose, DB_USERNAME: appucsm y su DB_PASSWORD de antes; reiniciar ucsmconecta_app.
-- Es seguro ejecutarlo más de una vez.
-- ============================================================

DO $$
DECLARE
    clave constant text := 'CAMBIAR_CONTRASEÑA';
BEGIN
    IF clave = 'CAMBIAR_CONTRASEÑA' THEN
        RAISE EXCEPTION 'Edita el script: pon una contraseña en lugar de CAMBIAR_CONTRASEÑA';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'ucsm_app') THEN
        EXECUTE format('CREATE ROLE ucsm_app LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE', clave);
    ELSE
        EXECUTE format('ALTER ROLE ucsm_app PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE', clave);
    END IF;
END $$;

-- Datos del congreso: leer y escribir, sin crear ni borrar tablas.
GRANT USAGE ON SCHEMA ucsm TO ucsm_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ucsm TO ucsm_app;
GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA ucsm TO ucsm_app;
-- Tablas y secuencias que se creen después (por appucsm) también quedan cubiertas.
ALTER DEFAULT PRIVILEGES FOR ROLE appucsm IN SCHEMA ucsm GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ucsm_app;
ALTER DEFAULT PRIVILEGES FOR ROLE appucsm IN SCHEMA ucsm GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO ucsm_app;

-- Los tokens OAuth siguen fuera de su alcance: el esquema auth solo lo ve ucsm_auth.
REVOKE ALL ON SCHEMA auth FROM ucsm_app;
