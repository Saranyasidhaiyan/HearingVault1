"""Domain models for Hearing Vault."""
import os
import uuid

from django.conf import settings
from django.core.validators import MaxValueValidator, MinValueValidator
from django.db import models

from .services import compute_pta, worst_severity


def document_upload_path(instance, filename: str) -> str:
    ext = os.path.splitext(filename)[1].lower()
    safe_name = f"{uuid.uuid4().hex}{ext}"
    return f"documents/user_{instance.owner_id}/{safe_name}"


class AudiogramRecord(models.Model):
    TEST_TYPE_CHOICES = [
        ("pure_tone", "Pure-Tone Audiometry"),
        ("speech", "Speech Audiometry"),
        ("screening", "Clinical Screening"),
        ("home_check", "Home Self-Check"),
    ]
    SEVERITY_CHOICES = [
        ("unknown", "Unknown"),
        ("normal", "Normal"),
        ("mild", "Mild"),
        ("moderate", "Moderate"),
        ("moderately_severe", "Moderately Severe"),
        ("severe", "Severe"),
        ("profound", "Profound"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="audiograms",
    )
    title = models.CharField(max_length=160)
    test_date = models.DateField()
    next_checkup_date = models.DateField(null=True, blank=True)
    clinic_name = models.CharField(max_length=160, blank=True, default="")
    audiologist_name = models.CharField(max_length=160, blank=True, default="")
    appointment_details = models.CharField(max_length=255, blank=True, default="")
    test_type = models.CharField(max_length=20, choices=TEST_TYPE_CHOICES, default="pure_tone")
    left_pta_db = models.DecimalField(max_digits=5, decimal_places=1, null=True, blank=True)
    right_pta_db = models.DecimalField(max_digits=5, decimal_places=1, null=True, blank=True)
    overall_severity = models.CharField(max_length=20, choices=SEVERITY_CHOICES, default="unknown")
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_audiograms"
        ordering = ["-test_date", "-created_at"]
        indexes = [
            models.Index(fields=["owner", "-test_date"]),
            models.Index(fields=["owner", "overall_severity"]),
        ]

    def recalculate_metrics(self, save: bool = True) -> None:
        thresholds = list(self.thresholds.all())
        self.left_pta_db = compute_pta(thresholds, ear="left", conduction="air")
        self.right_pta_db = compute_pta(thresholds, ear="right", conduction="air")
        self.overall_severity = worst_severity(self.left_pta_db, self.right_pta_db)
        if save:
            self.save(update_fields=["left_pta_db", "right_pta_db", "overall_severity", "updated_at"])

    def __str__(self) -> str:
        return f"{self.title} ({self.test_date})"


class FrequencyThreshold(models.Model):
    EAR_CHOICES = [
        ("left", "Left"),
        ("right", "Right"),
    ]
    CONDUCTION_CHOICES = [
        ("air", "Air"),
        ("bone", "Bone"),
    ]
    FREQUENCY_CHOICES = [
        (125, "125 Hz"),
        (250, "250 Hz"),
        (500, "500 Hz"),
        (1000, "1000 Hz"),
        (2000, "2000 Hz"),
        (4000, "4000 Hz"),
        (8000, "8000 Hz"),
    ]

    audiogram = models.ForeignKey(
        AudiogramRecord,
        on_delete=models.CASCADE,
        related_name="thresholds",
    )
    ear = models.CharField(max_length=10, choices=EAR_CHOICES)
    conduction = models.CharField(max_length=10, choices=CONDUCTION_CHOICES, default="air")
    frequency_hz = models.PositiveIntegerField(choices=FREQUENCY_CHOICES)
    threshold_db = models.IntegerField(
        validators=[MinValueValidator(-10), MaxValueValidator(120)]
    )

    class Meta:
        db_table = "hv_frequency_thresholds"
        ordering = ["ear", "conduction", "frequency_hz"]
        constraints = [
            models.UniqueConstraint(
                fields=["audiogram", "ear", "conduction", "frequency_hz"],
                name="unique_threshold_per_ear_cond_freq",
            )
        ]

    def __str__(self) -> str:
        return f"{self.ear} {self.conduction} {self.frequency_hz}Hz: {self.threshold_db} dB"


class HearingDevice(models.Model):
    DEVICE_TYPE_CHOICES = [
        ("bte", "Behind-the-Ear (BTE)"),
        ("ric", "Receiver-in-Canal (RIC)"),
        ("ite", "In-the-Ear (ITE)"),
        ("cic", "Completely-in-Canal (CIC)"),
        ("cochlear_implant", "Cochlear Implant"),
        ("earplugs", "Hearing Protection"),
        ("other", "Other"),
    ]
    EAR_SIDE_CHOICES = [
        ("left", "Left"),
        ("right", "Right"),
        ("bilateral", "Bilateral"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="devices",
    )
    name = models.CharField(max_length=120)
    manufacturer = models.CharField(max_length=120, blank=True, default="")
    model_name = models.CharField(max_length=120, blank=True, default="")
    device_type = models.CharField(max_length=25, choices=DEVICE_TYPE_CHOICES, default="ric")
    ear_side = models.CharField(max_length=15, choices=EAR_SIDE_CHOICES, default="bilateral")
    serial_number = models.CharField(max_length=100, blank=True, default="")
    purchase_date = models.DateField(null=True, blank=True)
    warranty_expiry = models.DateField(null=True, blank=True)
    battery_type = models.CharField(max_length=60, blank=True, default="")
    last_serviced_date = models.DateField(null=True, blank=True)
    is_active = models.BooleanField(default=True)
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_hearing_devices"
        ordering = ["-is_active", "name"]
        indexes = [models.Index(fields=["owner", "is_active"])]

    def __str__(self) -> str:
        return self.name


class ListeningLog(models.Model):
    ENVIRONMENT_CHOICES = [
        ("concert", "Concert / Live Music"),
        ("workplace", "Workplace / Industrial"),
        ("traffic", "Traffic / Commute"),
        ("headphones", "Headphones / Media"),
        ("home", "Home / Quiet"),
        ("clinic", "Clinic Visit"),
        ("other", "Other"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="listening_logs",
    )
    log_date = models.DateField()
    environment = models.CharField(max_length=20, choices=ENVIRONMENT_CHOICES, default="other")
    duration_minutes = models.PositiveIntegerField(
        validators=[MinValueValidator(1), MaxValueValidator(1440)]
    )
    estimated_db = models.PositiveIntegerField(
        null=True,
        blank=True,
        validators=[MinValueValidator(20), MaxValueValidator(150)],
    )
    ear_protection_used = models.BooleanField(default=False)
    tinnitus_level = models.PositiveSmallIntegerField(
        default=0,
        validators=[MinValueValidator(0), MaxValueValidator(10)],
    )
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_listening_logs"
        ordering = ["-log_date", "-created_at"]
        indexes = [models.Index(fields=["owner", "-log_date"])]

    def __str__(self) -> str:
        return f"{self.environment} ({self.log_date})"


class ClinicalDocument(models.Model):
    DOC_TYPE_CHOICES = [
        ("audiogram_pdf", "Audiogram Report"),
        ("prescription", "Prescription"),
        ("warranty", "Warranty Card"),
        ("lab_report", "Lab / ENT Report"),
        ("other", "Other"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="clinical_documents",
    )
    audiogram = models.ForeignKey(
        AudiogramRecord,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="documents",
    )
    title = models.CharField(max_length=160)
    doc_type = models.CharField(max_length=20, choices=DOC_TYPE_CHOICES, default="audiogram_pdf")
    document_date = models.DateField()
    file = models.FileField(upload_to=document_upload_path)
    original_filename = models.CharField(max_length=255, blank=True, default="")
    file_size_bytes = models.PositiveBigIntegerField(default=0)
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_clinical_documents"
        ordering = ["-document_date", "-created_at"]
        indexes = [models.Index(fields=["owner", "-document_date"])]

    def __str__(self) -> str:
        return self.title


class Appointment(models.Model):
    CATEGORY_CHOICES = [
        ("hearing", "Hearing Check-Up"),
        ("eye", "Eye Check-Up"),
        ("ent", "ENT Consultation"),
        ("device_service", "Device Service"),
        ("general", "General Check-Up"),
    ]
    STATUS_CHOICES = [
        ("upcoming", "Upcoming"),
        ("completed", "Completed"),
        ("cancelled", "Cancelled"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="appointments",
    )
    title = models.CharField(max_length=160)
    category = models.CharField(max_length=20, choices=CATEGORY_CHOICES, default="hearing")
    doctor_name = models.CharField(max_length=160, blank=True, default="")
    clinic_name = models.CharField(max_length=160, blank=True, default="")
    appointment_date = models.DateField()
    appointment_time = models.TimeField(null=True, blank=True)
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="upcoming")
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_appointments"
        ordering = ["appointment_date", "-created_at"]
        indexes = [
            models.Index(fields=["owner", "status", "appointment_date"]),
        ]

    def __str__(self) -> str:
        return f"{self.title} ({self.appointment_date} - {self.status})"


class HealthReminder(models.Model):
    TYPE_CHOICES = [
        ("checkup", "Check-Up"),
        ("medication", "Medication"),
        ("device", "Device Care"),
        ("protection", "Hearing Protection"),
        ("eye_care", "Eye Care"),
    ]

    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="health_reminders",
    )
    appointment = models.ForeignKey(
        Appointment,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="reminders",
    )
    eye_care_record = models.ForeignKey(
        "EyeCareRecord",
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="reminders",
    )
    audiogram = models.ForeignKey(
        AudiogramRecord,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="reminders",
    )
    title = models.CharField(max_length=160)
    reminder_type = models.CharField(max_length=20, choices=TYPE_CHOICES, default="checkup")
    due_date = models.DateField()
    is_completed = models.BooleanField(default=False)
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_health_reminders"
        ordering = ["is_completed", "due_date", "-created_at"]
        indexes = [
            models.Index(fields=["owner", "is_completed", "due_date"]),
        ]

    def __str__(self) -> str:
        return f"{self.title} (due {self.due_date})"


class EyeCareRecord(models.Model):
    owner = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="eye_care_records",
    )
    title = models.CharField(max_length=160)
    last_checkup_date = models.DateField()
    next_checkup_date = models.DateField(null=True, blank=True)
    doctor_name = models.CharField(max_length=160, blank=True, default="")
    clinic_name = models.CharField(max_length=160, blank=True, default="")
    appointment_details = models.CharField(max_length=255, blank=True, default="")
    notes = models.TextField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_eye_care_records"
        ordering = ["-last_checkup_date", "-created_at"]
        indexes = [
            models.Index(fields=["owner", "-last_checkup_date"]),
        ]

    def __str__(self) -> str:
        return f"{self.title} ({self.last_checkup_date})"
