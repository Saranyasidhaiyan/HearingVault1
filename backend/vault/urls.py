from django.urls import include, path
from rest_framework.routers import DefaultRouter

from .views import (
    AudiogramRecordViewSet,
    ClinicalDocumentViewSet,
    DashboardSummaryView,
    HearingDeviceViewSet,
    ListeningLogViewSet,
)

router = DefaultRouter()
router.register(r"audiograms", AudiogramRecordViewSet, basename="audiogram")
router.register(r"devices", HearingDeviceViewSet, basename="device")
router.register(r"logs", ListeningLogViewSet, basename="log")
router.register(r"documents", ClinicalDocumentViewSet, basename="document")

urlpatterns = [
    path("summary/", DashboardSummaryView.as_view(), name="vault-summary"),
    path("", include(router.urls)),
]
