-- Performance indexes aligned with Hearing Vault API query patterns

CREATE INDEX IF NOT EXISTS idx_hv_audiograms_owner_date
    ON hv_audiograms (owner_id, test_date DESC);

CREATE INDEX IF NOT EXISTS idx_hv_audiograms_owner_severity
    ON hv_audiograms (owner_id, overall_severity);

CREATE INDEX IF NOT EXISTS idx_hv_thresholds_audiogram
    ON hv_frequency_thresholds (audiogram_id, ear, conduction, frequency_hz);

CREATE INDEX IF NOT EXISTS idx_hv_devices_owner_active
    ON hv_hearing_devices (owner_id, is_active);

CREATE INDEX IF NOT EXISTS idx_hv_devices_warranty_expiry
    ON hv_hearing_devices (owner_id, warranty_expiry)
    WHERE is_active = TRUE AND warranty_expiry IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_hv_logs_owner_date
    ON hv_listening_logs (owner_id, log_date DESC);

CREATE INDEX IF NOT EXISTS idx_hv_documents_owner_date
    ON hv_clinical_documents (owner_id, document_date DESC);

CREATE INDEX IF NOT EXISTS idx_hv_email_otps_lookup
    ON hv_email_otps (email, purpose, is_used, expires_at DESC);

CREATE INDEX IF NOT EXISTS idx_hv_appointments_owner_status_date
    ON hv_appointments (owner_id, status, appointment_date ASC);

CREATE INDEX IF NOT EXISTS idx_hv_reminders_owner_completed_due
    ON hv_health_reminders (owner_id, is_completed, due_date ASC);

CREATE INDEX IF NOT EXISTS idx_hv_eye_care_owner_last_date
    ON hv_eye_care_records (owner_id, last_checkup_date DESC);

CREATE INDEX IF NOT EXISTS idx_hv_profiles_user_id
    ON hv_user_profiles (user_id);

CREATE INDEX IF NOT EXISTS idx_hv_reminders_appointment_id
    ON hv_health_reminders (appointment_id)
    WHERE appointment_id IS NOT NULL;
