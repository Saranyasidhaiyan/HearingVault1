"""Thin DRF ViewSets delegating queries to repositories and logic to services."""
import os

from django.http import FileResponse
from rest_framework import permissions, status, viewsets
from rest_framework.decorators import action
from rest_framework.parsers import FormParser, JSONParser, MultiPartParser
from rest_framework.response import Response
from rest_framework.views import APIView

from core.permissions import IsOwner
from .repositories import (
    AppointmentRepository,
    AudiogramRepository,
    DashboardRepository,
    DeviceRepository,
    DocumentRepository,
    EyeCareRepository,
    ListeningLogRepository,
    ReminderRepository,
)
from .serializers import (
    AppointmentSerializer,
    AudiogramRecordSerializer,
    ClinicalDocumentSerializer,
    EyeCareRecordSerializer,
    HealthReminderSerializer,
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
        return AudiogramRepository.list_for_owner(self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)

    @action(detail=True, methods=["get"], url_path=r"compare/(?P<other_id>\d+)")
    def compare(self, request, pk=None, other_id=None):
        base_record = self.get_object()
        other_record = AudiogramRepository.get_for_owner(request.user, int(other_id))
        if other_record is None:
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
        return DeviceRepository.list_for_owner(self.request.user)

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
        return ListeningLogRepository.list_for_owner(self.request.user)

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
        return DocumentRepository.list_for_owner(self.request.user)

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
        return FileResponse(open(doc.file.path, "rb"), as_attachment=True, filename=filename)


class AppointmentViewSet(viewsets.ModelViewSet):
    serializer_class = AppointmentSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    filterset_fields = ["category", "status"]
    search_fields = ["title", "doctor_name", "clinic_name", "notes"]
    ordering_fields = ["appointment_date", "created_at"]
    ordering = ["appointment_date", "-created_at"]

    def get_queryset(self):
        return AppointmentRepository.list_for_owner(self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)


class HealthReminderViewSet(viewsets.ModelViewSet):
    serializer_class = HealthReminderSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    filterset_fields = ["reminder_type", "is_completed"]
    search_fields = ["title", "notes"]
    ordering_fields = ["due_date", "created_at"]
    ordering = ["is_completed", "due_date"]

    def get_queryset(self):
        return ReminderRepository.list_for_owner(self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)


class EyeCareRecordViewSet(viewsets.ModelViewSet):
    serializer_class = EyeCareRecordSerializer
    permission_classes = [permissions.IsAuthenticated, IsOwner]
    search_fields = ["title", "doctor_name", "clinic_name", "appointment_details", "notes"]
    ordering_fields = ["last_checkup_date", "next_checkup_date", "created_at"]
    ordering = ["-last_checkup_date", "-created_at"]

    def get_queryset(self):
        return EyeCareRepository.list_for_owner(self.request.user)

    def perform_create(self, serializer):
        serializer.save(owner=self.request.user)


class DashboardSummaryView(APIView):
    permission_classes = [permissions.IsAuthenticated]

    def get(self, request):
        return Response(DashboardRepository.build_summary(request.user))


class CheckupHistoryView(APIView):
    """Unified chronological history of eye care, hearing care, and past appointments."""

    permission_classes = [permissions.IsAuthenticated]

    def get(self, request):
        user = request.user
        category_filter = request.query_params.get("category", "all").strip().lower()
        entries: list[dict] = []

        if category_filter in ("all", "eye"):
            for rec in EyeCareRepository.list_for_owner(user):
                entries.append(
                    {
                        "id": f"eye-{rec.id}",
                        "category": "eye",
                        "title": rec.title,
                        "date": rec.last_checkup_date.isoformat(),
                        "status": "completed",
                        "provider": rec.doctor_name or rec.clinic_name,
                        "notes": rec.notes,
                    }
                )

        if category_filter in ("all", "hearing"):
            for rec in AudiogramRepository.list_for_owner(user):
                entries.append(
                    {
                        "id": f"hearing-{rec.id}",
                        "category": "hearing",
                        "title": rec.title,
                        "date": rec.test_date.isoformat(),
                        "status": "completed",
                        "provider": rec.audiologist_name or rec.clinic_name,
                        "notes": rec.notes,
                    }
                )

        if category_filter in ("all", "appointment"):
            for appt in AppointmentRepository.list_for_owner(user).filter(
                status__in=["completed", "cancelled"]
            ):
                entries.append(
                    {
                        "id": f"appointment-{appt.id}",
                        "category": "appointment",
                        "title": appt.title,
                        "date": appt.appointment_date.isoformat(),
                        "status": appt.status,
                        "provider": appt.doctor_name or appt.clinic_name,
                        "notes": appt.notes,
                    }
                )

        entries.sort(key=lambda item: item["date"], reverse=True)
        return Response({"count": len(entries), "results": entries})
