"""ASGI config for Hearing Vault API."""
import os
from django.core.asgi import get_asgi_application

os.environ.setdefault("DJANGO_SETTINGS_MODULE", "hearing_vault.settings")
application = get_asgi_application()
