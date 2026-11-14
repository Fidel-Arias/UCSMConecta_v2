-- ============================================================
-- Autorizaciones OAuth2 (códigos, tokens de acceso y refresh tokens)
-- Tabla de Spring Authorization Server adaptada a PostgreSQL:
-- blob -> text, timestamp -> timestamptz.
-- Vive en su propio esquema auth, separado de los datos del congreso (ucsm).
-- La aplicación lo alcanza con search_path (connection-init-sql en application.yml).
-- Es seguro ejecutarlo más de una vez.
-- ============================================================
CREATE SCHEMA IF NOT EXISTS auth;

-- Nadie fuera de los roles autorizados puede ver ni usar el esquema.
REVOKE ALL ON SCHEMA auth FROM PUBLIC;

CREATE TABLE IF NOT EXISTS auth.oauth2_authorization (
    id                            varchar(100) NOT NULL,
    registered_client_id          varchar(100) NOT NULL,
    principal_name                varchar(200) NOT NULL,
    authorization_grant_type      varchar(100) NOT NULL,
    authorized_scopes             varchar(1000) DEFAULT NULL,
    attributes                    text DEFAULT NULL,
    state                         varchar(500) DEFAULT NULL,
    authorization_code_value      text DEFAULT NULL,
    authorization_code_issued_at  timestamptz DEFAULT NULL,
    authorization_code_expires_at timestamptz DEFAULT NULL,
    authorization_code_metadata   text DEFAULT NULL,
    access_token_value            text DEFAULT NULL,
    access_token_issued_at        timestamptz DEFAULT NULL,
    access_token_expires_at       timestamptz DEFAULT NULL,
    access_token_metadata         text DEFAULT NULL,
    access_token_type             varchar(100) DEFAULT NULL,
    access_token_scopes           varchar(1000) DEFAULT NULL,
    oidc_id_token_value           text DEFAULT NULL,
    oidc_id_token_issued_at       timestamptz DEFAULT NULL,
    oidc_id_token_expires_at      timestamptz DEFAULT NULL,
    oidc_id_token_metadata        text DEFAULT NULL,
    refresh_token_value           text DEFAULT NULL,
    refresh_token_issued_at       timestamptz DEFAULT NULL,
    refresh_token_expires_at      timestamptz DEFAULT NULL,
    refresh_token_metadata        text DEFAULT NULL,
    user_code_value               text DEFAULT NULL,
    user_code_issued_at           timestamptz DEFAULT NULL,
    user_code_expires_at          timestamptz DEFAULT NULL,
    user_code_metadata            text DEFAULT NULL,
    device_code_value             text DEFAULT NULL,
    device_code_issued_at         timestamptz DEFAULT NULL,
    device_code_expires_at        timestamptz DEFAULT NULL,
    device_code_metadata          text DEFAULT NULL,
    PRIMARY KEY (id)
);

-- Spring busca por estos campos al canjear códigos y renovar tokens (el token de acceso, un JWT largo, no se indexa).
CREATE INDEX IF NOT EXISTS idx_oauth2_auth_state   ON auth.oauth2_authorization (state);
CREATE INDEX IF NOT EXISTS idx_oauth2_auth_code    ON auth.oauth2_authorization (authorization_code_value);
CREATE INDEX IF NOT EXISTS idx_oauth2_auth_refresh ON auth.oauth2_authorization (refresh_token_value);
-- Para la limpieza periódica de autorizaciones vencidas.
CREATE INDEX IF NOT EXISTS idx_oauth2_auth_expiry  ON auth.oauth2_authorization (refresh_token_expires_at);

REVOKE ALL ON auth.oauth2_authorization FROM PUBLIC;

-- Permisos para el usuario de la aplicación (se omite si no existe ese rol).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'appucsm') THEN
        GRANT USAGE ON SCHEMA auth TO appucsm;
        GRANT SELECT, INSERT, UPDATE, DELETE ON auth.oauth2_authorization TO appucsm;
    END IF;
END $$;
