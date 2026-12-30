"""Root URL configuration for Hearing Vault REST API."""
from django.urls import include, path

from core.views import HealthCheckView

urlpatterns = [
    path("api/v1/health/", HealthCheckView.as_view(), name="health-check"),
    path("api/v1/auth/", include("accounts.urls")),
    path("api/v1/vault/", include("vault.urls")),
]
