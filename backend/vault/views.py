"""DRF ViewSets and dashboard summary endpoint for Hearing Vault."""
from datetime import timedelta
import os

from django.db.models import Avg
from django.http import FileResponse
from django.utils import timezone
from rest_framework import permissions, status, viewsets
from rest_framework.decorators import action
from rest_framework.parsers import FormParser, JSONParser, MultiPartParser
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import AudiogramRecord, ClinicalDocument, HearingDevice, ListeningLog
from .permissions import IsOwner
from .serializers import (
    AudiogramRecordSerializer,
    ClinicalDocumentSerializer,
    HearingDeviceSerializer,
    ListeningLogSerializer,
)
from .services import compare_audiograms


class AudiogramRecordViewSet(viewsets.ModelViewSet):
    serializer_class = AudiogramRecordSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    filterset_fields = ["test_type", "overall_severity"]
    search_fields = ["title", "clinic_name", "audiologist_name", "notes"]
    ordering_fields = ["test_date", "created_at", "left_pta_db", "right_pta_db"]
    ordering = ["-test_date", "-created_at"]

    def get_queryset(self):
        return (
            AudiogramRecord.objects.filter(owner=self.request.user)
            .prefetch_related("thresholds", "documents")
        )

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)

    @action(
        detail=True,
        methods=["get"],
        url_path=r"compare/(?P<other_id>\d+)",
    )
    def compare(self, request, pk=None, other_id=None):
        """Compare this audiogram record against another owned audiogram."""
        base_record = self.get_object()
        try:
            other_record = (
                AudiogramRecord.objects.filter(owner=request.user)
                .prefetch_related("thresholds")
                .get(pk=other_id)
            )
        except AudiogramRecord.DoesNotExist:
            return Response(
                {"status_code": 404, "message": "Comparison audiogram not found."},
                status=status.HTTP_404_NOT_FOUND,
            )
        return Response(compare_audiograms(base_record, other_record))


class HearingDeviceViewSet(viewsets.ModelViewSet):
    serializer_class = HearingDeviceSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    filterset_fields = ["device_type", "ear_side", "is_active"]
    search_fields = ["name", "manufacturer", "model_name", "serial_number"]
    ordering_fields = ["name", "purchase_date", "warranty_expiry", "created_at"]
    ordering = ["-is_active", "name"]

    def get_queryset(self):
        return HearingDevice.objects.filter(owner=self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)


class ListeningLogViewSet(viewsets.ModelViewSet):
    serializer_class = ListeningLogSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    filterset_fields = ["environment", "ear_protection_used"]
    search_fields = ["notes"]
    ordering_fields = ["log_date", "estimated_db", "tinnitus_level", "duration_minutes"]
    ordering = ["-log_date", "-created_at"]

    def get_queryset(self):
        return ListeningLog.objects.filter(owner=self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)


class ClinicalDocumentViewSet(viewsets.ModelViewSet):
    serializer_class = ClinicalDocumentSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    parser_classes = [MultiPartParser, FormParser, JSONParser]
    filterset_fields = ["doc_type", "audiogram"]
    search_fields = ["title", "original_filename", "notes"]
    ordering_fields = ["document_date", "created_at", "file_size_bytes"]
    ordering = ["-document_date", "-created_at"]

    def get_queryset(self):
        return (
            ClinicalDocument.objects.filter(owner=self.request.user)
            .select_related("audiogram")
        )

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)

    def perform_destroy(self, instance):
        if instance.file:
            instance.file.delete(save=False)
        instance.delete()

    @action(detail=True, methods=["get"], url_path="download")
    def download(self, request, pk=None):
        doc = self.get_object()
        if not doc.file or not os.path.exists(doc.file.path):
            return Response(
                {"status_code": 404, "message": "Document file not found on server."},
                status=status.HTTP_404_NOT_FOUND,
            )
        filename = doc.original_filename or os.path.basename(doc.file.name)
        return FileResponse(
            open(doc.file.path, "rb"),
            as_attachment=True,
            filename=filename,
        )


class DashboardSummaryView(APIView):
    permission_classes = [permissions.IsAuthenticated]

    def get(self, request):
        user = request.user
        today = timezone.localdate()
        thirty_days_ago = today - timedelta(days=30)
        ninety_days_ahead = today + timedelta(days=90)

        audiograms_qs = AudiogramRecord.objects.filter(owner=user).order_by("-test_date", "-created_at")
        total_audiograms = audiograms_qs.count()
        latest = audiograms_qs.first()

        latest_payload = None
        if latest:
            latest_payload = {
                "id": latest.id,
                "title": latest.title,
                "test_date": latest.test_date.isoformat(),
                "clinic_name": latest.clinic_name,
                "left_pta_db": float(latest.left_pta_db) if latest.left_pta_db is not None else None,
                "right_pta_db": float(latest.right_pta_db) if latest.right_pta_db is not None else None,
                "overall_severity": latest.overall_severity,
            }

        trend = [
            {
                "id": rec.id,
                "title": rec.title,
                "test_date": rec.test_date.isoformat(),
                "left_pta_db": float(rec.left_pta_db) if rec.left_pta_db is not None else None,
                "right_pta_db": float(rec.right_pta_db) if rec.right_pta_db is not None else None,
            }
            for rec in reversed(list(audiograms_qs[:10]))
        ]

        devices_qs = HearingDevice.objects.filter(owner=user)
        active_devices = devices_qs.filter(is_active=True).count()
        upcoming_warranties = list(
            devices_qs.filter(
                is_active=True,
                warranty_expiry__isnull=False,
                warranty_expiry__gte=today,
                warranty_expiry__lte=ninety_days_ahead,
            )
            .order_by("warranty_expiry")
            .values("id", "name", "ear_side", "warranty_expiry")[:5]
        )
        for item in upcoming_warranties:
            item["warranty_expiry"] = item["warranty_expiry"].isoformat()

        logs_30d = ListeningLog.objects.filter(owner=user, log_date__gte=thirty_days_ago)
        log_count_30d = logs_30d.count()
        protected_count_30d = logs_30d.filter(ear_protection_used=True).count()
        protected_pct = round((protected_count_30d / log_count_30d) * 100) if log_count_30d else 0
        avg_tinnitus = logs_30d.aggregate(avg=Avg("tinnitus_level"))["avg"]
        avg_db = logs_30d.aggregate(avg=Avg("estimated_db"))["avg"]

        total_documents = ClinicalDocument.objects.filter(owner=user).count()

        return Response(
            {
                "total_audiograms": total_audiograms,
                "latest_audiogram": latest_payload,
                "pta_trend": trend,
                "active_devices": active_devices,
                "upcoming_warranties": upcoming_warranties,
                "logs_last_30_days": log_count_30d,
                "protected_percent_30_days": protected_pct,
                "avg_tinnitus_30_days": round(float(avg_tinnitus), 1) if avg_tinnitus is not None else 0.0,
                "avg_estimated_db_30_days": round(float(avg_db), 1) if avg_db is not None else None,
                "total_documents": total_documents,
            }
        )
