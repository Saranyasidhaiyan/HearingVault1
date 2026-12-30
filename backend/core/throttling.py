"""Custom DRF throttles for sensitive authentication endpoints."""
from rest_framework.throttling import AnonRateThrottle


class LoginRateThrottle(AnonRateThrottle):
    scope = "login"


class OtpRateThrottle(AnonRateThrottle):
    scope = "otp"
