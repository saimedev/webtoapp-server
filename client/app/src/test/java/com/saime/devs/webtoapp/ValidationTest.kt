package com.saime.devs.webtoapp

import com.saime.devs.webtoapp.data.SettingsStore
import com.saime.devs.webtoapp.util.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {
    @Test fun packages() {
        assertTrue(Validation.isValidPackage("com.example.app"))
        assertFalse(Validation.isValidPackage("com.class.app"))
        assertFalse(Validation.isValidPackage("app"))
        assertEquals("pk.myshop", Validation.suggestPackage("Shop", "https://www.myshop.pk/x"))
        assertEquals("app.webtoapp.mycoolshop", Validation.suggestPackage("My Cool Shop!", null))
    }

    @Test fun urlsAndNames() {
        assertTrue(Validation.isValidUrl("https://example.com"))
        assertFalse(Validation.isValidUrl("javascript:alert(1)"))
        assertEquals("My Shop", Validation.suggestName("https://www.my-shop.com/"))
    }

    @Test fun serverUrlNormalised() {
        assertEquals("http://192.168.1.5:3000", SettingsStore.normaliseUrl(" 192.168.1.5:3000/ "))
        assertEquals("https://x.com", SettingsStore.normaliseUrl("https://x.com/"))
    }
}
