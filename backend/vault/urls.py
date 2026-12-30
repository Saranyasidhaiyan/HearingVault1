from django.urls import include, path
from rest_framework.routers import DefaultRouter

from .views import (
    AppointmentViewSet,
    AudiogramRecordViewSet,
    CheckupHistoryView,
    ClinicalDocumentViewSet,
    DashboardSummaryView,
    EyeCareRecordViewSet,
    HealthReminderViewSet,
    HearingDeviceViewSet,
    ListeningLogViewSet,
)

router = DefaultRouter()
router.register(r"audiograms", AudiogramRecordViewSet, basename="audiogram")
router.register(r"devices", HearingDeviceViewSet, basename="device")
router.register(r"logs", ListeningLogViewSet, basename="log")
router.register(r"documents", ClinicalDocumentViewSet, basename="document")
router.register(r"appointments", AppointmentViewSet, basename="appointment")
router.register(r"reminders", HealthReminderViewSet, basename="reminder")
router.register(r"eye-care", EyeCareRecordViewSet, basename="eye-care")

urlpatterns = [
    path("summary/", DashboardSummaryView.as_view(), name="vault-summary"),
    path("history/", CheckupHistoryView.as_view(), name="vault-history"),
    path("", include(router.urls)),
]
