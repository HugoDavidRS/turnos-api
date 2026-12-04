-- Datos de ejemplo (solo con el perfil "demo").
-- Todas las cuentas usan la contraseña de prueba: demo1234
--
-- Es una migración repetible (R__): Flyway la corre después de las versionadas y otra vez
-- si el archivo cambia. Por eso cada INSERT es idempotente (ON CONFLICT DO NOTHING) y una
-- migración V2 futura no choca con los datos de ejemplo.
INSERT INTO users (email, password_hash, full_name, role) VALUES
    ('admin@ejemplo.com',    '$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Administración', 'ADMIN'),
    ('ana.torres@ejemplo.com', '$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Ana Torres',   'PROFESSIONAL'),
    ('luis.mendez@ejemplo.com','$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Luis Méndez',  'PROFESSIONAL'),
    ('carla.ruiz@ejemplo.com', '$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Carla Ruiz',   'PROFESSIONAL'),
    ('sofia@ejemplo.com',      '$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Sofía Ramírez',  'PATIENT'),
    ('diego@ejemplo.com',      '$2a$10$1DHYzsLM6UgZQiI6Gsk9XOtzE7rtjeyeeRpYsJT0MqeJVgjlDCFR6', 'Diego Hernández', 'PATIENT')
ON CONFLICT DO NOTHING;

INSERT INTO professionals (user_id, full_name, specialty, slot_minutes)
SELECT id, 'Dra. Ana Torres', 'Nutrición', 30 FROM users WHERE email = 'ana.torres@ejemplo.com'
UNION ALL
SELECT id, 'Psic. Luis Méndez', 'Psicología', 50 FROM users WHERE email = 'luis.mendez@ejemplo.com'
UNION ALL
SELECT id, 'Ft. Carla Ruiz', 'Fisioterapia', 45 FROM users WHERE email = 'carla.ruiz@ejemplo.com'
ON CONFLICT DO NOTHING;

-- Nutrición: lunes a viernes 09:00-14:00 y martes/jueves 16:00-19:00.
INSERT INTO working_hours (professional_id, day_of_week, start_time, end_time)
SELECT p.id, d, TIME '09:00', TIME '14:00'
FROM professionals p, generate_series(1, 5) d WHERE p.specialty = 'Nutrición'
UNION ALL
SELECT p.id, d, TIME '16:00', TIME '19:00'
FROM professionals p, unnest(ARRAY[2, 4]) d WHERE p.specialty = 'Nutrición'
ON CONFLICT DO NOTHING;

-- Psicología: lunes, miércoles y viernes 10:00-18:00.
INSERT INTO working_hours (professional_id, day_of_week, start_time, end_time)
SELECT p.id, d, TIME '10:00', TIME '18:00'
FROM professionals p, unnest(ARRAY[1, 3, 5]) d WHERE p.specialty = 'Psicología'
ON CONFLICT DO NOTHING;

-- Fisioterapia: lunes a sábado 08:00-13:00.
INSERT INTO working_hours (professional_id, day_of_week, start_time, end_time)
SELECT p.id, d, TIME '08:00', TIME '13:00'
FROM professionals p, generate_series(1, 6) d WHERE p.specialty = 'Fisioterapia'
ON CONFLICT DO NOTHING;
