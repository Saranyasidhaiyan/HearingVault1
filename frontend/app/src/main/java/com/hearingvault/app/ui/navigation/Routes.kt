package com.hearingvault.app.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val VERIFY_OTP = "verify_otp/{email}"
    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val HISTORY = "history"
    const val EYE_CARE = "eye_care"
    const val AUDIOGRAMS = "audiograms"
    const val APPOINTMENTS = "appointments"
    const val CARE = "care"
    const val PROFILE = "profile"

    const val AUDIOGRAM_DETAIL = "audiogram/{id}"
    const val AUDIOGRAM_NEW = "audiogram_editor/new"
    const val AUDIOGRAM_EDIT = "audiogram_editor/{id}"

    fun verifyOtp(email: String) = "verify_otp/${java.net.URLEncoder.encode(email, "UTF-8")}"
    fun audiogramDetail(id: Int) = "audiogram/$id"
    fun audiogramEdit(id: Int) = "audiogram_editor/$id"
}
