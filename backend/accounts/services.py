"""Business logic for authentication, email OTP verification, and password reset."""
from datetime import timedelta
import hashlib
import hmac
import secrets

from django.conf import settings
from django.core.mail import send_mail
from django.utils import timezone
from rest_framework_simplejwt.exceptions import TokenError
from rest_framework_simplejwt.token_blacklist.models import BlacklistedToken, OutstandingToken
from rest_framework_simplejwt.tokens import RefreshToken

from .models import EmailOTP
from .repositories import EmailOTPRepository, UserRepository


class OtpError(Exception):
    """Raised when an OTP is missing, expired, locked, or invalid."""


class OtpService:
    @staticmethod
    def _hash_otp(email: str, purpose: str, otp: str) -> str:
        message = f"{email.strip().lower()}:{purpose}:{otp.strip()}".encode("utf-8")
        return hmac.new(settings.SECRET_KEY.encode("utf-8"), message, hashlib.sha256).hexdigest()

    @staticmethod
    def generate_and_send(email: str, purpose: str, user=None) -> str:
        normalized = email.strip().lower()
        code = f"{secrets.randbelow(1_000_000):06d}"
        otp_hash = OtpService._hash_otp(normalized, purpose, code)
        expiry_minutes = getattr(settings, "OTP_EXPIRY_MINUTES", 10)
        expires_at = timezone.now() + timedelta(minutes=expiry_minutes)

        EmailOTPRepository.invalidate_active(normalized, purpose)
        EmailOTPRepository.create(
            email=normalized,
            purpose=purpose,
            otp_hash=otp_hash,
            expires_at=expires_at,
            user=user,
        )

        if purpose == EmailOTP.PURPOSE_REGISTER:
            subject = "Hearing Vault — Verify your email address"
            body = (
                f"Welcome to Hearing Vault!\n\n"
                f"Your 6-digit email verification code is: {code}\n\n"
                f"This code expires in {expiry_minutes} minutes. "
                f"If you did not create an account, you can safely ignore this email."
            )
        else:
            subject = "Hearing Vault — Password reset verification code"
            body = (
                f"We received a request to reset your Hearing Vault password.\n\n"
                f"Your 6-digit password reset code is: {code}\n\n"
                f"This code expires in {expiry_minutes} minutes. "
                f"If you did not request a password reset, please ignore this email."
            )

        send_mail(
            subject=subject,
            message=body,
            from_email=settings.DEFAULT_FROM_EMAIL,
            recipient_list=[normalized],
            fail_silently=False,
        )
        return code

    @staticmethod
    def verify(email: str, purpose: str, code: str) -> EmailOTP:
        normalized = email.strip().lower()
        record = EmailOTPRepository.latest_active(normalized, purpose)
        if record is None:
            raise OtpError("No active verification code found. Please request a new code.")

        if timezone.now() > record.expires_at:
            record.is_used = True
            record.save(update_fields=["is_used"])
            raise OtpError("Verification code has expired. Please request a new code.")

        max_attempts = getattr(settings, "OTP_MAX_ATTEMPTS", 5)
        if record.attempts >= max_attempts:
            record.is_used = True
            record.save(update_fields=["is_used"])
            raise OtpError("Too many incorrect attempts. Please request a new code.")

        expected = record.otp_hash
        provided = OtpService._hash_otp(normalized, purpose, code)
        if not hmac.compare_digest(expected, provided):
            record.attempts += 1
            fields = ["attempts"]
            if record.attempts >= max_attempts:
                record.is_used = True
                fields.append("is_used")
            record.save(update_fields=fields)
            remaining = max(0, max_attempts - record.attempts)
            if remaining == 0:
                raise OtpError("Too many incorrect attempts. Please request a new code.")
            raise OtpError(f"Incorrect verification code. {remaining} attempt(s) remaining.")

        record.is_used = True
        record.save(update_fields=["is_used"])
        return record


class AuthService:
    @staticmethod
    def issue_tokens(user) -> dict:
        refresh = RefreshToken.for_user(user)
        return {
            "access": str(refresh.access_token),
            "refresh": str(refresh),
        }

    @staticmethod
    def revoke_all_tokens(user) -> None:
        for token in OutstandingToken.objects.filter(user=user):
            BlacklistedToken.objects.get_or_create(token=token)

    @staticmethod
    def register_user(validated_data: dict):
        data = dict(validated_data)
        data.pop("password_confirm", None)
        password = data.pop("password")
        email = data.pop("email")
        user = UserRepository.create_user(
            email=email,
            password=password,
            is_email_verified=False,
            **data,
        )
        OtpService.generate_and_send(user.email, EmailOTP.PURPOSE_REGISTER, user=user)
        return user

    @staticmethod
    def verify_registration_email(email: str, otp: str) -> tuple[object, dict]:
        user = UserRepository.find_by_email(email)
        if user is None:
            raise OtpError("Account not found for this email address.")
        OtpService.verify(user.email, EmailOTP.PURPOSE_REGISTER, otp)
        UserRepository.mark_email_verified(user)
        return user, AuthService.issue_tokens(user)

    @staticmethod
    def resend_registration_otp(email: str) -> None:
        user = UserRepository.find_by_email(email)
        if user is not None and not user.is_email_verified:
            OtpService.generate_and_send(user.email, EmailOTP.PURPOSE_REGISTER, user=user)

    @staticmethod
    def request_password_reset(email: str) -> None:
        user = UserRepository.find_by_email(email)
        if user is not None and user.is_active:
            OtpService.generate_and_send(user.email, EmailOTP.PURPOSE_PASSWORD_RESET, user=user)

    @staticmethod
    def confirm_password_reset(email: str, otp: str, new_password: str) -> None:
        user = UserRepository.find_by_email(email)
        if user is None:
            raise OtpError("Invalid verification code or email address.")
        OtpService.verify(user.email, EmailOTP.PURPOSE_PASSWORD_RESET, otp)
        UserRepository.update_password(user, new_password, verify_email=True)
        AuthService.revoke_all_tokens(user)

    @staticmethod
    def blacklist_refresh_token(refresh_token: str) -> None:
        try:
            token = RefreshToken(refresh_token)
            token.blacklist()
        except TokenError as exc:
            raise ValueError("Invalid or expired refresh token.") from exc

    @staticmethod
    def change_password(user, new_password: str) -> None:
        UserRepository.update_password(user, new_password)
        AuthService.revoke_all_tokens(user)
