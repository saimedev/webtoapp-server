package com.saime.devs.webtoapp.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.W2A
import kotlinx.coroutines.delay
import java.util.Locale

/** v4 language list: tag, native name, English name, flag. */
data class Lang(val tag: String, val native: String, val english: String, val flag: String)

val V4_LANGUAGES = listOf(
    Lang("en", "English", "English", "🇬🇧"),
    Lang("hi", "हिन्दी", "Hindi", "🇮🇳"),
    Lang("ur", "اردو", "Urdu", "🇵🇰"),
    Lang("ar", "العربية", "Arabic", "🇸🇦"),
    Lang("es", "Español", "Spanish", "🇪🇸"),
    Lang("fr", "Français", "French", "🇫🇷"),
    Lang("de", "Deutsch", "German", "🇩🇪"),
    Lang("pt", "Português", "Portuguese", "🇧🇷"),
    Lang("in", "Bahasa Indonesia", "Indonesian", "🇮🇩"),
    Lang("tr", "Türkçe", "Turkish", "🇹🇷"),
)

fun languageLabel(tag: String): String? = V4_LANGUAGES.firstOrNull { it.tag == tag }?.native

fun isOnline(ctx: Context): Boolean {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    return try {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) { true }
}

/** The v4 brand mark: violet gradient tile with a browser window + phone. */
@Composable
fun BrandMark(size: androidx.compose.ui.unit.Dp = 104.dp) {
    val u = size / 104
    Box(
        Modifier.size(size).clip(RoundedCornerShape(28 * u))
            .background(Brush.linearGradient(listOf(Color(0xFF9B74FF), Color(0xFF6A3BEF)))),
    ) {
        // browser window
        Box(Modifier.offset(14 * u, 26 * u).size(52 * u, 40 * u).clip(RoundedCornerShape(8 * u)).background(Color.White.copy(alpha = 0.28f))) {
            Column(Modifier.padding(6 * u), verticalArrangement = Arrangement.spacedBy(5 * u)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3 * u)) {
                    repeat(3) { Box(Modifier.size(4 * u).clip(CircleShape).background(Color.White.copy(alpha = 0.8f))) }
                }
                Box(Modifier.size(32 * u, 4 * u).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
                Box(Modifier.size(22 * u, 4 * u).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)))
            }
        }
        // phone
        Box(Modifier.offset(48 * u, 36 * u).size(36 * u, 54 * u).clip(RoundedCornerShape(9 * u)).background(Color.White), Alignment.Center) {
            Box(Modifier.size(20 * u).clip(CircleShape).background(Color(0xFF7C4DFF)), Alignment.Center) {
                Icon(Icons.Rounded.Public, null, Modifier.size(14 * u), tint = Color.White)
            }
        }
        Icon(Icons.Rounded.AutoAwesome, null, Modifier.offset(80 * u, 12 * u).size(12 * u), tint = Color.White)
    }
}

/** "Website to App" word mark with the dimmed "to". */
@Composable
fun BrandWordmark(fontSize: Int = 30) {
    val dim = TextDim
    Text(
        buildAnnotatedString {
            append("Website "); withStyle(SpanStyle(color = dim.copy(alpha = 0.75f), fontWeight = FontWeight.Bold)) { append("to") }; append(" App")
        },
        fontSize = fontSize.sp, lineHeight = (fontSize + 8).sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center,
    )
}

/** v4 Splash: glow + orbit around the brand mark, word mark, progress line. Shows "You're offline" when there is no network. */
@Composable
fun SplashRoute(onReady: () -> Unit) {
    val ctx = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    var offline by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        offline = false
        delay(900)
        if (isOnline(ctx)) onReady() else offline = true
    }
    BackHandler(enabled = false) {}
    if (offline) {
        Column(
            Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)).background(Soft), Alignment.Center) {
                Icon(Icons.Rounded.WifiOff, null, Modifier.size(36.dp), tint = Ink)
            }
            Spacer(Modifier.height(24.dp))
            Text("You're offline", fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text("Connect to Wi-Fi or mobile data, then try again.", fontSize = 14.sp, lineHeight = 22.sp, color = TextDim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PrimaryButton("Try again", { attempt++ }, icon = Icons.Rounded.Refresh)
        }
        return
    }
    val inf = rememberInfiniteTransition(label = "splash")
    val p by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "p")
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.align(Alignment.Center).offset(y = (-24).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(260.dp), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent)), radius = size.minDimension / 2)
                    drawCircle(accent.copy(alpha = 0.18f), radius = size.minDimension * 0.33f, style = Stroke(1.dp.toPx()))
                    drawCircle(accent, radius = 4.dp.toPx(), center = Offset(size.width / 2, size.height / 2 - size.minDimension * 0.33f))
                    drawCircle(accent.copy(alpha = 0.4f), radius = 2.5.dp.toPx(), center = Offset(size.width * 0.82f, size.height * 0.18f))
                    drawCircle(accent.copy(alpha = 0.4f), radius = 2.dp.toPx(), center = Offset(size.width * 0.12f, size.height * 0.3f))
                }
                BrandMark(104.dp)
            }
            Spacer(Modifier.height(8.dp))
            BrandWordmark()
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp).size(72.dp, 4.dp).clip(CircleShape).background(Soft)) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Brush.horizontalGradient(
                0f to accent.copy(alpha = 0f), (p * 0.9f).coerceIn(0.05f, 0.9f) to accent, 1f to accent.copy(alpha = 0.2f),
            )))
        }
    }
}

/** v4 "Choose language" screen (first run and Settings › Language). */
@Composable
fun LanguageScreen(current: String, firstRun: Boolean, onBack: (() -> Unit)?, onDone: (String) -> Unit) {
    val initial = remember {
        current.ifEmpty { if (firstRun) Locale.getDefault().language.let { l -> V4_LANGUAGES.firstOrNull { it.tag == l || (l == "id" && it.tag == "in") }?.tag ?: "en" } else "" }
    }
    var picked by remember { mutableStateOf(initial) }
    var saving by remember { mutableStateOf(false) }
    if (onBack != null) BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) BackCircle(onBack, Icons.AutoMirrored.Outlined.ArrowBack)
            Text(stringResource(R.string.choose_language), Modifier.weight(1f), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            PillButton(stringResource(R.string.done), { saving = true; onDone(picked) }, enabled = picked.isNotEmpty() || !firstRun, loading = saving)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!firstRun) LangRow(null, picked == "") { picked = "" }
            V4_LANGUAGES.forEach { l -> LangRow(l, picked == l.tag) { picked = l.tag } }
        }
    }
}

@Composable
private fun LangRow(l: Lang?, sel: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (sel) AccentSoft else Gray)
            .clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Soft).border(1.dp, Color(0x14000000), CircleShape), Alignment.Center) {
            if (l != null) Text(l.flag, fontSize = 40.sp, modifier = Modifier.requiredSize(60.dp), textAlign = TextAlign.Center, lineHeight = 60.sp)
            else Icon(Icons.Outlined.Language, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(l?.native ?: stringResource(R.string.language_system), fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(l?.english ?: stringResource(R.string.language_system_sub), fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
        }
        Box(
            Modifier.size(24.dp).clip(CircleShape).border(2.dp, if (sel) MaterialTheme.colorScheme.primary else Off, CircleShape),
            Alignment.Center,
        ) { if (sel) Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)) }
    }
}

