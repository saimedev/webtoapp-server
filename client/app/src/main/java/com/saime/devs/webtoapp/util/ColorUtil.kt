package com.saime.devs.webtoapp.util

import androidx.compose.ui.graphics.Color

fun hexToColor(hex: String, fallback: Color = Color(0xFF6750A4)): Color = try {
    val h = hex.removePrefix("#")
    when (h.length) {
        6 -> Color(("FF$h").toLong(16))
        8 -> Color((h.substring(6) + h.substring(0, 6)).toLong(16))
        else -> fallback
    }
} catch (_: Exception) { fallback }

fun colorToHex(c: Color): String {
    val r = (c.red * 255).toInt(); val g = (c.green * 255).toInt(); val b = (c.blue * 255).toInt()
    return String.format("#%02X%02X%02X", r, g, b)
}

fun hsvToHex(h: Float, s: Float, v: Float): String {
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
    return String.format("#%06X", argb and 0xFFFFFF)
}

fun hexToHsv(hex: String): FloatArray {
    val out = FloatArray(3)
    val c = hexToColor(hex)
    android.graphics.Color.RGBToHSV((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt(), out)
    return out
}
