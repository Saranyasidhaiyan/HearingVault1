-- Hearing Vault — PostgreSQL 16 Reference Schema
-- Matches Django ORM models in backend/accounts/models.py and backend/vault/models.py.
-- Note: Django migrations are the source of truth at runtime; use this file for
-- schema inspection, ERD reviews, or manual database provisioning.

CREATE TABLE IF NOT EXISTS hv_users (
    id              BIGSERIAL PRIMARY KEY,
    password        VARCHAR(128) NOT NULL,
    last_login      TIMESTAMPTZ NULL,
    is_superuser    BOOLEAN NOT NULL DEFAULT FALSE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    full_name       VARCHAR(150) NOT NULL,
    phone_number    VARCHAR(20) NOT NULL DEFAULT '',
    date_of_birth   DATE NULL,
    preferred_unit  VARCHAR(10) NOT NULL DEFAULT 'db_hl'
                    CHECK (preferred_unit IN ('db_hl', 'db_spl')),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_staff        BOOLEAN NOT NULL DEFAULT FALSE,
    is_email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_email_otps (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    email       VARCHAR(255) NOT NULL,
    purpose     VARCHAR(30) NOT NULL
                CHECK (purpose IN ('register_verify', 'password_reset')),
    otp_hash    VARCHAR(64) NOT NULL,
    attempts    SMALLINT NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    is_used     BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_user_profiles (
    id                       BIGSERIAL PRIMARY KEY,
    user_id                  BIGINT NOT NULL UNIQUE REFERENCES hv_users(id) ON DELETE CASCADE,
    emergency_contact_name   VARCHAR(150) NOT NULL DEFAULT '',
    emergency_contact_phone  VARCHAR(20) NOT NULL DEFAULT '',
    blood_group              VARCHAR(10) NOT NULL DEFAULT '',
    allergies                TEXT NOT NULL DEFAULT '',
    primary_clinic           VARCHAR(160) NOT NULL DEFAULT '',
    notifications_enabled    BOOLEAN NOT NULL DEFAULT TRUE,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_audiograms (
    id               BIGSERIAL PRIMARY KEY,
    owner_id         BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    title            VARCHAR(160) NOT NULL,
    test_date        DATE NOT NULL,
    next_checkup_date DATE NULL,
    clinic_name      VARCHAR(160) NOT NULL DEFAULT '',
    audiologist_name VARCHAR(160) NOT NULL DEFAULT '',
    appointment_details VARCHAR(255) NOT NULL DEFAULT '',
    test_type        VARCHAR(20) NOT NULL DEFAULT 'pure_tone'
                     CHECK (test_type IN ('pure_tone', 'speech', 'screening', 'home_check')),
    left_pta_db      NUMERIC(5, 1) NULL,
    right_pta_db     NUMERIC(5, 1) NULL,
    overall_severity VARCHAR(20) NOT NULL DEFAULT 'unknown'
                     CHECK (overall_severity IN (
                         'unknown', 'normal', 'mild', 'moderate',
                         'moderately_severe', 'severe', 'profound'
                     )),
    notes            TEXT NOT NULL DEFAULT '',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_frequency_thresholds (
    id           BIGSERIAL PRIMARY KEY,
    audiogram_id BIGINT NOT NULL REFERENCES hv_audiograms(id) ON DELETE CASCADE,
    ear          VARCHAR(10) NOT NULL CHECK (ear IN ('left', 'right')),
    conduction   VARCHAR(10) NOT NULL DEFAULT 'air' CHECK (conduction IN ('air', 'bone')),
    frequency_hz INTEGER NOT NULL CHECK (frequency_hz IN (125, 250, 500, 1000, 2000, 4000, 8000)),
    threshold_db INTEGER NOT NULL CHECK (threshold_db BETWEEN -10 AND 120),
    CONSTRAINT unique_threshold_per_ear_cond_freq
        UNIQUE (audiogram_id, ear, conduction, frequency_hz)
);

CREATE TABLE IF NOT EXISTS hv_hearing_devices (
    id                 BIGSERIAL PRIMARY KEY,
    owner_id           BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    name               VARCHAR(120) NOT NULL,
    manufacturer       VARCHAR(120) NOT NULL DEFAULT '',
    model_name         VARCHAR(120) NOT NULL DEFAULT '',
    device_type        VARCHAR(25) NOT NULL DEFAULT 'ric'
                       CHECK (device_type IN (
                           'bte', 'ric', 'ite', 'cic',
                           'cochlear_implant', 'earplugs', 'other'
                       )),
    ear_side           VARCHAR(15) NOT NULL DEFAULT 'bilateral'
                       CHECK (ear_side IN ('left', 'right', 'bilateral')),
    serial_number      VARCHAR(100) NOT NULL DEFAULT '',
    purchase_date      DATE NULL,
    warranty_expiry    DATE NULL,
    battery_type       VARCHAR(60) NOT NULL DEFAULT '',
    last_serviced_date DATE NULL,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    notes              TEXT NOT NULL DEFAULT '',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_listening_logs (
    id                  BIGSERIAL PRIMARY KEY,
    owner_id            BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    log_date            DATE NOT NULL,
    environment         VARCHAR(20) NOT NULL DEFAULT 'other'
                        CHECK (environment IN (
                            'concert', 'workplace', 'traffic',
                            'headphones', 'home', 'clinic', 'other'
                        )),
    duration_minutes    INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 1440),
    estimated_db        INTEGER NULL CHECK (estimated_db BETWEEN 20 AND 150),
    ear_protection_used BOOLEAN NOT NULL DEFAULT FALSE,
    tinnitus_level      SMALLINT NOT NULL DEFAULT 0 CHECK (tinnitus_level BETWEEN 0 AND 10),
    notes               TEXT NOT NULL DEFAULT '',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_clinical_documents (
    id                BIGSERIAL PRIMARY KEY,
    owner_id          BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    audiogram_id      BIGINT NULL REFERENCES hv_audiograms(id) ON DELETE SET NULL,
    title             VARCHAR(160) NOT NULL,
    doc_type          VARCHAR(20) NOT NULL DEFAULT 'audiogram_pdf'
                      CHECK (doc_type IN (
                          'audiogram_pdf', 'prescription', 'warranty', 'lab_report', 'other'
                      )),
    document_date     DATE NOT NULL,
    file              VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL DEFAULT '',
    file_size_bytes   BIGINT NOT NULL DEFAULT 0 CHECK (file_size_bytes >= 0),
    notes             TEXT NOT NULL DEFAULT '',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_appointments (
    id               BIGSERIAL PRIMARY KEY,
    owner_id         BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    title            VARCHAR(160) NOT NULL,
    category         VARCHAR(20) NOT NULL DEFAULT 'hearing'
                     CHECK (category IN ('hearing', 'eye', 'ent', 'device_service', 'general')),
    doctor_name      VARCHAR(160) NOT NULL DEFAULT '',
    clinic_name      VARCHAR(160) NOT NULL DEFAULT '',
    appointment_date DATE NOT NULL,
    appointment_time TIME NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'upcoming'
                     CHECK (status IN ('upcoming', 'completed', 'cancelled')),
    notes            TEXT NOT NULL DEFAULT '',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_health_reminders (
    id               BIGSERIAL PRIMARY KEY,
    owner_id         BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    appointment_id   BIGINT NULL REFERENCES hv_appointments(id) ON DELETE SET NULL,
    eye_care_id      BIGINT NULL REFERENCES hv_eye_care_records(id) ON DELETE SET NULL,
    audiogram_id     BIGINT NULL REFERENCES hv_audiograms(id) ON DELETE SET NULL,
    title            VARCHAR(160) NOT NULL,
    reminder_type    VARCHAR(20) NOT NULL DEFAULT 'checkup'
                     CHECK (reminder_type IN ('checkup', 'medication', 'device', 'protection', 'eye_care')),
    due_date         DATE NOT NULL,
    is_completed     BOOLEAN NOT NULL DEFAULT FALSE,
    notes            TEXT NOT NULL DEFAULT '',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hv_eye_care_records (
    id                  BIGSERIAL PRIMARY KEY,
    owner_id            BIGINT NOT NULL REFERENCES hv_users(id) ON DELETE CASCADE,
    title               VARCHAR(160) NOT NULL,
    last_checkup_date   DATE NOT NULL,
    next_checkup_date   DATE NULL,
    doctor_name         VARCHAR(160) NOT NULL DEFAULT '',
    clinic_name         VARCHAR(160) NOT NULL DEFAULT '',
    appointment_details VARCHAR(255) NOT NULL DEFAULT '',
    notes               TEXT NOT NULL DEFAULT '',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
