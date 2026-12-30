"""Development Django settings."""
import os
from .base import *  # noqa: F401,F403

DEBUG = True
ALLOWED_HOSTS = [
    h.strip()
    for h in os.getenv("DJANGO_ALLOWED_HOSTS", "localhost,127.0.0.1,10.0.2.2,0.0.0.0").split(",")
    if h.strip()
]
