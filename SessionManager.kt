package com.gokula.health.data

import android.content.Context

/** Stores the farmer's phone-number registration on the device (works offline). */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("gokula_session", Context.MODE_PRIVATE)

    val isLoggedIn: Boolean get() = prefs.getBoolean(KEY_LOGGED_IN, false)
    val farmerName: String get() = prefs.getString(KEY_NAME, "") ?: ""
    val phone: String get() = prefs.getString(KEY_PHONE, "") ?: ""

    /** Registers a new farmer, or logs in again when the phone number is already registered. */
    fun loginOrRegister(name: String, phone: String) {
        val oldPhone = this.phone
        val oldName = this.farmerName
        val finalName = if (name.isBlank() && oldPhone == phone) oldName else name.trim()
        prefs.edit()
            .putString(KEY_NAME, finalName)
            .putString(KEY_PHONE, phone)
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
    }

    fun logout() {
        prefs.edit().putBoolean(KEY_LOGGED_IN, false).apply()
    }

    private companion object {
        const val KEY_LOGGED_IN = "logged_in"
        const val KEY_NAME = "name"
        const val KEY_PHONE = "phone"
    }
}
