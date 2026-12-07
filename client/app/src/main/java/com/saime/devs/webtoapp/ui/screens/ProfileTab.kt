package com.saime.devs.webtoapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.BuildConfig
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.WebToAppApplication
import com.saime.devs.webtoapp.ui.ProfileViewModel
import com.saime.devs.webtoapp.ui.SettingsViewModel
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.Gold
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.OnGold
import com.saime.devs.webtoapp.ui.theme.Star
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.Tile
import com.saime.devs.webtoapp.ui.theme.W2A

/** v4 Settings tab: Go Pro banner, Build server, General, Appearance, Support, About. */
@Composable
fun ProfileTab(
    vm: ProfileViewModel,
    server: SettingsViewModel,
    nav: Nav,
    themeMode: String,
    language: String,
    onThemeMode: (String) -> Unit,
    onServerChanged: () -> Unit = {},
) {
    val s by vm.state.collectAsState()
    val sv by server.state.collectAsState()
    val ctx = LocalContext.current
    val store = (ctx.applicationContext as WebToAppApplication).settings
    var notifications by remember { mutableStateOf(store.notifications) }
    var rateDialog by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(s.message) { s.message?.let { snack.showSnackbar(it); vm.clearMessage() } }
    LaunchedEffect(Unit) { vm.load(); server.reload(); server.test() }
    LaunchedEffect(sv.health, sv.error) { if (sv.health != null || sv.error != null) onServerChanged() }

    if (rateDialog) RateDialog(onDismiss = { rateDialog = false }) { stars ->
        rateDialog = false
        store.rated = true
        if (stars >= 4) {
            val uri = Uri.parse("market://details?id=${ctx.packageName}")
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
        }
    }

    Box(Modifier.fillMaxSize().background(W2A.c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 16.dp, top = 16.dp), Alignment.CenterStart) {
                PageTitle(stringResource(R.string.nav_profile))
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Go Pro gold banner
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GoldBrush).clickable(onClick = nav.pro).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF3A2400)), Alignment.Center) {
                        Icon(CrownIcon, null, Modifier.size(24.dp), tint = Gold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.go_pro), fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = OnGold)
                        Text(stringResource(R.string.go_pro_sub), fontSize = 12.sp, lineHeight = 16.sp, color = OnGold.copy(alpha = 0.75f))
                    }
                    Row(
                        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF3A2400)).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.upgrade), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Gold)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Gold)
                    }
                }

                // Build server
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.build_server))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = sv.serverUrl, onValueChange = { v -> server.edit { it.copy(serverUrl = v.trim()) } },
                                singleLine = true, placeholder = { Text("https://build.yourserver.com", color = TextDim) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink, fontWeight = FontWeight.SemiBold),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(container = W2A.c.bg), modifier = Modifier.weight(1f),
                            )
                            PrimaryButton(stringResource(R.string.save), { server.test() }, Modifier, loading = sv.testing, height = 52.dp)
                        }
                        val (dot, msg) = when {
                            sv.testing -> TextDim to stringResource(R.string.checking)
                            sv.health != null -> Success to stringResource(R.string.server_connected)
                            sv.error != null -> Danger to stringResource(R.string.server_cant_reach)
                            else -> TextDim to ""
                        }
                        if (msg.isNotEmpty()) Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(dot)); Spacer(Modifier.width(6.dp))
                            Text(msg, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = dot)
                        }
                    }
                }

                // General
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.section_general))
                    GrayCard {
                        LinkRow(Icons.Rounded.Translate, Tile.Blue, stringResource(R.string.language),
                            languageLabel(language) ?: stringResource(R.string.language_system)) { nav.language() }
                        RowDivider()
                        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconTile(Icons.Rounded.Notifications, Tile.Orange, size = 36.dp, radius = 10.dp, iconSize = 20.dp)
                            Text(stringResource(R.string.notifications), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            W2ASwitch(notifications, { notifications = it; store.notifications = it })
                        }
                    }
                }

                // Appearance
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.appearance))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark).forEach { (k, l) ->
                            val sel = themeMode == k
                            Row(
                                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else W2A.c.bg)
                                    .clickable(role = Role.RadioButton) { onThemeMode(k) }.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (sel) { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Color.White); Spacer(Modifier.width(4.dp)) }
                                Text(stringResource(l), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else Ink)
                            }
                        }
                    }
                }

                // Support
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.section_support))
                    GrayCard {
                        LinkRow(Icons.AutoMirrored.Rounded.HelpOutline, Tile.Green, stringResource(R.string.help_faq)) { nav.help() }
                        RowDivider()
                        LinkRow(Icons.Rounded.HeadsetMic, Tile.Purple, stringResource(R.string.expert_support)) { nav.support() }
                        RowDivider()
                        LinkRow(Icons.Rounded.Star, Tile.Amber, stringResource(R.string.rate_us)) { rateDialog = true }
                        RowDivider()
                        LinkRow(Icons.Rounded.Share, Tile.Pink, stringResource(R.string.share_app)) {
                            val text = ctx.getString(R.string.share_app_text)
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                        }
                    }
                }

                // Account (display name on your build server) + advanced server access
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.section_account))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Icons.Rounded.Person, Tile.Slate, size = 36.dp, radius = 10.dp, iconSize = 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.me?.displayName?.ifBlank { null } ?: (s.me?.deviceLabel ?: "WebToApp"), fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                s.me?.appCount?.let { Text(stringResource(R.string.apps_count, it), fontSize = 12.sp, color = TextDim) }
                            }
                        }
                        CompositionLocalProvider(LocalOnCard provides true) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Field(stringResource(R.string.display_name), s.name, vm::setName, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                PrimaryButton(stringResource(R.string.save), vm::saveName, Modifier, enabled = !s.saving && s.me != null, loading = s.saving)
                            }
                        }
                    }
                    GrayCard { LinkRow(Icons.Rounded.Tune, Tile.Slate, stringResource(R.string.server_advanced)) { nav.serverSettings() } }
                }

                // About
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel(stringResource(R.string.section_about))
                    GrayCard {
                        LinkRow(Icons.Rounded.Shield, Tile.Slate, stringResource(R.string.privacy_policy)) { nav.legal("privacy") }
                        RowDivider()
                        LinkRow(Icons.Rounded.Gavel, Tile.Slate, stringResource(R.string.terms)) { nav.legal("terms") }
                        RowDivider()
                        LinkRow(Icons.Rounded.Info, Tile.Slate, stringResource(R.string.version, BuildConfig.VERSION_NAME), null, showArrow = false, onClick = null)
                    }
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
}

/** Settings row: 56dp, 36dp coloured icon tile (radius 10), 15sp SemiBold title, value + chevron. */
@Composable
fun LinkRow(icon: ImageVector, tile: Color, title: String, value: String? = null, showArrow: Boolean = true, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, tile, size = 36.dp, radius = 10.dp, iconSize = 20.dp)
        Text(title, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (value != null) Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDim, maxLines = 1)
        if (showArrow) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Off)
    }
}

/** "Enjoying the app?" sheet: five stars, Submit, Not now. */
@Composable
fun RateDialog(onDismiss: () -> Unit, onRated: (Int) -> Unit) {
    var stars by remember { mutableIntStateOf(0) }
    var thanks by remember { mutableStateOf(false) }
    W2ASheet(onDismiss) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(if (thanks) R.string.rate_thanks else R.string.rate_title), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
            Text(stringResource(R.string.rate_body), fontSize = 14.sp, lineHeight = 24.sp, color = TextDim, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            (1..5).forEach { i ->
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { stars = i }, Alignment.Center) {
                    Icon(if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline, "$i", tint = if (i <= stars) Star else Off, modifier = Modifier.size(40.dp))
                }
            }
        }
        PrimaryButton(stringResource(if (thanks) R.string.ok else R.string.submit), { if (stars >= 4 || thanks) onRated(stars) else thanks = true }, enabled = stars > 0)
        SecondaryButton(stringResource(R.string.not_now), onDismiss)
    }
}

private const val PRIVACY = """WebToApp Builder is a client for a build server that you run yourself.

• What is stored: the app settings you enter (name, website link, colours, options), the images and files you upload (icon, splash image, google-services.json), the generated APK/AAB files and the signing key for each app. All of this is stored only on your build server.
• This phone keeps the server address, an optional admin key and a random device ID/token used to sign in to your server.
• No analytics, advertising or tracking SDKs are included in this builder, and nothing is sent to us.
• Website check: when you tap "Check website", your server fetches the page you entered to read its title, colour and icon.
• Deleting a project removes its settings, files, builds and signing key from your server.

Apps you generate may include features you switch on (for example AdMob ads or Firebase push). Those use your own accounts; you are responsible for their privacy policies and for the Play Store data-safety form."""

private const val TERMS = """• Use WebToApp Builder only for websites you own or are allowed to package.
• You are responsible for the content of generated apps and for meeting Google Play policies, store-listing rules and local laws.
• Keep the signing key of every published app safe; without it you can't publish updates.
• The software is provided "as is", without warranty of any kind."""


@Composable
fun LegalScreen(kind: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader(stringResource(if (kind == "terms") R.string.terms else R.string.privacy_policy), onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Gray).padding(16.dp)) {
                Text(if (kind == "terms") TERMS else PRIVACY, fontSize = 15.sp, lineHeight = 24.sp, color = Ink)
            }
        }
    }
}
