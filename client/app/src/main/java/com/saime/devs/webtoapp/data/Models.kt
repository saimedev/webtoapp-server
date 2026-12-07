package com.saime.devs.webtoapp.data

/** Mirrors the build server's JSON (see server/src/api.ts and server/src/extras.ts). */
data class AppDto(
    val id: String,
    val name: String,
    val websiteUrl: String,
    val packageName: String,
    val themeColor: String,
    val splashColor: String,
    val orientation: String,
    val versionName: String,
    val versionCode: Int,
    val pullToRefresh: Boolean,
    val loader: Boolean,
    val fullScreenMode: Boolean,
    val navigationButtons: Boolean,
    val externalLinksInBrowser: Boolean,
    val notificationsEnabled: Boolean,
    val iconUrl: String?,
    val hasCustomIcon: Boolean,
    val hasSplashImage: Boolean = false,
    val splashImageUrl: String? = null,
    val hasGoogleServices: Boolean = false,
    val extras: Extras? = null,
    val hasKeystore: Boolean,
    val keystoreUrl: String?,
    val status: String,
    val latestBuild: BuildDto?,
    val createdAt: String,
    val updatedAt: String,
)

data class NavItemDto(val title: String = "", val url: String = "/", val icon: String = "globe")

/**
 * Extended options (server: extras.ts). Defaults match the server's so an older server
 * that doesn't send `extras` still gives a sane form.
 */
data class Extras(
    val category: String = "other",
    val description: String = "",
    val secondaryColor: String = "",
    val statusBarColor: String = "",
    val darkMode: String = "off",
    val splashDurationMs: Int = 1000,
    val loaderStyle: String = "bar",
    val userAgentMode: String = "default",
    val customUserAgent: String = "",
    val enableJavaScript: Boolean = true,
    val enableDomStorage: Boolean = true,
    val enableZoom: Boolean = true,
    val acceptCookies: Boolean = true,
    val thirdPartyCookies: Boolean = true,
    val cacheMode: String = "default",
    val enableOfflineCache: Boolean = true,
    val showNoInternetAlert: Boolean = false,
    val offlineTitle: String = "",
    val offlineMessage: String = "",
    val allowFileDownloads: Boolean = true,
    val allowFileUploads: Boolean = true,
    val customCss: String = "",
    val customJs: String = "",
    val jsBridge: Boolean = true,
    val internalHosts: List<String> = emptyList(),
    val permissionLocation: Boolean = true,
    val permissionCamera: Boolean = true,
    val permissionMicrophone: Boolean = true,
    val permissionStorage: Boolean = true,
    val keepScreenOn: Boolean = false,
    val exitConfirmation: Boolean = false,
    val exitDialogTitle: String = "",
    val exitDialogMessage: String = "",
    val doubleBackToExit: Boolean = true,
    val deepLinksEnabled: Boolean = false,
    val deepLinkHosts: List<String> = emptyList(),
    val customScheme: String = "",
    val toolbarEnabled: Boolean = false,
    val toolbarTitle: String = "",
    val drawerEnabled: Boolean = false,
    val drawerItems: List<NavItemDto> = emptyList(),
    val drawerHeaderSubtitle: String = "",
    val bottomBarEnabled: Boolean = false,
    val bottomBarItems: List<NavItemDto> = emptyList(),
    val fabEnabled: Boolean = false,
    val fabAction: String = "share",
    val fabValue: String = "",
    val fabIcon: String = "share",
    val fabColor: String = "",
    val ratingDialogEnabled: Boolean = false,
    val ratingAfterLaunches: Int = 5,
    val shareAppEnabled: Boolean = true,
    val shareText: String = "",
    val privacyPolicyUrl: String = "",
    val privacyConsentOnFirstLaunch: Boolean = false,
    val adsEnabled: Boolean = false,
    val adsUseTestIds: Boolean = false,
    val admobAppId: String = "",
    val bannerAdId: String = "",
    val interstitialAdId: String = "",
    val interstitialEveryNPages: Int = 5,
    val interstitialMinIntervalSec: Int = 60,
    val rewardedAdId: String = "",
    val nativeAdId: String = "",
    val appOpenAdId: String = "",
    val pushEnabled: Boolean = false,
    val pushTopic: String = "all",
    val analyticsEnabled: Boolean = false,
    val crashlyticsEnabled: Boolean = false,
    val validateUrlBeforeBuild: Boolean = true,
) {
    /** Gson leaves missing fields null even for non-null Kotlin types; re-apply defaults. */
    fun sane(): Extras {
        val d = Extras()
        @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS")
        return copy(
            category = category ?: d.category, description = description ?: "", secondaryColor = secondaryColor ?: "",
            statusBarColor = statusBarColor ?: "", darkMode = darkMode ?: d.darkMode, loaderStyle = loaderStyle ?: d.loaderStyle,
            userAgentMode = userAgentMode ?: d.userAgentMode, customUserAgent = customUserAgent ?: "", cacheMode = cacheMode ?: d.cacheMode,
            offlineTitle = offlineTitle ?: "", offlineMessage = offlineMessage ?: "", customCss = customCss ?: "", customJs = customJs ?: "",
            internalHosts = internalHosts ?: emptyList(), exitDialogTitle = exitDialogTitle ?: "", exitDialogMessage = exitDialogMessage ?: "",
            deepLinkHosts = deepLinkHosts ?: emptyList(), customScheme = customScheme ?: "", toolbarTitle = toolbarTitle ?: "",
            drawerItems = drawerItems ?: emptyList(), drawerHeaderSubtitle = drawerHeaderSubtitle ?: "", bottomBarItems = bottomBarItems ?: emptyList(),
            fabAction = fabAction ?: d.fabAction, fabValue = fabValue ?: "", fabIcon = fabIcon ?: d.fabIcon, fabColor = fabColor ?: "",
            shareText = shareText ?: "", privacyPolicyUrl = privacyPolicyUrl ?: "", admobAppId = admobAppId ?: "", bannerAdId = bannerAdId ?: "",
            interstitialAdId = interstitialAdId ?: "", rewardedAdId = rewardedAdId ?: "", nativeAdId = nativeAdId ?: "", appOpenAdId = appOpenAdId ?: "",
            pushTopic = pushTopic ?: d.pushTopic,
        )
    }

    /** Short labels of switched-on features, for chips on review / details screens. */
    fun featureLabels(app: AppForm): List<String> = buildList {
        if (app.pullToRefresh) add("Pull to refresh")
        if (app.loader) add("Loader ($loaderStyle)")
        if (app.fullScreenMode) add("Full screen")
        if (app.navigationButtons) add("Nav buttons")
        if (app.externalLinksInBrowser) add("External links in browser")
        if (app.notificationsEnabled) add("Web notifications")
        if (darkMode != "off") add("Dark mode: $darkMode")
        if (toolbarEnabled) add("Toolbar")
        if (drawerEnabled) add("Drawer menu (${drawerItems.size})")
        if (bottomBarEnabled) add("Bottom bar (${bottomBarItems.size})")
        if (fabEnabled) add("Button: $fabAction")
        if (userAgentMode != "default") add("UA: $userAgentMode")
        if (cacheMode != "default") add("Cache: $cacheMode")
        if (enableOfflineCache) add("Offline cache")
        if (showNoInternetAlert) add("No-internet alert")
        if (allowFileDownloads) add("Downloads")
        if (allowFileUploads) add("Uploads")
        if (customCss.isNotBlank()) add("Custom CSS")
        if (customJs.isNotBlank()) add("Custom JS")
        if (jsBridge) add("JS bridge")
        if (keepScreenOn) add("Keep screen on")
        if (exitConfirmation) add("Exit dialog")
        if (deepLinksEnabled) add("App links")
        if (customScheme.isNotBlank()) add("$customScheme://")
        if (ratingDialogEnabled) add("Rate dialog")
        if (shareAppEnabled) add("Share app")
        if (privacyPolicyUrl.isNotBlank()) add("Privacy policy")
        if (adsEnabled) add(if (adsUseTestIds) "AdMob (test)" else "AdMob")
        if (pushEnabled) add("Push (FCM)")
        if (analyticsEnabled) add("Analytics")
        if (crashlyticsEnabled) add("Crashlytics")
    }
}

data class BuildDto(
    val id: String,
    val appId: String,
    val status: String,
    val versionName: String,
    val versionCode: Int,
    val queuePosition: Int,
    val errorMessage: String?,
    val apkDownloadUrl: String?,
    val aabDownloadUrl: String?,
    val apkSize: Long?,
    val aabSize: Long?,
    val createdAt: String,
    val startedAt: String?,
    val finishedAt: String?,
    val logTail: List<String>? = null,
    val stage: String? = null,
    val progress: Int? = null,
) {
    val isActive get() = status == "QUEUED" || status == "IN_PROGRESS"
}

data class Page<T>(val page: Int, val limit: Int, val items: List<T>, val total: Int? = null)

data class DeviceRequest(val deviceId: String, val label: String, val registrationSecret: String?)
data class DeviceToken(val token: String, val ownerId: String)
data class Health(
    val ok: Boolean,
    val name: String?,
    val version: String?,
    val workers: Int?,
    val activeBuilds: Int?,
    val androidHomeConfigured: Boolean?,
    val javaHomeConfigured: Boolean?,
    val registrationOpen: Boolean?,
)
data class ApiError(val error: String?, val message: String?, val details: Map<String, String>?)

data class Me(
    val ownerId: String?,
    val isAdmin: Boolean = false,
    val displayName: String? = null,
    val deviceLabel: String? = null,
    val createdAt: String? = null,
    val appCount: Int? = null,
)
data class MePatch(val displayName: String)

data class SiteInfo(
    val reachable: Boolean,
    val status: Int?,
    val finalUrl: String?,
    val https: Boolean?,
    val title: String?,
    val siteName: String?,
    val description: String?,
    val themeColor: String?,
    val iconCandidates: List<String>?,
    val error: String?,
    val loadMs: Int?,
)

data class TemplateDto(
    val id: String,
    val title: String,
    val description: String?,
    val category: String?,
    val themeColor: String?,
    val secondaryColor: String?,
    val app: Map<String, Any>?,
    val extras: Map<String, Any>?,
)
data class Templates(val items: List<TemplateDto>)

data class DuplicateRequest(val name: String? = null, val packageName: String? = null)

/** Form state for create / edit (top-level v1 fields + extras). */
data class AppForm(
    val name: String = "",
    val websiteUrl: String = "https://",
    val packageName: String = "",
    val themeColor: String = "#6750A4",
    val splashColor: String = "#6750A4",
    val orientation: String = "auto",
    val versionName: String = "1.0.0",
    val versionCode: String = "1",
    val pullToRefresh: Boolean = true,
    val loader: Boolean = true,
    val fullScreenMode: Boolean = false,
    val navigationButtons: Boolean = false,
    val externalLinksInBrowser: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val extras: Extras = Extras(),
) {
    fun toFields(includePackage: Boolean, extrasJson: String): Map<String, String> = buildMap {
        put("name", name.trim())
        put("websiteUrl", websiteUrl.trim())
        if (includePackage && packageName.isNotBlank()) put("packageName", packageName.trim())
        put("themeColor", themeColor)
        put("splashColor", splashColor)
        put("orientation", orientation)
        put("versionName", versionName.trim())
        put("versionCode", versionCode.trim())
        put("pullToRefresh", pullToRefresh.toString())
        put("loader", loader.toString())
        put("fullScreenMode", fullScreenMode.toString())
        put("navigationButtons", navigationButtons.toString())
        put("externalLinksInBrowser", externalLinksInBrowser.toString())
        put("notificationsEnabled", notificationsEnabled.toString())
        put("extras", extrasJson)
    }

    companion object {
        fun from(a: AppDto) = AppForm(
            name = a.name, websiteUrl = a.websiteUrl, packageName = a.packageName, themeColor = a.themeColor,
            splashColor = a.splashColor, orientation = a.orientation, versionName = a.versionName,
            versionCode = a.versionCode.toString(), pullToRefresh = a.pullToRefresh, loader = a.loader,
            fullScreenMode = a.fullScreenMode, navigationButtons = a.navigationButtons,
            externalLinksInBrowser = a.externalLinksInBrowser, notificationsEnabled = a.notificationsEnabled,
            extras = (a.extras ?: Extras()).sane(),
        )
    }
}

object Options {
    val ICONS = listOf(
        "home", "search", "cart", "user", "heart", "bell", "info", "settings", "phone", "mail", "star", "share", "chat", "map",
        "calendar", "video", "list", "grid", "bag", "globe", "news", "book", "music", "camera", "whatsapp", "reload", "back",
        "forward", "menu", "plus",
    )
    val CATEGORIES = listOf("business", "store", "blog", "news", "education", "saas", "portfolio", "restaurant", "social", "other")
    val FAB_ACTIONS = listOf("whatsapp", "call", "email", "sms", "url", "share", "reload", "home", "scrollTop")
}
