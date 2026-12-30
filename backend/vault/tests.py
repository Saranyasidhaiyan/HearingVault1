"""Unit and API tests for Hearing Vault audiograms, devices, logs, and isolation."""
from datetime import date, timedelta
from decimal import Decimal

from django.contrib.auth import get_user_model
from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import TestCase
from rest_framework import status
from rest_framework.test import APITestCase

from vault.services import classify_severity, compute_pta

User = get_user_model()


class AudiologyServiceTests(TestCase):
    def test_compute_pta_and_severity(self):
        thresholds = [
            {"ear": "left", "conduction": "air", "frequency_hz": 500, "threshold_db": 20},
            {"ear": "left", "conduction": "air", "frequency_hz": 1000, "threshold_db": 25},
            {"ear": "left", "conduction": "air", "frequency_hz": 2000, "threshold_db": 35},
            {"ear": "left", "conduction": "air", "frequency_hz": 4000, "threshold_db": 40},
            {"ear": "left", "conduction": "air", "frequency_hz": 8000, "threshold_db": 60},
        ]
        pta = compute_pta(thresholds, ear="left", conduction="air")
        self.assertEqual(pta, Decimal("30.0"))
        self.assertEqual(classify_severity(pta), "mild")
        self.assertEqual(classify_severity(25), "normal")
        self.assertEqual(classify_severity(50), "moderate")
        self.assertEqual(classify_severity(65), "moderately_severe")
        self.assertEqual(classify_severity(80), "severe")
        self.assertEqual(classify_severity(95), "profound")


class VaultAPITests(APITestCase):
    def setUp(self):
        self.user = User.objects.create_user(
            email="owner@example.com",
            full_name="Owner User",
            password="StrongPassword!123",
        )
        self.other = User.objects.create_user(
            email="other@example.com",
            full_name="Other User",
            password="StrongPassword!123",
        )
        self.client.force_authenticate(user=self.user)

    def _audiogram_payload(self, title: str, test_date: str, left_base: int, right_base: int):
        thresholds = []
        for freq in (500, 1000, 2000, 4000):
            thresholds.append({"ear": "left", "conduction": "air", "frequency_hz": freq, "threshold_db": left_base})
            thresholds.append({"ear": "right", "conduction": "air", "frequency_hz": freq, "threshold_db": right_base})
        return {
            "title": title,
            "test_date": test_date,
            "clinic_name": "Test Clinic",
            "test_type": "pure_tone",
            "thresholds": thresholds,
        }

    def test_create_compare_and_summary(self):
        res1 = self.client.post(
            "/api/v1/vault/audiograms/",
            self._audiogram_payload("Baseline", str(date.today() - timedelta(days=90)), 20, 15),
            format="json",
        )
        self.assertEqual(res1.status_code, status.HTTP_201_CREATED)
        self.assertEqual(res1.data["left_pta_db"], 20.0)
        self.assertEqual(res1.data["overall_severity"], "normal")

        res2 = self.client.post(
            "/api/v1/vault/audiograms/",
            self._audiogram_payload("Follow-up", str(date.today()), 30, 20),
            format="json",
        )
        self.assertEqual(res2.status_code, status.HTTP_201_CREATED)
        self.assertEqual(res2.data["overall_severity"], "mild")

        cmp_res = self.client.get(
            f"/api/v1/vault/audiograms/{res1.data['id']}/compare/{res2.data['id']}/"
        )
        self.assertEqual(cmp_res.status_code, status.HTTP_200_OK)
        self.assertEqual(cmp_res.data["left_pta_delta_db"], 10.0)
        self.assertEqual(cmp_res.data["right_pta_delta_db"], 5.0)

        summary = self.client.get("/api/v1/vault/summary/")
        self.assertEqual(summary.status_code, status.HTTP_200_OK)
        self.assertEqual(summary.data["total_audiograms"], 2)
        self.assertEqual(len(summary.data["pta_trend"]), 2)

    def test_owner_isolation(self):
        res = self.client.post(
            "/api/v1/vault/audiograms/",
            self._audiogram_payload("Private Record", str(date.today()), 25, 25),
            format="json",
        )
        record_id = res.data["id"]

        dev_res = self.client.post(
            "/api/v1/vault/devices/",
            {"name": "User A Aid", "device_type": "ric", "ear_side": "left"},
            format="json",
        )
        device_id = dev_res.data["id"]

        log_res = self.client.post(
            "/api/v1/vault/logs/",
            {
                "log_date": str(date.today()),
                "environment": "workplace",
                "duration_minutes": 45,
                "estimated_db": 72,
                "ear_protection_used": True,
                "tinnitus_level": 1,
            },
            format="json",
        )
        log_id = log_res.data["id"]

        # Switch to second independent user
        self.client.force_authenticate(user=self.other)

        # User B cannot see User A's records in list, detail, update, delete, or compare
        self.assertEqual(self.client.get("/api/v1/vault/audiograms/").data["count"], 0)
        self.assertEqual(self.client.get(f"/api/v1/vault/audiograms/{record_id}/").status_code, status.HTTP_404_NOT_FOUND)
        self.assertEqual(
            self.client.patch(f"/api/v1/vault/audiograms/{record_id}/", {"title": "Hijack"}, format="json").status_code,
            status.HTTP_404_NOT_FOUND,
        )
        self.assertEqual(self.client.delete(f"/api/v1/vault/audiograms/{record_id}/").status_code, status.HTTP_404_NOT_FOUND)

        self.assertEqual(self.client.get("/api/v1/vault/devices/").data["count"], 0)
        self.assertEqual(self.client.get(f"/api/v1/vault/devices/{device_id}/").status_code, status.HTTP_404_NOT_FOUND)
        self.assertEqual(self.client.delete(f"/api/v1/vault/devices/{device_id}/").status_code, status.HTTP_404_NOT_FOUND)

        self.assertEqual(self.client.get("/api/v1/vault/logs/").data["count"], 0)
        self.assertEqual(self.client.get(f"/api/v1/vault/logs/{log_id}/").status_code, status.HTTP_404_NOT_FOUND)
        self.assertEqual(self.client.delete(f"/api/v1/vault/logs/{log_id}/").status_code, status.HTTP_404_NOT_FOUND)

        # User B's dashboard summary must reflect zero of User A's data
        summary_b = self.client.get("/api/v1/vault/summary/").data
        self.assertEqual(summary_b["total_audiograms"], 0)
        self.assertEqual(summary_b["active_devices"], 0)
        self.assertEqual(summary_b["logs_last_30_days"], 0)
        self.assertIsNone(summary_b["latest_audiogram"])

        # User B cannot compare against User A's audiogram
        b_rec = self.client.post(
            "/api/v1/vault/audiograms/",
            self._audiogram_payload("User B Record", str(date.today()), 15, 15),
            format="json",
        )
        self.assertEqual(
            self.client.get(f"/api/v1/vault/audiograms/{b_rec.data['id']}/compare/{record_id}/").status_code,
            status.HTTP_404_NOT_FOUND,
        )

    def test_unauthenticated_requests_are_rejected(self):
        self.client.force_authenticate(user=None)
        for endpoint in (
            "/api/v1/vault/summary/",
            "/api/v1/vault/audiograms/",
            "/api/v1/vault/devices/",
            "/api/v1/vault/logs/",
            "/api/v1/vault/documents/",
            "/api/v1/auth/me/",
        ):
            self.assertEqual(self.client.get(endpoint).status_code, status.HTTP_401_UNAUTHORIZED)

    def test_device_and_log_crud(self):
        dev_res = self.client.post(
            "/api/v1/vault/devices/",
            {
                "name": "Daily RIC",
                "manufacturer": "Oticon",
                "model_name": "Intent 2",
                "device_type": "ric",
                "ear_side": "bilateral",
                "warranty_expiry": str(date.today() + timedelta(days=30)),
            },
            format="json",
        )
        self.assertEqual(dev_res.status_code, status.HTTP_201_CREATED)

        log_res = self.client.post(
            "/api/v1/vault/logs/",
            {
                "log_date": str(date.today()),
                "environment": "concert",
                "duration_minutes": 90,
                "estimated_db": 98,
                "ear_protection_used": True,
                "tinnitus_level": 2,
            },
            format="json",
        )
        self.assertEqual(log_res.status_code, status.HTTP_201_CREATED)

        summary = self.client.get("/api/v1/vault/summary/")
        self.assertEqual(summary.data["active_devices"], 1)
        self.assertEqual(len(summary.data["upcoming_warranties"]), 1)
        self.assertEqual(summary.data["protected_percent_30_days"], 100)

    def test_document_isolation_and_protected_download(self):
        pdf = SimpleUploadedFile("report.pdf", b"%PDF-1.4 demo", content_type="application/pdf")
        audiogram = self.client.post(
            "/api/v1/vault/audiograms/",
            self._audiogram_payload("Owner Audio", str(date.today()), 20, 20),
            format="json",
        )
        upload = self.client.post(
            "/api/v1/vault/documents/",
            {
                "title": "Private PDF",
                "doc_type": "audiogram_pdf",
                "document_date": str(date.today()),
                "audiogram": audiogram.data["id"],
                "file": pdf,
            },
            format="multipart",
        )
        self.assertEqual(upload.status_code, status.HTTP_201_CREATED)
        doc_id = upload.data["id"]

        # Switch to User B
        self.client.force_authenticate(user=self.other)
        self.assertEqual(self.client.get("/api/v1/vault/documents/").data["count"], 0)
        self.assertEqual(
            self.client.get(f"/api/v1/vault/documents/{doc_id}/download/").status_code,
            status.HTTP_404_NOT_FOUND,
        )
        self.assertEqual(
            self.client.delete(f"/api/v1/vault/documents/{doc_id}/").status_code,
            status.HTTP_404_NOT_FOUND,
        )
        # User B cannot attach their file to User A's audiogram
        pdf_b = SimpleUploadedFile("b.pdf", b"%PDF-1.4 b", content_type="application/pdf")
        bad_link = self.client.post(
            "/api/v1/vault/documents/",
            {
                "title": "Cross-User Link",
                "doc_type": "audiogram_pdf",
                "document_date": str(date.today()),
                "audiogram": audiogram.data["id"],
                "file": pdf_b,
            },
            format="multipart",
        )
        self.assertEqual(bad_link.status_code, status.HTTP_400_BAD_REQUEST)
