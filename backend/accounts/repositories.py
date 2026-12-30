"""Repository layer for user database queries."""
from django.contrib.auth import get_user_model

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
    def update_password(user, new_password: str):
        user.set_password(new_password)
        user.save(update_fields=["password", "updated_at"])
        return user
