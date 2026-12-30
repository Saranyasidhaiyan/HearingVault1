"""Shared health-check endpoint verifying API and PostgreSQL readiness."""
from django.db import connection
from django.db.utils import OperationalError
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView


class HealthCheckView(APIView):
    permission_classes = [permissions.AllowAny]

    def get(self, request):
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
