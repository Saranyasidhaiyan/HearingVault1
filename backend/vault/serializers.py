"""Serializers for Audiograms, Frequency Thresholds, Devices, Logs, and Documents."""
import os

from django.conf import settings
from django.db import transaction
from rest_framework import serializers

from .models import (
    Appointment,
    AudiogramRecord,
    ClinicalDocument,
    EyeCareRecord,
    FrequencyThreshold,
    HealthReminder,
    HearingDevice,
    ListeningLog,
)

ALLOWED_UPLOAD_EXTENSIONS = {".pdf", ".jpg", ".jpeg", ".png", ".webp"}


class FrequencyThresholdSerializer(serializers.ModelSerializer):
    class Meta:
        model = FrequencyThreshold
        fields = ["id", "ear", "conduction", "frequency_hz", "threshold_db"]
        read_only_fields = ["id"]


class AudiogramRecordSerializer(serializers.ModelSerializer):
    thresholds = FrequencyThresholdSerializer(many=True, required=False)
    left_pta_db = serializers.FloatField(read_only=True, allow_null=True)
    right_pta_db = serializers.FloatField(read_only=True, allow_null=True)
    document_count = serializers.IntegerField(source="documents.count", read_only=True)

    class Meta:
        model = AudiogramRecord
        fields = [
            "id",
            "title",
            "test_date",
            "next_checkup_date",
            "clinic_name",
            "audiologist_name",
            "appointment_details",
            "test_type",
            "left_pta_db",
            "right_pta_db",
            "overall_severity",
            "notes",
            "thresholds",
            "document_count",
            "created_at",
            "updated_at",
        ]
        read_only_fields = [
            "id",
            "left_pta_db",
            "right_pta_db",
            "overall_severity",
            "document_count",
            "created_at",
            "updated_at",
        ]

    def validate_thresholds(self, items):
        seen = set()
        for item in items:
            key = (item["ear"], item.get("conduction", "air"), item["frequency_hz"])
            if key in seen:
                raise serializers.ValidationError(
                    f"Duplicate threshold for {key[0]} {key[1]} {key[2]} Hz."
                )
            seen.add(key)
        return items

    @transaction.atomic
    def create(self, validated_data):
        thresholds_data = validated_data.pop("thresholds", [])
        record = AudiogramRecord.objects.create(**validated_data)
        if thresholds_data:
            FrequencyThreshold.objects.bulk_create(
                [FrequencyThreshold(audiogram=record, **item) for item in thresholds_data]
            )
        record.recalculate_metrics(save=True)
        return record

    @transaction.atomic
    def update(self, instance, validated_data):
        thresholds_data = validated_data.pop("thresholds", None)
        for attr, value in validated_data.items():
            setattr(instance, attr, value)
        instance.save()

        if thresholds_data is not None:
            instance.thresholds.all().delete()
            FrequencyThreshold.objects.bulk_create(
                [FrequencyThreshold(audiogram=instance, **item) for item in thresholds_data]
            )
        instance.recalculate_metrics(save=True)
        return instance


class HearingDeviceSerializer(serializers.ModelSerializer):
    class Meta:
        model = HearingDevice
        fields = [
            "id",
            "name",
            "manufacturer",
            "model_name",
            "device_type",
            "ear_side",
            "serial_number",
            "purchase_date",
            "warranty_expiry",
            "battery_type",
            "last_serviced_date",
            "is_active",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = ["id", "created_at", "updated_at"]


class ListeningLogSerializer(serializers.ModelSerializer):
    class Meta:
        model = ListeningLog
        fields = [
            "id",
            "log_date",
            "environment",
            "duration_minutes",
            "estimated_db",
            "ear_protection_used",
            "tinnitus_level",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = ["id", "created_at", "updated_at"]


class ClinicalDocumentSerializer(serializers.ModelSerializer):
    download_url = serializers.SerializerMethodField()
    audiogram_title = serializers.CharField(source="audiogram.title", read_only=True, default=None)

    class Meta:
        model = ClinicalDocument
        fields = [
            "id",
            "audiogram",
            "audiogram_title",
            "title",
            "doc_type",
            "document_date",
            "file",
            "original_filename",
            "file_size_bytes",
            "download_url",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = [
            "id",
            "audiogram_title",
            "original_filename",
            "file_size_bytes",
            "download_url",
            "created_at",
            "updated_at",
        ]
        extra_kwargs = {
            "file": {"write_only": True},
        }

    def get_download_url(self, obj) -> str | None:
        request = self.context.get("request")
        path = f"/api/v1/vault/documents/{obj.id}/download/"
        return request.build_absolute_uri(path) if request else path

    def validate_audiogram(self, value):
        request = self.context.get("request")
        if value is not None and request and value.owner_id != request.user.id:
            raise serializers.ValidationError("You cannot link a document to another user's audiogram.")
        return value

    def validate_file(self, uploaded):
        ext = os.path.splitext(uploaded.name)[1].lower()
        if ext not in ALLOWED_UPLOAD_EXTENSIONS:
            allowed = ", ".join(sorted(ALLOWED_UPLOAD_EXTENSIONS))
            raise serializers.ValidationError(f"Unsupported file type '{ext}'. Allowed: {allowed}")
        max_bytes = settings.MAX_UPLOAD_SIZE_MB * 1024 * 1024
        if uploaded.size > max_bytes:
            raise serializers.ValidationError(
                f"File exceeds maximum allowed size of {settings.MAX_UPLOAD_SIZE_MB} MB."
            )
        return uploaded

    def create(self, validated_data):
        uploaded = validated_data["file"]
        validated_data["original_filename"] = os.path.basename(uploaded.name)
        validated_data["file_size_bytes"] = uploaded.size
        return super().create(validated_data)

    def update(self, instance, validated_data):
        uploaded = validated_data.get("file")
        if uploaded is not None:
            validated_data["original_filename"] = os.path.basename(uploaded.name)
            validated_data["file_size_bytes"] = uploaded.size
        return super().update(instance, validated_data)


class AppointmentSerializer(serializers.ModelSerializer):
    class Meta:
        model = Appointment
        fields = [
            "id",
            "title",
            "category",
            "doctor_name",
            "clinic_name",
            "appointment_date",
            "appointment_time",
            "status",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = ["id", "created_at", "updated_at"]


class HealthReminderSerializer(serializers.ModelSerializer):
    class Meta:
        model = HealthReminder
        fields = [
            "id",
            "appointment",
            "eye_care_record",
            "audiogram",
            "title",
            "reminder_type",
            "due_date",
            "is_completed",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = ["id", "created_at", "updated_at"]


class EyeCareRecordSerializer(serializers.ModelSerializer):
    class Meta:
        model = EyeCareRecord
        fields = [
            "id",
            "title",
            "last_checkup_date",
            "next_checkup_date",
            "doctor_name",
            "clinic_name",
            "appointment_details",
            "notes",
            "created_at",
            "updated_at",
        ]
        read_only_fields = ["id", "created_at", "updated_at"]
