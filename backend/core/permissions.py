"""Shared DRF ownership permissions."""
from rest_framework import permissions


class IsOwner(permissions.BasePermission):
    """Ensure authenticated users can only access or mutate their own records."""

    def has_object_permission(self, request, view, obj) -> bool:
        return getattr(obj, "owner_id", None) == request.user.id
