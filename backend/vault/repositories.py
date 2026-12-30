"""Repository layer encapsulating all owner-scoped PostgreSQL queries."""
from datetime import timedelta

from django.db.models import Avg
from django.utils import timezone

from .models import (
    Appointment,
    AudiogramRecord,
    ClinicalDocument,
    EyeCareRecord,
    HealthReminder,
    HearingDevice,
    ListeningLog,
)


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


class AppointmentRepository:
    @staticmethod
    def list_for_owner(owner):
        return Appointment.objects.filter(owner=owner)


class ReminderRepository:
    @staticmethod
    def list_for_owner(owner):
        return HealthReminder.objects.filter(owner=owner)


class EyeCareRepository:
    @staticmethod
    def list_for_owner(owner):
        return EyeCareRecord.objects.filter(owner=owner)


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

        docs_qs = ClinicalDocument.objects.filter(owner=owner).order_by("-document_date", "-created_at")
        total_documents = docs_qs.count()

        # Appointments: upcoming check-ups & completed visits
        appts_qs = Appointment.objects.filter(owner=owner)
        upcoming_appts_qs = appts_qs.filter(status="upcoming", appointment_date__gte=today).order_by("appointment_date")
        completed_appts_qs = appts_qs.filter(status="completed").order_by("-appointment_date")

        upcoming_checkups = [
            {
                "id": a.id,
                "title": a.title,
                "category": a.category,
                "doctor_name": a.doctor_name,
                "clinic_name": a.clinic_name,
                "appointment_date": a.appointment_date.isoformat(),
                "appointment_time": a.appointment_time.strftime("%H:%M") if a.appointment_time else None,
                "status": a.status,
            }
            for a in upcoming_appts_qs[:5]
        ]

        completed_appointments = [
            {
                "id": a.id,
                "title": a.title,
                "category": a.category,
                "doctor_name": a.doctor_name,
                "clinic_name": a.clinic_name,
                "appointment_date": a.appointment_date.isoformat(),
                "appointment_time": a.appointment_time.strftime("%H:%M") if a.appointment_time else None,
                "status": a.status,
            }
            for a in completed_appts_qs[:5]
        ]

        # Pending health reminders
        pending_reminders_qs = HealthReminder.objects.filter(owner=owner, is_completed=False).order_by("due_date")
        pending_reminders = [
            {
                "id": r.id,
                "title": r.title,
                "reminder_type": r.reminder_type,
                "due_date": r.due_date.isoformat(),
                "is_completed": r.is_completed,
            }
            for r in pending_reminders_qs[:5]
        ]

        # Unified recent activities feed built from real DB records
        activities: list[dict] = []
        for rec in audiograms_qs[:4]:
            activities.append(
                {
                    "id": f"audiogram-{rec.id}",
                    "activity_type": "audiogram",
                    "title": rec.title,
                    "subtitle": f"Severity: {rec.overall_severity.replace('_', ' ').title()}",
                    "activity_date": rec.test_date.isoformat(),
                }
            )
        for appt in completed_appts_qs[:3]:
            activities.append(
                {
                    "id": f"appointment-{appt.id}",
                    "activity_type": "appointment",
                    "title": appt.title,
                    "subtitle": f"Completed • {appt.clinic_name or appt.category.title()}",
                    "activity_date": appt.appointment_date.isoformat(),
                }
            )
        for log in ListeningLog.objects.filter(owner=owner).order_by("-log_date", "-created_at")[:3]:
            prot_text = "Protected" if log.ear_protection_used else "Unprotected"
            activities.append(
                {
                    "id": f"log-{log.id}",
                    "activity_type": "log",
                    "title": f"{log.environment.title()} session ({log.duration_minutes} min)",
                    "subtitle": f"{prot_text} • Tinnitus {log.tinnitus_level}/10",
                    "activity_date": log.log_date.isoformat(),
                }
            )
        for doc in docs_qs[:3]:
            activities.append(
                {
                    "id": f"document-{doc.id}",
                    "activity_type": "document",
                    "title": doc.title,
                    "subtitle": doc.original_filename or "Clinical document uploaded",
                    "activity_date": doc.document_date.isoformat(),
                }
            )
        activities.sort(key=lambda item: item["activity_date"], reverse=True)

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
            "upcoming_checkups_count": upcoming_appts_qs.count(),
            "upcoming_checkups": upcoming_checkups,
            "completed_appointments_count": completed_appts_qs.count(),
            "completed_appointments": completed_appointments,
            "pending_reminders_count": pending_reminders_qs.count(),
            "pending_reminders": pending_reminders,
            "recent_activities": activities[:8],
        }
