package com.saime.devs.webtoapp.util

import java.net.URI
import java.text.Normalizer

/** Client-side mirror of server/src/validation.ts so the form can show errors instantly. */
object Validation {
    private val RESERVED = (
        "abstract assert boolean break byte case catch char class const continue default do double else enum " +
            "extends final finally float for goto if implements import instanceof int interface long native new " +
            "package private protected public return short static strictfp super switch synchronized this throw " +
            "throws transient try void volatile while true false null fun val var object typealias when is in as"
        ).split(" ").toSet()
    private val PACKAGE_RE = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    private val HEX_RE = Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

    fun isValidPackage(p: String): Boolean =
        p.length <= 150 && PACKAGE_RE.matches(p) && p.split('.').none { it.lowercase() in RESERVED }

    fun isValidColor(c: String) = HEX_RE.matches(c)

    fun isValidUrl(u: String): Boolean = try {
        val uri = URI(u.trim())
        (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank() && uri.userInfo == null
    } catch (_: Exception) { false }

    fun hostOf(u: String): String? = try { URI(u.trim()).host?.removePrefix("www.") } catch (_: Exception) { null }

    private fun slug(s: String) = Normalizer.normalize(s, Normalizer.Form.NFKD).lowercase()
        .replace(Regex("[^a-z0-9]+"), "").replace(Regex("^[0-9]+"), "")

    fun suggestPackage(name: String, url: String?, prefix: String = "app.webtoapp"): String {
        val host = url?.let { hostOf(it) }
        if (host != null) {
            val segs = host.split('.').filter { it.isNotEmpty() }.reversed().map(::slug).filter { it.isNotEmpty() }
                .map { if (it in RESERVED) "${it}_" else it }
            if (segs.size >= 2) {
                val c = segs.joinToString(".")
                if (isValidPackage(c)) return c
            }
        }
        val s = slug(name).ifEmpty { "myapp" }
        return "$prefix.${if (s in RESERVED) "${s}_" else s}".take(150)
    }

    private val ADMOB_APP = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
    private val ADMOB_UNIT = Regex("^ca-app-pub-\\d{16}/\\d{10}$")
    private val HOST = Regex("^(\\*\\.)?([a-z0-9](-?[a-z0-9])*)(\\.[a-z0-9](-?[a-z0-9])*)+$")
    private val LINK = Regex("^(tel|mailto|sms|whatsapp|intent|geo):.+", RegexOption.IGNORE_CASE)

    fun isValidLink(u: String) = u.startsWith("/") || isValidUrl(u) || LINK.matches(u.trim())
    fun isValidHost(h: String) = HOST.matches(h.trim().lowercase())

    /** Mirrors the server's extras rules (server/src/extras.ts) for instant feedback. */
    fun extrasErrors(e: com.saime.devs.webtoapp.data.Extras, hasGoogleServices: Boolean): Map<String, String> = buildMap {
        if (e.adsEnabled && !e.adsUseTestIds) {
            if (!ADMOB_APP.matches(e.admobAppId.trim())) put("extras.admobAppId", "AdMob app ID looks like ca-app-pub-1234567890123456~1234567890")
            val units = listOf(e.bannerAdId, e.interstitialAdId, e.rewardedAdId, e.nativeAdId, e.appOpenAdId).map { it.trim() }
            if (units.all { it.isEmpty() }) put("extras.bannerAdId", "Add at least one ad unit ID")
            if (units.any { it.isNotEmpty() && !ADMOB_UNIT.matches(it) }) put("extras.bannerAdId", "Ad unit IDs look like ca-app-pub-1234567890123456/1234567890")
        }
        if (e.userAgentMode == "custom" && e.customUserAgent.isBlank()) put("extras.customUserAgent", "Enter a user agent or pick another mode")
        if (e.fabEnabled && e.fabAction in setOf("whatsapp", "call", "sms", "email", "url") && e.fabValue.isBlank())
            put("extras.fabValue", "The floating button needs a number, e-mail or link")
        if (e.bottomBarEnabled && e.bottomBarItems.size !in 2..5) put("extras.bottomBarItems", "Bottom bar needs 2 to 5 items")
        if (e.drawerEnabled && e.drawerItems.isEmpty()) put("extras.drawerItems", "Add at least one menu item")
        (e.drawerItems + e.bottomBarItems).firstOrNull { it.title.isBlank() || !isValidLink(it.url) }?.let {
            put("extras.drawerItems", "Each menu item needs a title and a link like /page or https://…")
        }
        if ((e.internalHosts + e.deepLinkHosts).any { !isValidHost(it) }) put("extras.internalHosts", "Domains look like shop.example.com")
        if (e.customScheme.isNotBlank() && !Regex("^[a-z][a-z0-9+.-]{1,30}$").matches(e.customScheme)) put("extras.customScheme", "Scheme: letters/digits like myapp")
        if (e.privacyPolicyUrl.isNotBlank() && !isValidUrl(e.privacyPolicyUrl)) put("extras.privacyPolicyUrl", "Enter a full https:// link")
        if ((e.pushEnabled || e.analyticsEnabled || e.crashlyticsEnabled) && !hasGoogleServices)
            put("googleServicesJson", "Upload google-services.json for push / analytics / crashlytics")
        if (!Regex("^[a-zA-Z0-9-_.~%]{1,100}$").matches(e.pushTopic)) put("extras.pushTopic", "Topic: letters, digits, - _ . ~ %")
    }

    /** "my-shop.com" -> "My Shop" */
    fun suggestName(url: String): String {
        val host = hostOf(url) ?: return ""
        val first = host.split('.').firstOrNull().orEmpty()
        return first.split('-', '_').filter { it.isNotEmpty() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }.take(50)
    }
}
