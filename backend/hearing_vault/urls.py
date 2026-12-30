"""Root URL configuration for Hearing Vault REST API."""
from django.db import connection
from django.db.utils import OperationalError
from django.urls import include, path
from rest_framework.decorators import api_view, permission_classes
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework import status


@api_view(["GET"])
@permission_classes([AllowAny])
def health_check(request):
    """Verify API availability and PostgreSQL connectivity."""
    try:
        with connection.cursor() as cursor:
            cursor.execute("SELECT 1;")
            cursor.fetchone()
        db_status = "ok"
        http_status = status.HTTP_200_OK
    except OperationalError:
        db_status = "unavailable"
        http_status = status.HTTP_503_SERVICE_UNAVAILABLE

    return Response(
        {
            "service": "hearing-vault-api",
            "status": "ok" if db_status == "ok" else "degraded",
            "database": db_status,
        },
        status=http_status,
    )


urlpatterns = [
    path("api/v1/health/", health_check, name="health-check"),
    path("api/v1/auth/", include("accounts.urls")),
    path("api/v1/vault/", include("vault.urls")),
]
