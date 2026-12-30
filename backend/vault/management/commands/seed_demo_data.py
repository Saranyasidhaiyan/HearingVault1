"""Management command to populate realistic sample Hearing Vault data."""
from datetime import timedelta

from django.contrib.auth import get_user_model
from django.core.management.base import BaseCommand
from django.utils import timezone

from vault.models import AudiogramRecord, FrequencyThreshold, HearingDevice, ListeningLog

User = get_user_model()


class Command(BaseCommand):
    help = "Seed a demo user with audiograms, hearing devices, and listening logs."

    def add_arguments(self, parser):
        parser.add_argument("--email", default="demo@hearingvault.app")
        parser.add_argument("--password", default="VaultDemo2026!")

    def handle(self, *args, **options):
        email = options["email"].strip().lower()
        password = options["password"]

        user, created = User.objects.get_or_create(
            email=email,
            defaults={
                "full_name": "Alex Rivera",
                "preferred_unit": "db_hl",
                "is_email_verified": True,
            },
        )
        if created:
            user.set_password(password)
            user.save()
            self.stdout.write(self.style.SUCCESS(f"Created demo user: {email}"))
        elif not user.is_email_verified:
            user.is_email_verified = True
            user.save(update_fields=["is_email_verified"])
            self.stdout.write(f"Marked existing user verified: {email}")
        else:
            self.stdout.write(f"Using existing user: {email}")

        if AudiogramRecord.objects.filter(owner=user).exists():
            self.stdout.write(self.style.WARNING("Demo data already exists for this user. Skipping."))
            return

        today = timezone.localdate()
        samples = [
            {
                "title": "Baseline Annual Check",
                "test_date": today - timedelta(days=540),
                "clinic_name": "ClearSound Audiology",
                "audiologist_name": "Dr. Maya Patel",
                "test_type": "pure_tone",
                "notes": "Baseline evaluation before starting studio mixing work.",
                "left": {125: 10, 250: 10, 500: 15, 1000: 15, 2000: 20, 4000: 25, 8000: 25},
                "right": {125: 10, 250: 10, 500: 10, 1000: 15, 2000: 15, 4000: 20, 8000: 25},
            },
            {
                "title": "Mid-Year Hearing Screening",
                "test_date": today - timedelta(days=360),
                "clinic_name": "ClearSound Audiology",
                "audiologist_name": "Dr. Maya Patel",
                "test_type": "screening",
                "notes": "Slight dip at 4 kHz on left ear; advised custom musician earplugs.",
                "left": {125: 10, 250: 15, 500: 15, 1000: 20, 2000: 25, 4000: 35, 8000: 30},
                "right": {125: 10, 250: 15, 500: 15, 1000: 15, 2000: 20, 4000: 30, 8000: 30},
            },
            {
                "title": "Follow-Up Pure Tone Test",
                "test_date": today - timedelta(days=150),
                "clinic_name": "Metro ENT & Hearing",
                "audiologist_name": "Dr. Liam Brooks",
                "test_type": "pure_tone",
                "notes": "Stable mid-frequencies, mild high-frequency shift in left ear.",
                "left": {125: 15, 250: 15, 500: 20, 1000: 20, 2000: 30, 4000: 40, 8000: 40},
                "right": {125: 10, 250: 15, 500: 15, 1000: 20, 2000: 25, 4000: 35, 8000: 35},
            },
            {
                "title": "Recent Annual Audiogram",
                "test_date": today - timedelta(days=14),
                "clinic_name": "Metro ENT & Hearing",
                "audiologist_name": "Dr. Liam Brooks",
                "test_type": "pure_tone",
                "notes": "No progression since previous visit after consistent ear protection.",
                "left": {125: 15, 250: 15, 500: 20, 1000: 25, 2000: 30, 4000: 40, 8000: 35},
                "right": {125: 10, 250: 15, 500: 15, 1000: 20, 2000: 25, 4000: 30, 8000: 35},
            },
        ]

        for entry in samples:
            record = AudiogramRecord.objects.create(
                owner=user,
                title=entry["title"],
                test_date=entry["test_date"],
                clinic_name=entry["clinic_name"],
                audiologist_name=entry["audiologist_name"],
                test_type=entry["test_type"],
                notes=entry["notes"],
            )
            rows = []
            for freq, db in entry["left"].items():
                rows.append(FrequencyThreshold(audiogram=record, ear="left", conduction="air", frequency_hz=freq, threshold_db=db))
            for freq, db in entry["right"].items():
                rows.append(FrequencyThreshold(audiogram=record, ear="right", conduction="air", frequency_hz=freq, threshold_db=db))
            FrequencyThreshold.objects.bulk_create(rows)
            record.recalculate_metrics(save=True)

        HearingDevice.objects.create(
            owner=user,
            name="Primary Everyday RIC",
            manufacturer="Phonak",
            model_name="Audeo Lumity L70",
            device_type="ric",
            ear_side="bilateral",
            serial_number="PH-2025-88412",
            purchase_date=today - timedelta(days=200),
            warranty_expiry=today + timedelta(days=60),
            battery_type="Rechargeable Li-Ion",
            last_serviced_date=today - timedelta(days=45),
            is_active=True,
            notes="Firmware updated at last Metro ENT appointment.",
        )
        HearingDevice.objects.create(
            owner=user,
            name="Custom Filtered Earplugs",
            manufacturer="ACS Custom",
            model_name="PRO 17",
            device_type="earplugs",
            ear_side="bilateral",
            purchase_date=today - timedelta(days=340),
            warranty_expiry=today + timedelta(days=390),
            is_active=True,
            notes="Used for concerts and loud studio sessions.",
        )

        log_entries = [
            (today - timedelta(days=1), "headphones", 90, 68, False, 1, "Low volume podcast and study playlist."),
            (today - timedelta(days=4), "traffic", 45, 78, False, 2, "Rush hour train commute."),
            (today - timedelta(days=8), "concert", 120, 102, True, 3, "Wore PRO 17 earplugs the entire show."),
            (today - timedelta(days=12), "workplace", 180, 74, True, 1, "Open studio floor near cooling fans."),
            (today - timedelta(days=19), "home", 60, 42, False, 0, "Quiet evening reading."),
            (today - timedelta(days=25), "clinic", 40, 50, False, 1, "Annual audiometry check."),
        ]
        for log_date, env, mins, db, prot, tinnitus, notes in log_entries:
            ListeningLog.objects.create(
                owner=user,
                log_date=log_date,
                environment=env,
                duration_minutes=mins,
                estimated_db=db,
                ear_protection_used=prot,
                tinnitus_level=tinnitus,
                notes=notes,
            )

        self.stdout.write(self.style.SUCCESS(f"Seeded demo Hearing Vault data for {email}."))
