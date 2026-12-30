"""Repository layer for user and email OTP database queries."""
from django.contrib.auth import get_user_model

from .models import EmailOTP

User = get_user_model()


class UserRepository:
    @staticmethod
    def find_by_email(email: str):
        return User.objects.filter(email=email.strip().lower()).first()

    @staticmethod
    def exists_by_email(email: str) -> bool:
        return User.objects.filter(email=email.strip().lower()).exists()

    @staticmethod
    def create_user(email: str, password: str, **extra_fields):
        return User.objects.create_user(email=email, password=password, **extra_fields)

    @staticmethod
    def mark_email_verified(user):
        user.is_email_verified = True
        user.save(update_fields=["is_email_verified", "updated_at"])
        return user

    @staticmethod
    def update_password(user, new_password: str, verify_email: bool = False):
        user.set_password(new_password)
        fields = ["password", "updated_at"]
        if verify_email and not user.is_email_verified:
            user.is_email_verified = True
            fields.append("is_email_verified")
        user.save(update_fields=fields)
        return user


class EmailOTPRepository:
    @staticmethod
    def invalidate_active(email: str, purpose: str) -> None:
        EmailOTP.objects.filter(
            email=email.strip().lower(),
            purpose=purpose,
            is_used=False,
        ).update(is_used=True)

    @staticmethod
    def create(email: str, purpose: str, otp_hash: str, expires_at, user=None) -> EmailOTP:
        return EmailOTP.objects.create(
            user=user,
            email=email.strip().lower(),
            purpose=purpose,
            otp_hash=otp_hash,
            expires_at=expires_at,
        )

    @staticmethod
    def latest_active(email: str, purpose: str) -> EmailOTP | None:
        return (
            EmailOTP.objects.filter(
                email=email.strip().lower(),
                purpose=purpose,
                is_used=False,
            )
            .order_by("-created_at")
            .first()
        )
