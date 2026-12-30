"""API tests for user registration, JWT auth, profile, and password updates."""
from django.contrib.auth import get_user_model
from rest_framework import status
from rest_framework.test import APITestCase

User = get_user_model()


class AccountsAPITests(APITestCase):
    def setUp(self):
        self.register_url = "/api/v1/auth/register/"
        self.login_url = "/api/v1/auth/login/"
        self.me_url = "/api/v1/auth/me/"
        self.change_pw_url = "/api/v1/auth/change-password/"

    def test_register_and_fetch_profile(self):
        payload = {
            "email": "maya@example.com",
            "full_name": "Maya Lin",
            "phone_number": "+1 555-010-2040",
            "password": "StrongPassword!123",
            "password_confirm": "StrongPassword!123",
        }
        res = self.client.post(self.register_url, payload, format="json")
        self.assertEqual(res.status_code, status.HTTP_201_CREATED)
        self.assertIn("access", res.data)
        self.assertIn("refresh", res.data)
        self.assertEqual(res.data["user"]["email"], "maya@example.com")
        self.assertEqual(res.data["user"]["phone_number"], "+1 555-010-2040")

        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {res.data['access']}")
        me_res = self.client.get(self.me_url)
        self.assertEqual(me_res.status_code, status.HTTP_200_OK)
        self.assertEqual(me_res.data["full_name"], "Maya Lin")

    def test_login_case_insensitive_email(self):
        User.objects.create_user(
            email="sam@example.com",
            full_name="Sam Lee",
            password="StrongPassword!123",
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
        )
        res = self.client.post(
            self.login_url,
            {"email": "secure@example.com", "password": "WrongPassword!999"},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertNotIn("access", res.data)
        self.assertNotIn("refresh", res.data)
        self.assertEqual(res.data.get("message"), "Invalid email or password.")

    def test_login_rejects_unknown_email_with_generic_message(self):
        res = self.client.post(
            self.login_url,
            {"email": "missing@example.com", "password": "SomePassword!123"},
            format="json",
        )
        self.assertEqual(res.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertNotIn("access", res.data)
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

    def test_profile_isolated_per_authenticated_user(self):
        user_a = User.objects.create_user(
            email="a@example.com",
            full_name="User A",
            phone_number="+1 555 111 1111",
            password="StrongPassword!123",
        )
        user_b = User.objects.create_user(
            email="b@example.com",
            full_name="User B",
            phone_number="+1 555 222 2222",
            password="StrongPassword!123",
        )
        self.client.force_authenticate(user=user_a)
        res_a = self.client.get(self.me_url)
        self.assertEqual(res_a.data["email"], "a@example.com")
        self.assertEqual(res_a.data["full_name"], "User A")

        self.client.force_authenticate(user=user_b)
        res_b = self.client.get(self.me_url)
        self.assertEqual(res_b.data["email"], "b@example.com")
        self.assertEqual(res_b.data["full_name"], "User B")

    def test_change_password_flow(self):
        user = User.objects.create_user(
            email="alex@example.com",
            full_name="Alex Kim",
            password="OldPassword!123",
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
