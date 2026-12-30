"""Custom email-based user model for Hearing Vault."""
from django.contrib.auth.models import AbstractBaseUser, BaseUserManager, PermissionsMixin
from django.db import models


class UserManager(BaseUserManager):
    def create_user(self, email: str, password: str | None = None, **extra_fields):
        if not email:
            raise ValueError("An email address is required.")
        email = self.normalize_email(email).strip().lower()
        user = self.model(email=email, **extra_fields)
        user.set_password(password)
        user.save(using=self._db)
        return user

    def create_superuser(self, email: str, password: str | None = None, **extra_fields):
        extra_fields.setdefault("is_staff", True)
        extra_fields.setdefault("is_superuser", True)
        if extra_fields.get("is_staff") is not True:
            raise ValueError("Superuser must have is_staff=True.")
        if extra_fields.get("is_superuser") is not True:
            raise ValueError("Superuser must have is_superuser=True.")
        return self.create_user(email, password, **extra_fields)


class User(AbstractBaseUser, PermissionsMixin):
    UNIT_CHOICES = [
        ("db_hl", "dB HL"),
        ("db_spl", "dB SPL"),
    ]

    email = models.EmailField(unique=True, max_length=255)
    full_name = models.CharField(max_length=150)
    phone_number = models.CharField(max_length=20, blank=True, default="")
    date_of_birth = models.DateField(null=True, blank=True)
    preferred_unit = models.CharField(max_length=10, choices=UNIT_CHOICES, default="db_hl")
    is_active = models.BooleanField(default=True)
    is_staff = models.BooleanField(default=False)
    is_email_verified = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    objects = UserManager()

    USERNAME_FIELD = "email"
    REQUIRED_FIELDS = ["full_name"]

    class Meta:
        db_table = "hv_users"
        ordering = ["-created_at"]

    def __str__(self) -> str:
        return self.email


class EmailOTP(models.Model):
    PURPOSE_REGISTER = "register_verify"
    PURPOSE_PASSWORD_RESET = "password_reset"
    PURPOSE_CHOICES = [
        (PURPOSE_REGISTER, "Email Verification"),
        (PURPOSE_PASSWORD_RESET, "Password Reset"),
    ]

    user = models.ForeignKey(
        User,
        on_delete=models.CASCADE,
        null=True,
        blank=True,
        related_name="email_otps",
    )
    email = models.EmailField(max_length=255)
    purpose = models.CharField(max_length=30, choices=PURPOSE_CHOICES)
    otp_hash = models.CharField(max_length=64)
    attempts = models.PositiveSmallIntegerField(default=0)
    is_used = models.BooleanField(default=False)
    expires_at = models.DateTimeField()
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "hv_email_otps"
        ordering = ["-created_at"]
        indexes = [
            models.Index(fields=["email", "purpose", "is_used", "-expires_at"]),
        ]

    def __str__(self) -> str:
        return f"{self.email} ({self.purpose})"


class UserProfile(models.Model):
    user = models.OneToOneField(
        User,
        on_delete=models.CASCADE,
        related_name="profile",
    )
    emergency_contact_name = models.CharField(max_length=150, blank=True, default="")
    emergency_contact_phone = models.CharField(max_length=20, blank=True, default="")
    blood_group = models.CharField(max_length=10, blank=True, default="")
    allergies = models.TextField(blank=True, default="")
    primary_clinic = models.CharField(max_length=160, blank=True, default="")
    notifications_enabled = models.BooleanField(default=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "hv_user_profiles"

    def __str__(self) -> str:
        return f"Profile({self.user.email})"
