"""Business logic layer for authentication and account lifecycle."""
from rest_framework_simplejwt.exceptions import TokenError
from rest_framework_simplejwt.tokens import RefreshToken

from .repositories import UserRepository


class AuthService:
    @staticmethod
    def register_user(validated_data: dict) -> tuple[object, dict]:
        data = dict(validated_data)
        data.pop("password_confirm", None)
        password = data.pop("password")
        email = data.pop("email")
        user = UserRepository.create_user(email=email, password=password, **data)
        refresh = RefreshToken.for_user(user)
        return user, {
            "access": str(refresh.access_token),
            "refresh": str(refresh),
        }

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
