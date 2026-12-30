# Hearing Vault

Native **Android** hearing-health vault built with **Kotlin + Jetpack Compose (Material 3)**, powered by a **Django REST Framework** API and **PostgreSQL** database.

> Strict native stack: no Flutter, HTML, CSS, JavaScript, or React.

## Project Structure

See [ARCHITECTURE.md](ARCHITECTURE.md) for the full MVVM diagram, layer responsibilities, and complete file tree.

```text
hearingvalut/
├── ARCHITECTURE.md           # MVVM & layered backend architecture guide
├── database/                 # PostgreSQL 16 schema.sql, indexes.sql, ER diagram
├── backend/                  # Django 5 + DRF + SimpleJWT (settings/, core/, accounts/, vault/)
│   ├── core/                 # Shared IsOwner permission, pagination, health check, JSON errors
│   ├── accounts/             # User model, repository, AuthService, thin views
│   ├── vault/                # Domain models, repositories, audiology services, thin ViewSets
│   └── hearing_vault/settings/ # base.py, development.py, production.py
└── frontend/                 # Native Android Kotlin + Jetpack Compose (MVVM)
    └── app/src/main/java/com/hearingvault/app/
        ├── di/               # AppContainer & HearingVaultViewModelFactory
        ├── data/
        │   ├── local/        # EncryptedSharedPreferences SessionStore
        │   ├── model/        # DTO models
        │   ├── remote/api/   # AuthApiService, VaultApiService, HealthApiService
        │   ├── remote/client/# NetworkModule, AuthInterceptor, TokenAuthenticator
        │   └── repository/   # AuthRepository/Impl, VaultRepository/Impl, ApiResult
        └── ui/
            ├── components/   # Clinical Audiogram Canvas chart, PTA Trend chart, Material 3 widgets
            ├── navigation/   # Compose Navigation (lifecycle-aware ViewModels)
            ├── screens/      # Declarative Compose UI screens
            ├── theme/        # Audiology Teal palette, Left-Blue / Right-Red colors
            └── viewmodel/    # Auth, Home, Audiogram, Care, Profile ViewModels
```

## Quick Start — Backend (`backend/`)

### Option A: Docker Compose (Recommended — includes PostgreSQL 16)

```powershell
cd backend
copy .env.example .env
docker compose up --build
```

API will be live at `http://localhost:8000/api/v1/health/`.

To seed sample audiograms, devices, and listening logs:

```powershell
docker compose exec api python manage.py seed_demo_data
```

Demo credentials created by the seed command:
- **Email**: `demo@hearingvault.app`
- **Password**: `VaultDemo2026!`

### Option B: Local Python + PostgreSQL

```powershell
cd backend
python -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
copy .env.example .env   # edit POSTGRES_* values to match your local PostgreSQL server
python manage.py makemigrations accounts vault
python manage.py migrate
python manage.py seed_demo_data
python manage.py runserver 0.0.0.0:8000
```

Run backend tests:

```powershell
python manage.py test
```

## REST API Endpoints (`/api/v1/`)

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/health/` | API & PostgreSQL connectivity check |
| `POST` | `/auth/register/` | Create account & issue JWT pair |
| `POST` | `/auth/login/` | Login with email/password |
| `POST` | `/auth/refresh/` | Rotate JWT access/refresh tokens |
| `POST` | `/auth/logout/` | Blacklist refresh token |
| `GET, PATCH` | `/auth/me/` | View / update profile |
| `POST` | `/auth/change-password/` | Change password |
| `GET` | `/vault/summary/` | Dashboard KPIs, PTA trend, warranty alerts |
| `GET, POST` | `/vault/audiograms/` | List / search / filter / create audiograms (auto PTA + WHO severity) |
| `GET, PUT, PATCH, DELETE` | `/vault/audiograms/{id}/` | Retrieve / update / delete an audiogram |
| `GET` | `/vault/audiograms/{id}/compare/{other_id}/` | Frequency-by-frequency dB comparison |
| `GET, POST, PUT, PATCH, DELETE` | `/vault/devices/` | Hearing aids & ear protection CRUD |
| `GET, POST, PUT, PATCH, DELETE` | `/vault/logs/` | Listening exposure & tinnitus journal CRUD |
| `GET, POST, DELETE` | `/vault/documents/` | Multipart PDF/image report vault |
| `GET` | `/vault/documents/{id}/download/` | Authenticated document download |

## Quick Start — Native Android App (`frontend/`)

1. Open `frontend/` in **Android Studio** (or build via Gradle 8.9 + JDK 17 + Android SDK 35).
2. Run on an **Android Emulator** (`API 26+`):
   - Default API URL is already set to `http://10.0.2.2:8000/` (maps to host `localhost:8000`).
3. Run on a **physical Android phone**:
   - Tap **Server** on the Login screen (or **Profile → Configure & Test API URL**).
   - Enter your computer's LAN IP, e.g. `http://192.168.1.10:8000/`, then tap **Save & Test**.

Build from command line (PowerShell):

```powershell
cd frontend
gradle testDebugUnitTest assembleDebug
```
