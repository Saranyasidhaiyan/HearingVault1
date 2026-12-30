"""API tests for registration email OTP verification, JWT auth, isolation, and password reset."""
import re
from datetime import timedelta

from django.contrib.auth import get_user_model
from django.core import mail
from django.test import override_settings
from rest_framework import status
from rest_framework.test import APITestCase
from rest_framework_simplejwt.tokens import AccessToken

User = get_user_model()


def _extract_otp(body: str) -> str:
    match = re.search(r"\b(\d{6})\b", body)
    assert match is not None, f"No 6-digit OTP found in email body: {body}"
    return match.group(1)


@override_settings(EMAIL_BACKEND="django.core.mail.backends.locmem.EmailBackend")
class AccountsAPITests(APITestCase):
    def setUp(self):
        self.register_url = "/api/v1/auth/register/"
        self.verify_otp_url = "/api/v1/auth/verify-email-otp/"
        self.resend_otp_url = "/api/v1/auth/resend-email-otp/"
        self.login_url = "/api/v1/auth/login/"
        self.me_url = "/api/v1/auth/me/"
        self.change_pw_url = "/api/v1/auth/change-password/"
        self.reset_req_url = "/api/v1/auth/password-reset/request/"
        self.reset_confirm_url = "/api/v1/auth/password-reset/confirm/"
        mail.outbox.clear()

    def test_register_requires_email_otp_before_login(self):
        payload = {
            "email": "maya@example.com",
            "full_name": "Maya Lin",
            "phone_number": "+1 555-010-2040",
            "password": "StrongPassword!123",
            "password_confirm": "StrongPassword!123",
        }
        res = self.client.post(self.register_url, payload, format="json")
        self.assertEqual(res.status_code, status.HTTP_201_CREATED)
        self.assertTrue(res.data["verification_required"])
        self.assertNotIn("access", res.data)
        self.assertEqual(res.data["user"]["phone_number"], "+1 555-010-2040")
        self.assertFalse(res.data["user"]["is_email_verified"])
        self.assertEqual(len(mail.outbox), 1)

        # Unverified account cannot log in yet
        blocked = self.client.post(
            self.login_url,
            {"email": "maya@example.com", "password": "StrongPassword!123"},
            format="json",
        )
        self.assertEqual(blocked.status_code, status.HTTP_403_FORBIDDEN)

        # Wrong OTP is rejected
        bad_otp = self.client.post(
            self.verify_otp_url,
            {"email": "maya@example.com", "otp": "000000"},
            format="json",
        )
        # Ensure we picked a wrong code
        code = _extract_otp(mail.outbox[0].body)
        if code != "000000":
            self.assertEqual(bad_otp.status_code, status.HTTP_400_BAD_REQUEST)

        # Resend sends a fresh code
        resend = self.client.post(self.resend_otp_url, {"email": "maya@example.com"}, format="json")
        self.assertEqual(resend.status_code, status.HTTP_200_OK)
        fresh_code = _extract_otp(mail.outbox[-1].body)

        # Correct OTP verifies account and issues JWT pair
        verify = self.client.post(
            self.verify_otp_url,
            {"email": "maya@example.com", "otp": fresh_code},
            format="json",
        )
        self.assertEqual(verify.status_code, status.HTTP_200_OK)
        self.assertIn("access", verify.data)
        self.assertTrue(verify.data["user"]["is_email_verified"])

        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {verify.data['access']}")
        me_res = self.client.get(self.me_url)
        self.assertEqual(me_res.status_code, status.HTTP_200_OK)
        self.assertEqual(me_res.data["full_name"], "Maya Lin")

    def test_login_case_insensitive_email(self):
        User.objects.create_user(
            email="sam@example.com",
            full_name="Sam Lee",
            password="StrongPassword!123",
            is_email_verified=True,
        )
        res = self.client.post(
            self.login_url,
            {"email": "SAM@EXAMPLE.COM", "password": "StrongPassword!123"},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_200_OK)
        self.assertIn("access", res.data)

    def test_login_rejects_incorrect_password(self):
        User.objects.create_user(
            email="secure@example.com",
            full_name="Secure User",
            password="CorrectPassword!123",
            is_email_verified=True,
        )
        res = self.client.post(
            self.login_url,
            {"email": "secure@example.com", "password": "WrongPassword!999"},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertNotIn("access", res.data)
        self.assertEqual(res.data.get("message"), "Invalid email or password.")

    def test_login_rejects_unknown_email_with_generic_message(self):
        res = self.client.post(
            self.login_url,
            {"email": "missing@example.com", "password": "SomePassword!123"},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertEqual(res.data.get("message"), "Invalid email or password.")

    def test_login_rejects_empty_credentials(self):
        res = self.client.post(
            self.login_url,
            {"email": "", "password": ""},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_400_BAD_REQUEST)

    def test_register_rejects_duplicate_email_case_insensitive(self):
        User.objects.create_user(
            email="unique@example.com",
            full_name="First User",
            password="StrongPassword!123",
        )
        res = self.client.post(
            self.register_url,
            {
                "email": "UNIQUE@EXAMPLE.COM",
                "full_name": "Second User",
                "phone_number": "+1 555 010 9999",
                "password": "StrongPassword!123",
                "password_confirm": "StrongPassword!123",
            },
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_400_BAD_REQUEST)

    def test_password_reset_through_email_otp(self):
        user = User.objects.create_user(
            email="reset@example.com",
            full_name="Reset User",
            password="OldPassword!123",
            is_email_verified=True,
        )
        # Non-existent email returns generic 200 without sending mail
        unknown = self.client.post(self.reset_req_url, {"email": "nobody@example.com"}, format="json")
        self.assertEqual(unknown.status_code, status.HTTP_200_OK)
        self.assertEqual(len(mail.outbox), 0)

        # Real user receives OTP
        req = self.client.post(self.reset_req_url, {"email": "reset@example.com"}, format="json")
        self.assertEqual(req.status_code, status.HTTP_200_OK)
        self.assertEqual(len(mail.outbox), 1)
        code = _extract_otp(mail.outbox[0].body)

        # Reset confirms with valid OTP
        confirm = self.client.post(
            self.reset_confirm_url,
            {
                "email": "reset@example.com",
                "otp": code,
                "new_password": "BrandNewPassword!456",
                "new_password_confirm": "BrandNewPassword!456",
            },
            format="json",
        )
        self.assertEqual(confirm.status_code, status.HTTP_200_OK)

        user.refresh_from_db()
        self.assertTrue(user.check_password("BrandNewPassword!456"))
        self.assertFalse(user.check_password("OldPassword!123"))

        # Reusing the same OTP must fail
        reuse = self.client.post(
            self.reset_confirm_url,
            {
                "email": "reset@example.com",
                "otp": code,
                "new_password": "AnotherPassword!789",
                "new_password_confirm": "AnotherPassword!789",
            },
            format="json",
        )
        self.assertEqual(reuse.status_code, status.HTTP_400_BAD_REQUEST)

    def test_profile_isolated_per_authenticated_user(self):
        user_a = User.objects.create_user(
            email="a@example.com",
            full_name="User A",
            phone_number="+1 555 111 1111",
            password="StrongPassword!123",
            is_email_verified=True,
        )
        user_b = User.objects.create_user(
            email="b@example.com",
            full_name="User B",
            phone_number="+1 555 222 2222",
            password="StrongPassword!123",
            is_email_verified=True,
        )
        self.client.force_authenticate(user=user_a)
        self.assertEqual(self.client.get(self.me_url).data["email"], "a@example.com")

        self.client.force_authenticate(user=user_b)
        self.assertEqual(self.client.get(self.me_url).data["email"], "b@example.com")

    def test_change_password_flow(self):
        user = User.objects.create_user(
            email="alex@example.com",
            full_name="Alex Kim",
            password="OldPassword!123",
            is_email_verified=True,
        )
        self.client.force_authenticate(user=user)
        res = self.client.post(
            self.change_pw_url,
            {
                "current_password": "OldPassword!123",
                "new_password": "NewPassword!456",
                "new_password_confirm": "NewPassword!456",
            },
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_200_OK)
        user.refresh_from_db()
        self.assertTrue(user.check_password("NewPassword!456"))

    def test_password_is_securely_hashed_with_pbkdf2(self):
        user = User.objects.create_user(
            email="hash@example.com",
            full_name="Hash User",
            password="MySecretPassword!123",
            is_email_verified=True,
        )
        self.assertNotEqual(user.password, "MySecretPassword!123")
        self.assertTrue(user.password.startswith("pbkdf2_sha256$"))
        self.assertTrue(user.check_password("MySecretPassword!123"))
        self.assertFalse(user.check_password("WrongPassword!123"))

    def test_expired_access_token_is_rejected(self):
        user = User.objects.create_user(
            email="exp@example.com",
            full_name="Exp User",
            password="StrongPassword!123",
            is_email_verified=True,
        )
        expired_token = AccessToken.for_user(user)
        expired_token.set_exp(lifetime=timedelta(seconds=-10))
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {expired_token}")
        res = self.client.get(self.me_url)
        self.assertEqual(res.status_code, status.HTTP_401_UNAUTHORIZED)

    def test_refresh_token_rotation_and_logout_blacklisting(self):
        User.objects.create_user(
            email="rot@example.com",
            full_name="Rot User",
            password="StrongPassword!123",
            is_email_verified=True,
        )
        login_res = self.client.post(
            self.login_url,
            {"email": "rot@example.com", "password": "StrongPassword!123"},
            format="json",
        )
        old_refresh = login_res.data["refresh"]

        # Rotate refresh token
        rot_res = self.client.post(
            "/api/v1/auth/refresh/",
            {"refresh": old_refresh},
            format="json",
        )
        self.assertEqual(rot_res.status_code, status.HTTP_200_OK)
        new_refresh = rot_res.data["refresh"]
        new_access = rot_res.data["access"]

        # Old rotated refresh token must now be blacklisted
        reuse_old = self.client.post(
            "/api/v1/auth/refresh/",
            {"refresh": old_refresh},
            format="json",
        )
        self.assertEqual(reuse_old.status_code, status.HTTP_401_UNAUTHORIZED)

        # Logout blacklists the new refresh token as well
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {new_access}")
        logout_res = self.client.post(
            "/api/v1/auth/logout/",
            {"refresh": new_refresh},
            format="json",
        )
        self.assertEqual(logout_res.status_code, status.HTTP_200_OK)

        after_logout = self.client.post(
            "/api/v1/auth/refresh/",
            {"refresh": new_refresh},
            format="json",
        )
        self.assertEqual(after_logout.status_code, status.HTTP_401_UNAUTHORIZED)
