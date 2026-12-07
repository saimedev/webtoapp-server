package com.saime.devs.webtoapp.data

import android.content.Context
import java.util.UUID

/** Small key-value store for the server address and auth. Tokens are kept per server URL. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("webtoapp_settings", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = prefs.getString("server_url", DEFAULT_SERVER) ?: DEFAULT_SERVER
        set(v) = prefs.edit().putString("server_url", normaliseUrl(v)).apply()

    /** Optional ADMIN_API_KEY of the server (otherwise a device token is used). */
    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(v) = prefs.edit().putString("api_key", v.trim()).apply()

    /** Only needed if the server sets REGISTRATION_SECRET. */
    var registrationSecret: String
        get() = prefs.getString("reg_secret", "") ?: ""
        set(v) = prefs.edit().putString("reg_secret", v.trim()).apply()

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(v) = prefs.edit().putBoolean("onboarding_done", v).apply()

    /** "system" | "dark" | "light" */
    var themeMode: String
        get() = prefs.getString("theme_mode", "light") ?: "light"
        set(v) = prefs.edit().putString("theme_mode", v).apply()

    /** "" = phone language, else a BCP-47 tag like "ur". */
    var language: String
        get() = prefs.getString("language", "") ?: ""
        set(v) = prefs.edit().putString("language", v).apply()

    /** v4 first-run "Choose language" screen has been completed. */
    var languageChosen: Boolean
        get() = prefs.getBoolean("language_chosen", false)
        set(v) = prefs.edit().putBoolean("language_chosen", v).apply()

    /** Settings › Notifications (local preference). */
    var notifications: Boolean
        get() = prefs.getBoolean("notifications", true)
        set(v) = prefs.edit().putBoolean("notifications", v).apply()

    /** Publish checklist ticks, stored per app + store ("<appId>:<store>"). */
    fun publishChecks(key: String): Set<String> = prefs.getStringSet("publish_$key", emptySet()) ?: emptySet()
    fun setPublishChecks(key: String, v: Set<String>) = prefs.edit().putStringSet("publish_$key", v).apply()

    var rated: Boolean
        get() = prefs.getBoolean("rated", false)
        set(v) = prefs.edit().putBoolean("rated", v).apply()

    fun tokenFor(server: String): String? = prefs.getString("token_" + server.hashCode(), null)
    fun setToken(server: String, token: String?) =
        prefs.edit().apply { if (token == null) remove("token_" + server.hashCode()) else putString("token_" + server.hashCode(), token) }.apply()

    companion object {
        const val DEFAULT_SERVER = "http://127.0.0.1:3000"

        fun normaliseUrl(raw: String): String {
            var s = raw.trim().trimEnd('/')
            if (s.isNotEmpty() && !s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
            return s
        }
    }
}
