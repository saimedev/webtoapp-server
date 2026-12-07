package com.saime.devs.webtoapp

import com.google.gson.Gson
import com.saime.devs.webtoapp.data.AppDto
import com.saime.devs.webtoapp.data.Extras
import com.saime.devs.webtoapp.data.NavItemDto
import com.saime.devs.webtoapp.util.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasTest {
    private val gson = Gson()

    @Test fun defaultsMatchServer() {
        val e = Extras()
        assertEquals("off", e.darkMode)
        assertEquals(1000, e.splashDurationMs)
        assertEquals("default", e.userAgentMode)
        assertEquals("all", e.pushTopic)
        assertTrue(e.allowFileDownloads && e.allowFileUploads && e.jsBridge)
        assertFalse(e.adsEnabled || e.pushEnabled || e.analyticsEnabled || e.crashlyticsEnabled)
        assertTrue(Validation.extrasErrors(e, hasGoogleServices = false).isEmpty())
    }

    @Test fun gsonKeepsDefaultsForMissingKeys() {
        val e = gson.fromJson("""{"darkMode":"force","drawerEnabled":true}""", Extras::class.java).sane()
        assertEquals("force", e.darkMode)
        assertTrue(e.drawerEnabled)
        assertEquals("all", e.pushTopic)
        assertEquals(5, e.ratingAfterLaunches)
        assertEquals(emptyList<NavItemDto>(), e.bottomBarItems)
    }

    @Test fun oldServerWithoutExtras() {
        val a = gson.fromJson("""{"id":"a1","name":"Shop","packageName":"com.shop.app","websiteUrl":"https://shop.com"}""", AppDto::class.java)
        assertEquals("off", (a.extras ?: Extras()).sane().darkMode)
    }

    @Test fun adsValidation() {
        val bad = Extras(adsEnabled = true, admobAppId = "nope")
        val errs = Validation.extrasErrors(bad, false)
        assertTrue(errs.containsKey("extras.admobAppId"))
        assertTrue(errs.containsKey("extras.bannerAdId"))
        assertTrue(Validation.extrasErrors(bad.copy(adsUseTestIds = true), false).isEmpty())
        val ok = bad.copy(admobAppId = "ca-app-pub-1234567890123456~1234567890", bannerAdId = "ca-app-pub-1234567890123456/1234567890")
        assertTrue(Validation.extrasErrors(ok, false).isEmpty())
    }

    @Test fun firebaseNeedsGoogleServices() {
        val e = Extras(pushEnabled = true)
        assertTrue(Validation.extrasErrors(e, false).containsKey("googleServicesJson"))
        assertTrue(Validation.extrasErrors(e, true).isEmpty())
        assertTrue(Validation.extrasErrors(e.copy(pushTopic = "bad topic!"), true).containsKey("extras.pushTopic"))
    }

    @Test fun navigationValidation() {
        val one = listOf(NavItemDto("Home", "/", "home"))
        assertTrue(Validation.extrasErrors(Extras(bottomBarEnabled = true, bottomBarItems = one), false).containsKey("extras.bottomBarItems"))
        assertTrue(Validation.extrasErrors(Extras(drawerEnabled = true), false).containsKey("extras.drawerItems"))
        val badLink = listOf(NavItemDto("Home", "not a link", "home"))
        assertTrue(Validation.extrasErrors(Extras(drawerEnabled = true, drawerItems = badLink), false).containsKey("extras.drawerItems"))
        assertTrue(Validation.extrasErrors(Extras(drawerEnabled = true, drawerItems = one), false).isEmpty())
        assertTrue(Validation.extrasErrors(Extras(fabEnabled = true, fabAction = "whatsapp"), false).containsKey("extras.fabValue"))
        assertTrue(Validation.extrasErrors(Extras(internalHosts = listOf("bad host")), false).containsKey("extras.internalHosts"))
        assertTrue(Validation.extrasErrors(Extras(customScheme = "My App"), false).containsKey("extras.customScheme"))
        assertTrue(Validation.extrasErrors(Extras(userAgentMode = "custom"), false).containsKey("extras.customUserAgent"))
    }

    @Test fun links() {
        assertTrue(Validation.isValidLink("/cart"))
        assertTrue(Validation.isValidLink("https://x.com/a"))
        assertTrue(Validation.isValidHost("shop.example.com"))
        assertTrue(Validation.isValidHost("*.example.com"))
        assertFalse(Validation.isValidHost("exa mple"))
    }
}
