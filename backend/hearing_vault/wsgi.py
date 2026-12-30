"""WSGI config for Hearing Vault API."""
import os
from django.core.wsgi import get_wsgi_application

os.environ.setdefault("DJANGO_SETTINGS_MODULE", "hearing_vault.settings")
application = get_wsgi_application()
