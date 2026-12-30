# Hearing Vault — PostgreSQL Database Layer

This folder documents the relational schema, constraints, and indexes used by the Django REST API (`backend/`).

## Entity-Relationship Diagram

```mermaid
erDiagram
    hv_users ||--o{ hv_audiograms : owns
    hv_users ||--o{ hv_hearing_devices : owns
    hv_users ||--o{ hv_listening_logs : owns
    hv_users ||--o{ hv_clinical_documents : owns
    hv_audiograms ||--o{ hv_frequency_thresholds : contains
    hv_audiograms |o--o{ hv_clinical_documents : attaches

    hv_users {
        bigint id PK
        varchar email UK
        varchar full_name
        date date_of_birth
        varchar preferred_unit
    }
    hv_audiograms {
        bigint id PK
        bigint owner_id FK
        varchar title
        date test_date
        decimal left_pta_db
        decimal right_pta_db
        varchar overall_severity
    }
    hv_frequency_thresholds {
        bigint id PK
        bigint audiogram_id FK
        varchar ear
        varchar conduction
        int frequency_hz
        int threshold_db
    }
    hv_hearing_devices {
        bigint id PK
        bigint owner_id FK
        varchar name
        varchar device_type
        varchar ear_side
        date warranty_expiry
        boolean is_active
    }
    hv_listening_logs {
        bigint id PK
        bigint owner_id FK
        date log_date
        varchar environment
        int duration_minutes
        int estimated_db
        boolean ear_protection_used
        smallint tinnitus_level
    }
    hv_clinical_documents {
        bigint id PK
        bigint owner_id FK
        bigint audiogram_id FK
        varchar title
        varchar doc_type
        date document_date
        bigint file_size_bytes
    }
```

## Files

- [schema.sql](schema.sql) — Complete PostgreSQL 16 DDL matching Django models and `CHECK` constraints.
- [indexes.sql](indexes.sql) — Composite and partial indexes for user-scoped queries and warranty alerts.

## Applying via Django (Recommended)

```powershell
cd ..\backend
python manage.py makemigrations accounts vault
python manage.py migrate
```
