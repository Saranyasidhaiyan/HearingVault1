"""Thin HTTP views delegating account, OTP, and password-reset logic to services."""
from rest_framework import generics, permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.views import TokenObtainPairView

from core.throttling import LoginRateThrottle, OtpRateThrottle
from .models import UserProfile
from .serializers import (
    ChangePasswordSerializer,
    CustomTokenObtainPairSerializer,
    EmailOnlySerializer,
    PasswordResetConfirmSerializer,
    RegisterSerializer,
    UserProfileSerializer,
    UserSerializer,
    VerifyEmailOtpSerializer,
)
from .services import AuthService, OtpError


class RegisterView(generics.CreateAPIView):
    permission_classes = [permissions.AllowAny]
    serializer_class = RegisterSerializer
    throttle_classes = [OtpRateThrottle]

    def create(self, request, *args, **kwargs):
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        user = AuthService.register_user(serializer.validated_data)
        return Response(
            {
                "verification_required": True,
                "email": user.email,
                "message": "Account created. A 6-digit verification code has been sent to your email.",
                "user": UserSerializer(user).data,
            },
            status=status.HTTP_201_CREATED,
        )


class VerifyEmailOtpView(APIView):
    permission_classes = [permissions.AllowAny]
    throttle_classes = [OtpRateThrottle]

    def post(self, request):
        serializer = VerifyEmailOtpSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            user, tokens = AuthService.verify_registration_email(
                serializer.validated_data["email"],
                serializer.validated_data["otp"],
            )
        except OtpError as exc:
            return Response(
                {"status_code": 400, "message": str(exc)},
                status=status.HTTP_400_BAD_REQUEST,
            )
        return Response(
            {
                **tokens,
                "user": UserSerializer(user).data,
            },
            status=status.HTTP_200_OK,
        )


class ResendEmailOtpView(APIView):
    permission_classes = [permissions.AllowAny]
    throttle_classes = [OtpRateThrottle]

    def post(self, request):
        serializer = EmailOnlySerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        AuthService.resend_registration_otp(serializer.validated_data["email"])
        return Response(
            {
                "message": "If this account is pending verification, a new 6-digit code has been sent."
            },
            status=status.HTTP_200_OK,
        )


class PasswordResetRequestView(APIView):
    permission_classes = [permissions.AllowAny]
    throttle_classes = [OtpRateThrottle]

    def post(self, request):
        serializer = EmailOnlySerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        AuthService.request_password_reset(serializer.validated_data["email"])
        return Response(
            {
                "message": "If an account exists for that email, a 6-digit verification code has been sent."
            },
            status=status.HTTP_200_OK,
        )


class PasswordResetConfirmView(APIView):
    permission_classes = [permissions.AllowAny]
    throttle_classes = [OtpRateThrottle]

    def post(self, request):
        serializer = PasswordResetConfirmSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            AuthService.confirm_password_reset(
                serializer.validated_data["email"],
                serializer.validated_data["otp"],
                serializer.validated_data["new_password"],
            )
        except OtpError as exc:
            return Response(
                {"status_code": 400, "message": str(exc)},
                status=status.HTTP_400_BAD_REQUEST,
            )
        return Response(
            {"message": "Password reset successfully. Please sign in with your new password."},
            status=status.HTTP_200_OK,
        )


class LoginView(TokenObtainPairView):
    permission_classes = [permissions.AllowAny]
    serializer_class = CustomTokenObtainPairSerializer
    throttle_classes = [LoginRateThrottle]


class LogoutView(APIView):
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request):
        refresh_token = request.data.get("refresh")
        if not refresh_token:
            return Response(
                {"status_code": 400, "message": "refresh token is required."},
                status=status.HTTP_400_BAD_REQUEST,
            )
        try:
            AuthService.blacklist_refresh_token(refresh_token)
        except ValueError as exc:
            return Response(
                {"status_code": 400, "message": str(exc)},
                status=status.HTTP_400_BAD_REQUEST,
            )
        return Response({"message": "Signed out successfully."}, status=status.HTTP_200_OK)


class ProfileView(generics.RetrieveUpdateAPIView):
    permission_classes = [permissions.IsAuthenticated]
    serializer_class = UserSerializer

    def get_object(self):
        return self.request.user


class UserProfileDetailView(generics.RetrieveUpdateAPIView):
    permission_classes = [permissions.IsAuthenticated]
    serializer_class = UserProfileSerializer

    def get_object(self):
        profile, _ = UserProfile.objects.get_or_create(user=self.request.user)
        return profile


class ChangePasswordView(APIView):
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request):
        serializer = ChangePasswordSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        AuthService.change_password(request.user, serializer.validated_data["new_password"])
        return Response({"message": "Password updated successfully."}, status=status.HTTP_200_OK)
