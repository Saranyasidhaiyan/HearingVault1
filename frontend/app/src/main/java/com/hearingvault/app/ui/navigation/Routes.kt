package com.hearingvault.app.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val HOME = "home"
    const val AUDIOGRAMS = "audiograms"
    const val CARE = "care"
    const val PROFILE = "profile"

    const val AUDIOGRAM_DETAIL = "audiogram/{id}"
    const val AUDIOGRAM_NEW = "audiogram_editor/new"
    const val AUDIOGRAM_EDIT = "audiogram_editor/{id}"

    fun audiogramDetail(id: Int) = "audiogram/$id"
    fun audiogramEdit(id: Int) = "audiogram_editor/$id"
}
