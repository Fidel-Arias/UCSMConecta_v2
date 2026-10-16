-- ============================================================
-- SCRIPT COMPLETO DE DATOS DE PRUEBA END-TO-END
-- SISTEMA UCSM CONECTA V2
-- ============================================================

SET search_path TO ucsm, public;

-- ------------------------------------------------------------
-- 0. LIMPIEZA PREVIA Y REINICIO DE SECUENCIAS
-- ------------------------------------------------------------
TRUNCATE TABLE
    ucsm.audit_log,
    ucsm.congress_comment,
    ucsm.refreshment,
    ucsm.vote,
    ucsm.attendance,
    ucsm.presentation_registration,
    ucsm.presentation_session,
    ucsm.presentation_speaker,
    ucsm.presentation,
    ucsm.speaker,
    ucsm.academic_degree,
    ucsm.time_block,
    ucsm.conference_day,
    ucsm.location,
    ucsm.congress_user_role,
    ucsm.participant_congress,
    ucsm.congress,
    ucsm.user_role,
    ucsm.role,
    ucsm.participant,
    ucsm.participant_type,
    ucsm.professional_school,
    ucsm.user_account,
    ucsm.person
RESTART IDENTITY CASCADE;

-- ------------------------------------------------------------
-- 1. ESCUELAS PROFESIONALES (professional_school)
-- ------------------------------------------------------------
INSERT INTO ucsm.professional_school (id, code, school_key, name, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000020', 'EPIS', 'Ingeniería de Sistemas', true),
(2, '0198f6b4-7c01-7000-8000-000000000021', 'EPII', 'Ingeniería Industrial', true),
(3, '0198f6b4-7c01-7000-8000-000000000022', 'EPIC', 'Ingeniería Civil', true);

-- ------------------------------------------------------------
-- 2. TIPOS DE PARTICIPANTE (participant_type)
-- ------------------------------------------------------------
INSERT INTO ucsm.participant_type (id, code, type_key, description, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000010', 'ESTUDIANTE', 'Estudiante Pregrado', true),
(2, '0198f6b4-7c01-7000-8000-000000000011', 'DOCENTE', 'Docente Universitario', true),
(3, '0198f6b4-7c01-7000-8000-000000000012', 'EGRESADO', 'Egresado / Profesional', true),
(4, '0198f6b4-7c01-7000-8000-000000000013', 'RESEARCHER', 'Investigador / Researcher', true),
(5, '0198f6b4-7c01-7000-8000-000000000014', 'GENERAL', 'Público en General', true);

-- ------------------------------------------------------------
-- 3. GRADOS ACADÉMICOS (academic_degree)
-- ------------------------------------------------------------
INSERT INTO ucsm.academic_degree (id, code, degree_key, description, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000030', 'DR', 'Doctor en Ciencias de la Computación', true),
(2, '0198f6b4-7c01-7000-8000-000000000031', 'MSC', 'Magíster en Ingeniería de Software', true),
(3, '0198f6b4-7c01-7000-8000-000000000032', 'ING', 'Ingeniero de Sistemas', true);

-- ------------------------------------------------------------
-- 4. ROLES DEL SISTEMA (role)
-- ------------------------------------------------------------
INSERT INTO ucsm.role (id, code, role_key, name, scope, description, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000001', 'SUPER_ADMIN', 'Super Administrador', 'GLOBAL', 'Acceso global a la plataforma', true),
(2, '0198f6b4-7c01-7000-8000-000000000002', 'ADMIN', 'Administrador de Congreso', 'CONGRESS', 'Administración general del congreso', true),
(3, '0198f6b4-7c01-7000-8000-000000000003', 'ORGANIZER', 'Organizador', 'CONGRESS', 'Gestión operativa del congreso', true),
(4, '0198f6b4-7c01-7000-8000-000000000004', 'ATTENDANCE_STAFF', 'Control de Asistencia', 'CONGRESS', 'Registro y control de asistencias', true),
(5, '0198f6b4-7c01-7000-8000-000000000005', 'REFRESHMENT_STAFF', 'Control de Refrigerios', 'CONGRESS', 'Registro y entrega de refrigerios', true);

-- ------------------------------------------------------------
-- 5. PERSONAS (person)
-- ------------------------------------------------------------
INSERT INTO ucsm.person (id, code, names, paternal_surname, maternal_surname, document_number, email, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000101', 'Juan Carlos', 'Mamani', 'Quispe', '76543210', 'juan.mamani@test.com', true),
(2, '0198f6b4-7c01-7000-8000-000000000102', 'Fidel Reynaldo', 'Arias', 'Arias', '71234567', 'fidel.arias@test.com', true),
(3, '0198f6b4-7c01-7000-8000-000000000103', 'Carlos Alberto', 'Gómez', 'Vargas', '78945612', 'carlos.gomez@test.com', true),
(4, '0198f6b4-7c01-7000-8000-000000000104', 'Ana María', 'Torres', 'López', '73456789', 'ana.torres@test.com', true),
(5, '0198f6b4-7c01-7000-8000-000000000105', 'Roberto Carlos', 'Mendoza', 'Silva', '74567890', 'roberto.mendoza@test.com', true),
(6, '0198f6b4-7c01-7000-8000-000000000106', 'JOSE DANIEL', 'FARFAN', 'RAMOS', '72040905', 'jfarfan@sml.com.pe', true);

-- ------------------------------------------------------------
-- 6. CUENTAS DE USUARIO (user_account)
-- Password Hash para todos los usuarios: 'Password123!'
-- ------------------------------------------------------------
INSERT INTO ucsm.user_account (id, code, person_id, password_hash, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000201', 1, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true),
(2, '0198f6b4-7c01-7000-8000-000000000202', 2, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true),
(3, '0198f6b4-7c01-7000-8000-000000000203', 3, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true),
(4, '0198f6b4-7c01-7000-8000-000000000204', 4, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true),
(5, '0198f6b4-7c01-7000-8000-000000000205', 5, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true),
(6, '0198f6b4-7c01-7000-8000-000000000206', 6, '$2b$12$sfjBJyTftZFX6ABbvoFMnewetC1UxGWd.U4Ra6mtrQ7aWaa5gibC2', true);

-- ------------------------------------------------------------
-- 7. ROLES DE USUARIO GLOBALES (user_role)
-- ------------------------------------------------------------
INSERT INTO ucsm.user_role (id, user_id, role_id)
VALUES
(1, 1, 1), -- Juan: SUPER_ADMIN
(2, 3, 4), -- Carlos: ATTENDANCE_STAFF
(3, 3, 5), -- Carlos: REFRESHMENT_STAFF
(4, 4, 2); -- Ana: ADMIN

-- ------------------------------------------------------------
-- 8. CONGRESO (congress)
-- ------------------------------------------------------------
INSERT INTO ucsm.congress (id, code, acronym, name, professional_school_id, start_date, end_date, min_attendance_required, max_refreshments_allowed, daily_refreshment_limit, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000040', 'CIII-2026', 'Congreso Internacional de Ingeniería e Innovación 2026', 1, '2026-09-25', '2026-10-05', 3, 5, 2, true);

-- ------------------------------------------------------------
-- 9. ROLES DE USUARIO EN CONGRESO (congress_user_role)
-- ------------------------------------------------------------
INSERT INTO ucsm.congress_user_role (id, congress_id, user_id, role_id, is_active)
VALUES
(1, 1, 3, 4, true), -- Carlos: Staff Asistencia en CIII-2026
(2, 1, 3, 5, true), -- Carlos: Staff Refrigerio en CIII-2026
(3, 1, 4, 2, true); -- Ana: Admin en CIII-2026

-- ------------------------------------------------------------
-- 10. UBICACIONES / SALAS (location)
-- ------------------------------------------------------------
INSERT INTO ucsm.location (id, code, name, description, capacity, is_active)
VALUES
(1, '138071d0-9f4c-4ce1-9ff3-3945a135fe93', 'Auditorio Principal Guillermo Kolmogorov', 'Pabellón V - Piso 2', 300, true),
(2, '035f4d04-ce1f-4fad-bcd1-429d27832c21', 'Pabellón B - Aula Magna 201', 'Pabellón B - Piso 2', 120, true),
(3, '200a4a47-ea50-4b81-b6de-aecbc77e3bd1', 'Comedor Universitario UCSM', 'Zona de Refrigerios', 500, true);

-- ------------------------------------------------------------
-- 11. DÍAS DE CONFERENCIA (conference_day)
-- ------------------------------------------------------------
INSERT INTO ucsm.conference_day (id, code, congress_id, date, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000301', 1, '2026-09-30', true), -- Día 1 (Hoy 30/09)
(2, '228bb8de-92d8-4ad3-81f3-dd69640db477', 1, '2026-10-01', true); -- Día 2 (Mañana 01/10)

-- ------------------------------------------------------------
-- 12. BLOQUES DE TIEMPO / HORARIOS (time_block)
-- ------------------------------------------------------------
INSERT INTO ucsm.time_block (id, code, conference_day_id, start_time, end_time, is_active)
VALUES
-- Día 1 (2026-09-30)
(1, '0198f6b4-7c01-7000-8000-000000000401', 1, '08:00:00', '10:00:00', true),
(2, '98172e37-1650-4a80-817e-692023e6ea62', 1, '10:30:00', '12:30:00', true),
(3, '77c52dad-1592-4a60-8004-dc0004b03978', 1, '14:00:00', '16:00:00', true),
-- Día 2 (2026-10-01)
(4, '6b8f1716-bb04-4510-b5db-5e0568879104', 2, '08:00:00', '10:00:00', true),
(5, '0198f6b4-7c01-7000-8000-000000000405', 2, '10:30:00', '12:30:00', true);

-- ------------------------------------------------------------
-- 13. PONENTES (speaker)
-- ------------------------------------------------------------
INSERT INTO ucsm.speaker (id, code, names, paternal_surname, maternal_surname, academic_degree_id, biography, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000501', 'Alan', 'Turing', 'Mathison', 1, 'Especialista internacional en Inteligencia Artificial y Algoritmos.', true),
(2, '0198f6b4-7c01-7000-8000-000000000502', 'Grace', 'Hopper', 'Brewster', 2, 'Experta en Arquitectura de Software y Lenguajes de Programación.', true),
(3, '0198f6b4-7c01-7000-8000-000000000503', 'Margaret', 'Hamilton', 'Heafield', 3, 'Pionera en Ingeniería de Software y Sistemas de Misión Crítica.', true);

-- ------------------------------------------------------------
-- 14. PRESENTACIONES / PONENCIAS (presentation)
-- ------------------------------------------------------------
INSERT INTO ucsm.presentation (id, code, congress_id, title, description, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000601', 1, 'Arquitecturas Microservicios con Spring Boot 3 & Kotlin', 'Diseño resiliente, seguridad OAuth2 y rendimiento extremo en la nube.', true),
(2, '0198f6b4-7c01-7000-8000-000000000602', 1, 'Inteligencia Artificial Aplicada a Ciberseguridad en Redes', 'Modelos generativos y detección proactiva de amenazas en tiempo real.', true),
(3, '0198f6b4-7c01-7000-8000-000000000603', 1, 'Desarrollo Multiplataforma Avanzado con Kotlin Multiplatform (KMP)', 'Compartiendo lógica de negocio entre Android, iOS y Servidor.', true),
(4, '0198f6b4-7c01-7000-8000-000000000604', 1, 'Optimización de Bases de Datos Relacionales y PostgreSQL 16', 'Tuning de consultas, índices GIN/GiST y particionamiento masivo.', true);

-- ------------------------------------------------------------
-- 15. PONENTES DE PRESENTACIÓN (presentation_speaker)
-- ------------------------------------------------------------
INSERT INTO ucsm.presentation_speaker (id, presentation_id, speaker_id)
VALUES
(1, 1, 2), -- Grace Hopper -> Spring Boot & Kotlin
(2, 2, 1), -- Alan Turing -> IA & Ciberseguridad
(3, 3, 3), -- Margaret Hamilton -> KMP
(4, 4, 1); -- Alan Turing -> PostgreSQL 16

-- ------------------------------------------------------------
-- 16. SESIONES DE PRESENTACIÓN (presentation_session)
-- ------------------------------------------------------------
INSERT INTO ucsm.presentation_session (id, code, presentation_id, time_block_id, location_id, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000701', 1, 1, 1, true), -- Ponencia 1: Día 1, 08:00-10:00 en Auditorio Principal
(2, '0198f6b4-7c01-7000-8000-000000000702', 2, 2, 2, true), -- Ponencia 2: Día 1, 10:30-12:30 en Aula Magna 201
(3, '0198f6b4-7c01-7000-8000-000000000703', 3, 3, 1, true), -- Ponencia 3: Día 1, 14:00-16:00 en Auditorio Principal
(4, '0198f6b4-7c01-7000-8000-000000000704', 4, 4, 1, true); -- Ponencia 4: Día 2, 08:00-10:00 en Auditorio Principal

-- ------------------------------------------------------------
-- 17. PARTICIPANTES (participant)
-- ------------------------------------------------------------
INSERT INTO ucsm.participant (id, code, person_id, participant_type_id, professional_school_id, is_active)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000801', 1, 1, 1, true), -- Juan (Estudiante EPIS)
(2, '0198f6b4-7c01-7000-8000-000000000802', 2, 1, 1, true), -- Fidel (Estudiante EPIS)
(3, '0198f6b4-7c01-7000-8000-000000000803', 5, 1, 1, true), -- Roberto (Estudiante EPIS)
(4, '0198f6b4-7c01-7000-8000-000000000804', 6, 1, 1, true); -- Jose (Estudiante EPIS)

-- ------------------------------------------------------------
-- 18. INSCRIPCIÓN DE PARTICIPANTE AL CONGRESO (participant_congress)
-- Hashes SHA-256 de DNI para escaneo de código QR:
-- Fidel (71234567): 5c738e4a9e29f37c35bd2d49ec2ad0095818c3527a20c42289467d0a2731818d
-- Juan (76543210):  8f05f77174db62c9748bfa9dfb61274384d084e6fb2a0a2df33777f9ae23769c
-- Roberto (74567890): 9b04f12bfebbfbc116492976b05537651a55ef00a2948bb92e624c65538e11a3
-- Jose (72040905):  c190289d020d2ecb3fbefdb0579e0a6d1a5bcce2a4d3bf98b394ae1b7ebfb120
-- ------------------------------------------------------------
INSERT INTO ucsm.participant_congress (id, code, participant_id, congress_id, status, qr_token_hash, registered_at)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000000901', 1, 1, 'REGISTERED', '8f05f77174db62c9748bfa9dfb61274384d084e6fb2a0a2df33777f9ae23769c', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(2, '0198f6b4-7c01-7000-8000-000000000902', 2, 1, 'REGISTERED', '5c738e4a9e29f37c35bd2d49ec2ad0095818c3527a20c42289467d0a2731818d', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(3, '0198f6b4-7c01-7000-8000-000000000903', 3, 1, 'REGISTERED', '9b04f12bfebbfbc116492976b05537651a55ef00a2948bb92e624c65538e11a3', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(4, '0198f6b4-7c01-7000-8000-000000000904', 4, 1, 'REGISTERED', 'c190289d020d2ecb3fbefdb0579e0a6d1a5bcce2a4d3bf98b394ae1b7ebfb120', CURRENT_TIMESTAMP - INTERVAL '1 day');

-- ------------------------------------------------------------
-- 19. INSCRIPCIÓN A PONENCIAS (presentation_registration)
-- ------------------------------------------------------------
INSERT INTO ucsm.presentation_registration (id, code, participant_congress_id, presentation_session_id, time_block_id, status, registered_at)
VALUES
-- Fidel Arias (participant_congress_id = 2) inscrito a Sesión 1 (bloque 1), Sesión 2 (bloque 2), y Sesión 3 (bloque 3)
(1, '0198f6b4-7c01-7000-8000-000000001001', 2, 1, 1, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(2, '0198f6b4-7c01-7000-8000-000000001002', 2, 2, 2, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(3, '0198f6b4-7c01-7000-8000-000000001003', 2, 3, 3, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day'),
-- Juan Mamani (participant_congress_id = 1) inscrito a Sesión 1 (bloque 1) y Sesión 3 (bloque 3)
(4, '0198f6b4-7c01-7000-8000-000000001004', 1, 1, 1, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(5, '0198f6b4-7c01-7000-8000-000000001005', 1, 3, 3, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day'),
-- Roberto Mendoza (participant_congress_id = 3) inscrito a Sesión 1 (bloque 1)
(6, '0198f6b4-7c01-7000-8000-000000001006', 3, 1, 1, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day');

-- ------------------------------------------------------------
-- 20. ASISTENCIAS MARCADAS (attendance)
-- ------------------------------------------------------------
INSERT INTO ucsm.attendance (id, code, presentation_registration_id, status, attended_at, registered_by_user_id)
VALUES
-- Asistencia de Fidel a Sesión 1 (Registrada por Staff Carlos, user_id = 3)
(1, '0198f6b4-7c01-7000-8000-000000001101', 1, 'PRESENT', '2026-09-30 08:15:00-05', 3),
-- Asistencia de Juan a Sesión 1 (Registrada por Staff Carlos, user_id = 3)
(2, '0198f6b4-7c01-7000-8000-000000001102', 4, 'PRESENT', '2026-09-30 08:20:00-05', 3);

-- ------------------------------------------------------------
-- 21. VOTACIÓN DE PONENCIA (vote)
-- ------------------------------------------------------------
INSERT INTO ucsm.vote (id, code, attendance_id, score, created_at)
VALUES
-- Fidel vota 5 estrellas a la Sesión 1
(1, '0198f6b4-7c01-7000-8000-000000001201', 1, 5, '2026-09-30 10:05:00-05'),
-- Juan vota 4 estrellas a la Sesión 1
(2, '0198f6b4-7c01-7000-8000-000000001202', 2, 4, '2026-09-30 10:10:00-05');

-- ------------------------------------------------------------
-- 22. ENTREGA DE REFRIGERIOS (refreshment)
-- ------------------------------------------------------------
INSERT INTO ucsm.refreshment (id, code, participant_congress_id, delivered_by_user_id, delivered_at, status)
VALUES
-- Refrigerio 1 entregado a Fidel Arias por Staff Carlos (user_id = 3)
(1, '0198f6b4-7c01-7000-8000-000000001301', 2, 3, '2026-09-30 12:45:00-05', 'DELIVERED'),
-- Refrigerio 1 entregado a Juan Mamani por Staff Carlos (user_id = 3)
(2, '0198f6b4-7c01-7000-8000-000000001302', 1, 3, '2026-09-30 12:50:00-05', 'DELIVERED');

-- ------------------------------------------------------------
-- 23. COMENTARIOS EN EL CONGRESO (congress_comment)
-- ------------------------------------------------------------
INSERT INTO ucsm.congress_comment (id, code, participant_congress_id, parent_comment_id, content, is_active, created_at)
VALUES
(1, '0198f6b4-7c01-7000-8000-000000001401', 2, NULL, 'Excelente inicio del congreso. La ponencia de Spring Boot estuvo genial!', true, '2026-09-30 10:15:00-05'),
(2, '0198f6b4-7c01-7000-8000-000000001402', 1, 1, 'Totalmente de acuerdo, los ejemplos de Kotlin Multiplatform aportaron mucho.', true, '2026-09-30 10:20:00-05');

-- ------------------------------------------------------------
-- 24. ACTUALIZACIÓN DE SECUENCIAS POSTGRESQL (setval)
-- ------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('ucsm.professional_school', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.professional_school;
SELECT setval(pg_get_serial_sequence('ucsm.participant_type', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.participant_type;
SELECT setval(pg_get_serial_sequence('ucsm.academic_degree', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.academic_degree;
SELECT setval(pg_get_serial_sequence('ucsm.role', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.role;
SELECT setval(pg_get_serial_sequence('ucsm.person', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.person;
SELECT setval(pg_get_serial_sequence('ucsm.user_account', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.user_account;
SELECT setval(pg_get_serial_sequence('ucsm.user_role', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.user_role;
SELECT setval(pg_get_serial_sequence('ucsm.congress', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.congress;
SELECT setval(pg_get_serial_sequence('ucsm.congress_user_role', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.congress_user_role;
SELECT setval(pg_get_serial_sequence('ucsm.location', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.location;
SELECT setval(pg_get_serial_sequence('ucsm.conference_day', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.conference_day;
SELECT setval(pg_get_serial_sequence('ucsm.time_block', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.time_block;
SELECT setval(pg_get_serial_sequence('ucsm.speaker', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.speaker;
SELECT setval(pg_get_serial_sequence('ucsm.presentation', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.presentation;
SELECT setval(pg_get_serial_sequence('ucsm.presentation_speaker', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.presentation_speaker;
SELECT setval(pg_get_serial_sequence('ucsm.presentation_session', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.presentation_session;
SELECT setval(pg_get_serial_sequence('ucsm.participant', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.participant;
SELECT setval(pg_get_serial_sequence('ucsm.participant_congress', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.participant_congress;
SELECT setval(pg_get_serial_sequence('ucsm.presentation_registration', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.presentation_registration;
SELECT setval(pg_get_serial_sequence('ucsm.attendance', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.attendance;
SELECT setval(pg_get_serial_sequence('ucsm.vote', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.vote;
SELECT setval(pg_get_serial_sequence('ucsm.refreshment', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.refreshment;
SELECT setval(pg_get_serial_sequence('ucsm.congress_comment', 'id'), COALESCE(MAX(id), 1)) FROM ucsm.congress_comment;
