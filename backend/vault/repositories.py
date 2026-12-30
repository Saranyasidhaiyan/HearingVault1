"""Repository layer encapsulating all owner-scoped PostgreSQL queries."""
from datetime import timedelta

from django.db.models import Avg
from django.utils import timezone

from .models import AudiogramRecord, ClinicalDocument, HearingDevice, ListeningLog


class AudiogramRepository:
    @staticmethod
    def list_for_owner(owner):
        return (
            AudiogramRecord.objects.filter(owner=owner)
            .prefetch_related("thresholds", "documents")
        )

    @staticmethod
    def get_for_owner(owner, pk: int):
        return (
            AudiogramRecord.objects.filter(owner=owner)
            .prefetch_related("thresholds")
            .filter(pk=pk)
            .first()
        )


class DeviceRepository:
    @staticmethod
    def list_for_owner(owner):
        return HearingDevice.objects.filter(owner=owner)


class ListeningLogRepository:
    @staticmethod
    def list_for_owner(owner):
        return ListeningLog.objects.filter(owner=owner)


class DocumentRepository:
    @staticmethod
    def list_for_owner(owner):
        return ClinicalDocument.objects.filter(owner=owner).select_related("audiogram")


class DashboardRepository:
    @staticmethod
    def build_summary(owner) -> dict:
        today = timezone.localdate()
        thirty_days_ago = today - timedelta(days=30)
        ninety_days_ahead = today + timedelta(days=90)

        audiograms_qs = AudiogramRecord.objects.filter(owner=owner).order_by("-test_date", "-created_at")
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

        devices_qs = HearingDevice.objects.filter(owner=owner)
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

        logs_30d = ListeningLog.objects.filter(owner=owner, log_date__gte=thirty_days_ago)
        log_count_30d = logs_30d.count()
        protected_count_30d = logs_30d.filter(ear_protection_used=True).count()
        protected_pct = round((protected_count_30d / log_count_30d) * 100) if log_count_30d else 0
        avg_tinnitus = logs_30d.aggregate(avg=Avg("tinnitus_level"))["avg"]
        avg_db = logs_30d.aggregate(avg=Avg("estimated_db"))["avg"]

        total_documents = ClinicalDocument.objects.filter(owner=owner).count()

        return {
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
