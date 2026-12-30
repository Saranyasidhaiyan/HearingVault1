"""Ownership permissions for Hearing Vault API endpoints."""
from rest_framework import permissions


class IsOwner(permissions.BasePermission):
    """Ensure users can only access or mutate their own hearing records."""

    def has_object_permission(self, request, view, obj) -> bool:
        return getattr(obj, "owner_id", None) == request.user.id
