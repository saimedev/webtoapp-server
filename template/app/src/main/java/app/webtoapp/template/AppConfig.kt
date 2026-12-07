package app.webtoapp.template

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/** One drawer / bottom-bar entry. `url` may be a full URL, a path ("/shop") or tel:/mailto:/... */
data class NavItem(val title: String, val url: String, val icon: String)

data class AdsConfig(
    val enabled: Boolean,
    val testMode: Boolean,
    val bannerAdId: String,
    val interstitialAdId: String,
    val interstitialEveryNPages: Int,
    val interstitialMinIntervalSec: Int,
    val rewardedAdId: String,
    val nativeAdId: String,
    val appOpenAdId: String,
)

/** Mirrors assets/config.json written by the build server (schema 1 files still load with defaults). */
data class AppConfig(
    val name: String,
    val url: String,
    val packageName: String,
    val versionName: String,
    val themeColor: Int,
    val splashColor: Int,
    val orientation: String,
    val pullToRefresh: Boolean,
    val loader: Boolean,
    val fullScreenMode: Boolean,
    val navigationButtons: Boolean,
    val externalLinksInBrowser: Boolean,
    val notificationsEnabled: Boolean,
    val hasSplashImage: Boolean,
    val description: String,
    val secondaryColor: Int,
    val statusBarColor: Int,
    val darkMode: String,
    val splashDurationMs: Int,
    val loaderStyle: String,
    val userAgentMode: String,
    val customUserAgent: String,
    val enableJavaScript: Boolean,
    val enableDomStorage: Boolean,
    val enableZoom: Boolean,
    val acceptCookies: Boolean,
    val thirdPartyCookies: Boolean,
    val cacheMode: String,
    val enableOfflineCache: Boolean,
    val showNoInternetAlert: Boolean,
    val offlineTitle: String,
    val offlineMessage: String,
    val allowFileDownloads: Boolean,
    val allowFileUploads: Boolean,
    val customCss: String,
    val customJs: String,
    val jsBridge: Boolean,
    val internalHosts: List<String>,
    val permissionLocation: Boolean,
    val permissionCamera: Boolean,
    val permissionMicrophone: Boolean,
    val keepScreenOn: Boolean,
    val exitConfirmation: Boolean,
    val exitDialogTitle: String,
    val exitDialogMessage: String,
    val doubleBackToExit: Boolean,
    val deepLinksEnabled: Boolean,
    val toolbarEnabled: Boolean,
    val toolbarTitle: String,
    val drawerEnabled: Boolean,
    val drawerItems: List<NavItem>,
    val drawerHeaderSubtitle: String,
    val bottomBarEnabled: Boolean,
    val bottomBarItems: List<NavItem>,
    val fabEnabled: Boolean,
    val fabAction: String,
    val fabValue: String,
    val fabIcon: String,
    val fabColor: Int,
    val ratingDialogEnabled: Boolean,
    val ratingAfterLaunches: Int,
    val shareAppEnabled: Boolean,
    val shareText: String,
    val privacyPolicyUrl: String,
    val privacyConsentOnFirstLaunch: Boolean,
    val ads: AdsConfig,
    val pushEnabled: Boolean,
    val pushTopic: String,
) {
    companion object {
        /** "#RRGGBB" or "#RRGGBBAA" (CSS order) -> ARGB int. */
        fun parseColor(hex: String?, fallback: Int): Int {
            if (hex.isNullOrBlank()) return fallback
            return try {
                val h = hex.removePrefix("#")
                when (h.length) {
                    6 -> Color.parseColor("#$h")
                    8 -> Color.parseColor("#${h.substring(6)}${h.substring(0, 6)}")
                    else -> fallback
                }
            } catch (_: IllegalArgumentException) {
                fallback
            }
        }

        private fun items(a: JSONArray?): List<NavItem> {
            if (a == null) return emptyList()
            return (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url")
                if (url.isBlank()) null else NavItem(o.optString("title", url), url, o.optString("icon", "globe"))
            }
        }

        private fun strings(a: JSONArray?): List<String> =
            if (a == null) emptyList() else (0 until a.length()).map { a.optString(it).lowercase() }.filter { it.isNotBlank() }

        fun load(context: Context): AppConfig {
            val j = try {
                context.assets.open("config.json").bufferedReader().use { JSONObject(it.readText()) }
            } catch (_: Exception) {
                JSONObject()
            }
            return parse(j, context.packageName)
        }

        fun parse(j: JSONObject, pkg: String): AppConfig {
            val theme = parseColor(j.optString("themeColor"), Color.parseColor("#3F51B5"))
            val secondary = parseColor(j.optString("secondaryColor"), theme)
            val a = j.optJSONObject("ads") ?: JSONObject()
            val p = j.optJSONObject("push") ?: JSONObject()
            val name = j.optString("name", "WebToApp")
            return AppConfig(
                name = name,
                url = j.optString("url", "https://example.com"),
                packageName = j.optString("packageName", pkg),
                versionName = j.optString("versionName", "1.0"),
                themeColor = theme,
                splashColor = parseColor(j.optString("splashColor"), theme),
                orientation = j.optString("orientation", "auto"),
                pullToRefresh = j.optBoolean("pullToRefresh", true),
                loader = j.optBoolean("loader", true),
                fullScreenMode = j.optBoolean("fullScreenMode", false),
                navigationButtons = j.optBoolean("navigationButtons", false),
                externalLinksInBrowser = j.optBoolean("externalLinksInBrowser", true),
                notificationsEnabled = j.optBoolean("notificationsEnabled", false),
                hasSplashImage = j.optBoolean("hasSplashImage", false),
                description = j.optString("description", ""),
                secondaryColor = secondary,
                statusBarColor = parseColor(j.optString("statusBarColor"), theme),
                darkMode = j.optString("darkMode", "off"),
                splashDurationMs = j.optInt("splashDurationMs", 1000).coerceIn(0, 10_000),
                loaderStyle = j.optString("loaderStyle", "bar"),
                userAgentMode = j.optString("userAgentMode", "default"),
                customUserAgent = j.optString("customUserAgent", ""),
                enableJavaScript = j.optBoolean("enableJavaScript", true),
                enableDomStorage = j.optBoolean("enableDomStorage", true),
                enableZoom = j.optBoolean("enableZoom", true),
                acceptCookies = j.optBoolean("acceptCookies", true),
                thirdPartyCookies = j.optBoolean("thirdPartyCookies", true),
                cacheMode = j.optString("cacheMode", "default"),
                enableOfflineCache = j.optBoolean("enableOfflineCache", true),
                showNoInternetAlert = j.optBoolean("showNoInternetAlert", false),
                offlineTitle = j.optString("offlineTitle", ""),
                offlineMessage = j.optString("offlineMessage", ""),
                allowFileDownloads = j.optBoolean("allowFileDownloads", true),
                allowFileUploads = j.optBoolean("allowFileUploads", true),
                customCss = j.optString("customCss", ""),
                customJs = j.optString("customJs", ""),
                jsBridge = j.optBoolean("jsBridge", true),
                internalHosts = strings(j.optJSONArray("internalHosts")),
                permissionLocation = j.optBoolean("permissionLocation", true),
                permissionCamera = j.optBoolean("permissionCamera", true),
                permissionMicrophone = j.optBoolean("permissionMicrophone", true),
                keepScreenOn = j.optBoolean("keepScreenOn", false),
                exitConfirmation = j.optBoolean("exitConfirmation", false),
                exitDialogTitle = j.optString("exitDialogTitle", ""),
                exitDialogMessage = j.optString("exitDialogMessage", ""),
                doubleBackToExit = j.optBoolean("doubleBackToExit", true),
                deepLinksEnabled = j.optBoolean("deepLinksEnabled", false),
                toolbarEnabled = j.optBoolean("toolbarEnabled", false),
                toolbarTitle = j.optString("toolbarTitle", name).ifBlank { name },
                drawerEnabled = j.optBoolean("drawerEnabled", false),
                drawerItems = items(j.optJSONArray("drawerItems")),
                drawerHeaderSubtitle = j.optString("drawerHeaderSubtitle", ""),
                bottomBarEnabled = j.optBoolean("bottomBarEnabled", false),
                bottomBarItems = items(j.optJSONArray("bottomBarItems")).take(5),
                fabEnabled = j.optBoolean("fabEnabled", false),
                fabAction = j.optString("fabAction", "share"),
                fabValue = j.optString("fabValue", ""),
                fabIcon = j.optString("fabIcon", "share"),
                fabColor = parseColor(j.optString("fabColor"), secondary),
                ratingDialogEnabled = j.optBoolean("ratingDialogEnabled", false),
                ratingAfterLaunches = j.optInt("ratingAfterLaunches", 5).coerceAtLeast(1),
                shareAppEnabled = j.optBoolean("shareAppEnabled", true),
                shareText = j.optString("shareText", ""),
                privacyPolicyUrl = j.optString("privacyPolicyUrl", ""),
                privacyConsentOnFirstLaunch = j.optBoolean("privacyConsentOnFirstLaunch", false),
                ads = AdsConfig(
                    enabled = a.optBoolean("enabled", false),
                    testMode = a.optBoolean("testMode", false),
                    bannerAdId = a.optString("bannerAdId", ""),
                    interstitialAdId = a.optString("interstitialAdId", ""),
                    interstitialEveryNPages = a.optInt("interstitialEveryNPages", 5).coerceAtLeast(1),
                    interstitialMinIntervalSec = a.optInt("interstitialMinIntervalSec", 60).coerceAtLeast(0),
                    rewardedAdId = a.optString("rewardedAdId", ""),
                    nativeAdId = a.optString("nativeAdId", ""),
                    appOpenAdId = a.optString("appOpenAdId", ""),
                ),
                pushEnabled = p.optBoolean("enabled", false),
                pushTopic = p.optString("topic", "all"),
            )
        }
    }
}
