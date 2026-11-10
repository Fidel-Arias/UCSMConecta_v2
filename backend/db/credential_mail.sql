-- Seguimiento del envío de credenciales por correo.
-- La app crea esta tabla sola al arrancar si el usuario de la base tiene permiso de CREATE en el esquema ucsm.
-- Si no lo tiene, ejecútalo una vez con un usuario con permisos (por ejemplo el propietario del esquema):
--   docker exec -i ucsmconecta_db psql -U appucsm -d ucsmconecta_db < backend/db/credential_mail.sql
CREATE TABLE IF NOT EXISTS ucsm.credential_mail (
    participant_congress_id BIGINT PRIMARY KEY REFERENCES ucsm.participant_congress(id) ON DELETE CASCADE,
    status     VARCHAR(16) NOT NULL,          -- SENDING | SENT | FAILED (sin fila = pendiente)
    provider   VARCHAR(32),
    attempts   INT NOT NULL DEFAULT 0,
    last_error TEXT,
    sent_at    TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_credential_mail_status ON ucsm.credential_mail (status, updated_at);
