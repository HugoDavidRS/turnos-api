-- Esquema inicial de turnos-api.
-- btree_gist permite mezclar igualdad (=) y traslape (&&) en una misma
-- restricción EXCLUDE: así la base de datos, y no solo el código, garantiza
-- que un profesional nunca tenga dos citas activas que se empalmen.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('PATIENT', 'PROFESSIONAL', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

CREATE TABLE professionals (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT UNIQUE REFERENCES users (id),
    full_name    VARCHAR(120) NOT NULL,
    specialty    VARCHAR(80)  NOT NULL,
    slot_minutes SMALLINT     NOT NULL CHECK (slot_minutes BETWEEN 10 AND 240),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_professionals_specialty ON professionals (lower(specialty));

-- Horario semanal. day_of_week sigue ISO-8601: 1 = lunes ... 7 = domingo.
CREATE TABLE working_hours (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    professional_id BIGINT   NOT NULL REFERENCES professionals (id) ON DELETE CASCADE,
    day_of_week     SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time      TIME     NOT NULL,
    end_time        TIME     NOT NULL,
    CHECK (start_time < end_time),
    CONSTRAINT working_hours_no_overlap EXCLUDE USING gist (
        professional_id WITH =,
        day_of_week WITH =,
        tsrange(DATE '2000-01-01' + start_time, DATE '2000-01-01' + end_time) WITH &&
    )
);

CREATE TABLE appointments (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    professional_id BIGINT       NOT NULL REFERENCES professionals (id),
    patient_id      BIGINT       NOT NULL REFERENCES users (id),
    starts_at       TIMESTAMPTZ  NOT NULL,
    ends_at         TIMESTAMPTZ  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'BOOKED'
                    CHECK (status IN ('BOOKED', 'CANCELLED', 'COMPLETED', 'NO_SHOW')),
    reason          VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    cancelled_at    TIMESTAMPTZ,
    version         INTEGER      NOT NULL DEFAULT 0,
    CHECK (starts_at < ends_at),
    -- Intervalos semiabiertos [inicio, fin): una cita que termina a las 10:30
    -- no choca con la que empieza a las 10:30. Las canceladas no cuentan.
    CONSTRAINT appointments_professional_no_overlap EXCLUDE USING gist (
        professional_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status <> 'CANCELLED'),
    CONSTRAINT appointments_patient_no_overlap EXCLUDE USING gist (
        patient_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status <> 'CANCELLED')
);
CREATE INDEX ix_appointments_patient ON appointments (patient_id, starts_at DESC);
