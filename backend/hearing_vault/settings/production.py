"""Production Django settings with security hardening enabled."""
import os
from .base import *  # noqa: F401,F403

DEBUG = False

if SECRET_KEY == "dev-only-insecure-secret-key-change-in-production" or len(SECRET_KEY) < 32:
    raise RuntimeError(
        "DJANGO_SECRET_KEY must be set to a strong secret (>= 32 chars) in production."
    )

ALLOWED_HOSTS = [
    h.strip()
    for h in os.getenv("DJANGO_ALLOWED_HOSTS", "").split(",")
    if h.strip()
]
SECURE_CONTENT_TYPE_NOSNIFF = True
SESSION_COOKIE_SECURE = True
CSRF_COOKIE_SECURE = True
X_FRAME_OPTIONS = "DENY"
SECURE_HSTS_SECONDS = 31536000
SECURE_HSTS_INCLUDE_SUBDOMAINS = True
