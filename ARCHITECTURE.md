# Hearing Vault — Architecture Guide (MVVM + Layered Backend)

Hearing Vault separates concerns across three top-level directories:

- **`frontend/`** — Native Android (**Kotlin + Jetpack Compose + Material 3**) using **MVVM** with interface-backed Repositories, lifecycle-aware ViewModels, split Retrofit API services, and manual DI (`AppContainer` + `ViewModelProvider.Factory`).
- **`backend/`** — **Django 5 + Django REST Framework** layered into environment `settings/`, shared `core/`, thin HTTP `views.py`, business `services.py`, and query `repositories.py`.
- **`database/`** — **PostgreSQL 16** reference DDL, indexes, and ER diagram matching the Django ORM models.

```mermaid
flowchart LR
    subgraph Android["frontend/ (Android MVVM)"]
        UI["Compose Screens\n(ui/screens/)"]
        VM["ViewModels + StateFlow\n(ui/viewmodel/)"]
        Repo["Repositories\n(interface + Impl)"]
        API["Retrofit API Services\n(data/remote/api/)"]
        Store["SessionStore\n(EncryptedSharedPreferences)"]
        DI["DI Container\n(di/AppContainer)"]
    end

    subgraph Django["backend/ (DRF Layered)"]
        Views["Thin Views / ViewSets\n(views.py)"]
        Ser["Serializers\n(serializers.py)"]
        Svc["Services\n(services.py)"]
        BeRepo["Repositories\n(repositories.py)"]
        Core["core/\n(IsOwner, Pagination, Exceptions)"]
    end

    subgraph DB["database/ (PostgreSQL 16)"]
        PG[("hv_users, hv_audiograms,\nhv_frequency_thresholds,\nhv_hearing_devices,\nhv_listening_logs,\nhv_clinical_documents")]
    end

    UI -->|events| VM
    VM -->|StateFlow UiState| UI
    DI -.->|injects| VM
    VM --> Repo
    Repo --> API
    Repo --> Store
    API -->|HTTPS + JWT JSON| Views
    Views --> Core
    Views --> Ser
    Views --> Svc
    Views --> BeRepo
    Svc --> BeRepo
    BeRepo --> PG
```

## Full Directory Structure

```text
hearingvalut/
├── ARCHITECTURE.md
├── README.md
├── database/
│   ├── README.md                     # ER diagram & migration notes
│   ├── schema.sql                    # PostgreSQL 16 DDL + CHECK constraints
│   └── indexes.sql                   # Composite & partial performance indexes
├── backend/
│   ├── manage.py
│   ├── requirements.txt
│   ├── .env.example
│   ├── Dockerfile
│   ├── docker-compose.yml            # PostgreSQL 16 + Django API
│   ├── hearing_vault/
│   │   ├── asgi.py / wsgi.py / urls.py
│   │   └── settings/
│   │       ├── __init__.py           # Selects dev/prod via DJANGO_ENV
│   │       ├── base.py
│   │       ├── development.py
│   │       └── production.py
│   ├── core/                         # Shared infrastructure
│   │   ├── exceptions.py             # Uniform JSON error envelope
│   │   ├── pagination.py             # StandardPagination
│   │   ├── permissions.py            # IsOwner object-level isolation
│   │   └── views.py                  # HealthCheckView
│   ├── accounts/                     # Auth & user domain
│   │   ├── models.py                 # Custom email User model
│   │   ├── repositories.py           # UserRepository
│   │   ├── services.py               # AuthService (register/logout/password)
│   │   ├── serializers.py
│   │   ├── views.py                  # Thin auth endpoints
│   │   ├── urls.py
│   │   └── tests.py
│   └── vault/                        # Hearing health domain
│       ├── models.py                 # Audiogram, Threshold, Device, Log, Document
│       ├── repositories.py           # Owner-scoped queries & DashboardRepository
│       ├── services.py               # PTA, WHO grading, audiogram comparison
│       ├── serializers.py
│       ├── views.py                  # Thin ViewSets
│       ├── urls.py
│       ├── management/commands/seed_demo_data.py
│       └── tests.py
└── frontend/
    ├── settings.gradle.kts / build.gradle.kts / gradle.properties
    └── app/src/
        ├── main/java/com/hearingvault/app/
        │   ├── HearingVaultApp.kt
        │   ├── MainActivity.kt
        │   ├── di/
        │   │   ├── AppContainer.kt
        │   │   └── HearingVaultViewModelFactory.kt
        │   ├── data/
        │   │   ├── local/
        │   │   │   └── SessionStore.kt
        │   │   ├── model/
        │   │   │   ├── AuthModels.kt
        │   │   │   └── VaultModels.kt
        │   │   ├── remote/
        │   │   │   ├── api/
        │   │   │   │   ├── AuthApiService.kt
        │   │   │   │   ├── HealthApiService.kt
        │   │   │   │   └── VaultApiService.kt
        │   │   │   └── client/
        │   │   │       ├── AuthInterceptor.kt
        │   │   │       ├── NetworkModule.kt
        │   │   │       └── TokenAuthenticator.kt
        │   │   └── repository/
        │   │       ├── ApiResult.kt
        │   │       ├── AuthRepository.kt
        │   │       ├── AuthRepositoryImpl.kt
        │   │       ├── VaultRepository.kt
        │   │       └── VaultRepositoryImpl.kt
        │   ├── ui/
        │   │   ├── components/       # AudiogramChart, PtaTrendChart, CommonComponents
        │   │   ├── navigation/       # Routes, HearingVaultNavHost
        │   │   ├── screens/          # Pure declarative Compose UI screens
        │   │   │   ├── auth/         # LoginScreen, RegisterScreen
        │   │   │   ├── home/         # HomeScreen
        │   │   │   ├── audiograms/   # AudiogramsScreen, DetailScreen, EditorScreen
        │   │   │   ├── care/         # CareScreen (Devices, Logs, Documents)
        │   │   │   └── profile/      # ProfileScreen
        │   │   ├── theme/            # Color, Type, Theme
        │   │   └── viewmodel/        # Lifecycle-aware ViewModels + UiStates
        │   │       ├── AuthViewModel.kt
        │   │       ├── HomeViewModel.kt
        │   │       ├── AudiogramViewModel.kt
        │   │       ├── CareViewModel.kt
        │   │       └── ProfileViewModel.kt
        │   └── util/
        │       └── AudiogramUtils.kt
        └── test/java/com/hearingvault/app/
            ├── AudiogramUtilsTest.kt
            └── AuthViewModelTest.kt
```

## Layer Responsibilities

| Layer | Responsibility | Never Does |
|---|---|---|
| **Compose Screens** | Render immutable `UiState`, emit user events | Call Retrofit/OkHttp or manage JWT tokens |
| **ViewModels** | Hold `StateFlow<UiState>`, validate input, invoke repositories in `viewModelScope` | Reference `Context`/`Activity` or parse raw HTTP responses |
| **Repositories (Android)** | Abstract data access behind interfaces, map exceptions to `ApiResult`, coordinate `SessionStore` | Hold UI state |
| **API Services** | Declare cohesive Retrofit endpoints (`AuthApiService`, `VaultApiService`, `HealthApiService`) | Contain business logic |
| **Views (Django)** | Parse HTTP input, invoke serializers/services/repositories, return JSON | Embed raw ORM aggregation or PTA math |
| **Services (Django)** | Enforce business rules (JWT rotation, PTA, WHO severity, comparison deltas) | Know about HTTP status codes |
| **Repositories (Django)** | Encapsulate owner-scoped PostgreSQL queries and dashboard aggregates | Trust unauthenticated input |
