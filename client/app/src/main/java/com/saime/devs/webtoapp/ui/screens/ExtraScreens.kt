package com.saime.devs.webtoapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.data.SettingsStore
import com.saime.devs.webtoapp.ui.BuildViewModel
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.Gold
import com.saime.devs.webtoapp.ui.theme.GoldDeep
import com.saime.devs.webtoapp.ui.theme.GoldLight
import com.saime.devs.webtoapp.ui.theme.GoldSoft
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.OnGold
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.Tile
import com.saime.devs.webtoapp.ui.theme.W2A

private fun open(ctx: android.content.Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
}

@Composable
private fun Page(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}, bottom: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader(title, onBack) { trailing() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        if (bottom != null) Box(Modifier.padding(16.dp)) { bottom() }
    }
}

@Composable
private fun EmptyHero(icon: ImageVector, title: String, body: String, action: String, actionIcon: ImageVector?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)).background(Soft), Alignment.Center) { Icon(icon, null, Modifier.size(36.dp), tint = Ink) }
        Spacer(Modifier.height(4.dp))
        Text(title, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
        Text(body, fontSize = 14.sp, lineHeight = 22.sp, color = TextDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        PrimaryButton(action, onAction, icon = actionIcon)
    }
}

// ---------------------------------------------------------------- Push notifications (visual only)

/** v4 "Push notifications": the server has no send endpoint, so this is the locked state only. */
@Composable
fun PushScreen(vm: BuildViewModel, onBack: () -> Unit, onPro: () -> Unit) {
    val s by vm.state.collectAsState()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("Push notifications", onBack)
        Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center) {
            EmptyHero(
                Icons.Outlined.Notifications, "Bring users back", "Send news, offers and updates straight to their phones.",
                "Unlock with Pro", CrownIcon, onPro,
            )
            Spacer(Modifier.height(12.dp))
            val push = s.app?.extras?.pushEnabled == true
            Text(
                if (push) "Push is switched on for this app. Until sending from here is available, send messages from Firebase console › Messaging."
                else "Tip: switch on Firebase push in the app's features, then send messages from Firebase console › Messaging.",
                fontSize = 12.sp, lineHeight = 18.sp, color = TextDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Open Firebase console", Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(8.dp))
                    .clickable { open(ctx, "https://console.firebase.google.com/") }.padding(8.dp),
                fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ---------------------------------------------------------------- App stats (no data source)

@Composable
fun StatsScreen(vm: BuildViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsState()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("App stats", onBack)
        Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center) {
            EmptyHero(
                Icons.Outlined.Tune, "No stats yet", "Numbers show up here once people install and open your app.",
                "Share your app", Icons.Outlined.Share,
                {
                    val a = s.app
                    val text = if (a != null) "${a.name} – ${a.websiteUrl}" else ""
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                },
            )
        }
    }
}

// ---------------------------------------------------------------- Publish (local checklist)

private val PLAY_STEPS = listOf(
    "Create a developer account" to "One-time sign-up in Play Console",
    "Download your AAB file" to "Google Play needs AAB for new apps",
    "Prepare your store listing" to "Icon, screenshots, description",
    "Upload the AAB" to "Create a release in Play Console",
    "Send for review" to "Google checks the app first",
)
private val IOS_STEPS = listOf(
    "Join the Apple Developer Program" to "Yearly membership",
    "Get an iOS build" to "This builder makes Android apps only",
    "Prepare your App Store listing" to "Icon, screenshots, description",
    "Upload with Xcode or Transporter" to "Then pick the build in App Store Connect",
    "Submit for review" to "Apple checks the app first",
)

@Composable
fun PublishScreen(vm: BuildViewModel, store: SettingsStore, onBack: () -> Unit, onPro: () -> Unit) {
    val s by vm.state.collectAsState()
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(0) }
    val appId = s.app?.id ?: "app"
    val key = "$appId:${if (tab == 0) "play" else "ios"}"
    var checks by remember(key) { mutableStateOf(store.publishChecks(key)) }
    val steps = if (tab == 0) PLAY_STEPS else IOS_STEPS
    Page("Publish", onBack, bottom = {
        PrimaryButton(
            if (tab == 0) "Open Play Console" else "Open App Store Connect",
            { open(ctx, if (tab == 0) "https://play.google.com/console" else "https://appstoreconnect.apple.com") },
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
        )
    }) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gray).padding(4.dp)) {
            listOf("Google Play" to Icons.Rounded.PlayArrow, "App Store" to Icons.Rounded.PhoneIphone).forEachIndexed { i, (l, ic) ->
                Row(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (tab == i) W2A.c.bg else Color.Transparent)
                        .clickable(role = Role.Tab) { tab = i },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(ic, null, Modifier.size(16.dp), tint = Ink); Spacer(Modifier.width(6.dp))
                    Text(l, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (tab == i) Ink else TextDim)
                }
            }
        }
        // "Publish for me" (PRO) – no publishing service exists, so this only opens Go Pro.
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GoldSoft).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(Icons.Rounded.Publish, GoldDeep, size = 40.dp, radius = 12.dp, iconSize = 22.dp)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Publish for me", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink); Spacer(Modifier.width(6.dp)); GoldTag("PRO")
                    }
                    Text(if (tab == 0) "Our team submits it to Google Play" else "Our team submits it to the App Store", fontSize = 12.sp, color = TextDim)
                }
            }
            Row(
                Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF3A2400)).clickable(onClick = onPro),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                Text("Request publishing", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Gold)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(16.dp), tint = Gold)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Or do it yourself", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text("${checks.size.coerceAtMost(steps.size)}/${steps.size}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = TextDim)
        }
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Soft)) {
            Box(Modifier.fillMaxWidth(checks.size.coerceAtMost(steps.size) / steps.size.toFloat()).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
        GrayCard {
            steps.forEachIndexed { i, (t, sub) ->
                val done = "$i" in checks
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Checkbox) {
                        checks = if (done) checks - "$i" else checks + "$i"; store.setPublishChecks(key, checks)
                    }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (done) Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = Color.White)
                    } else Box(Modifier.size(24.dp).clip(CircleShape).border(2.dp, Off, CircleShape))
                    Column(Modifier.weight(1f)) {
                        Text(t, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (done) TextDim else Ink, textDecoration = if (done) TextDecoration.LineThrough else null)
                        Text(sub, fontSize = 11.sp, lineHeight = 14.sp, color = TextDim)
                    }
                }
            }
        }
    }
}

@Composable
private fun GoldTag(t: String) {
    Box(Modifier.height(18.dp).clip(RoundedCornerShape(6.dp)).background(Gold).padding(horizontal = 6.dp), Alignment.Center) {
        Text(t, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = OnGold)
    }
}

// ---------------------------------------------------------------- Help & FAQ

private val FAQ = listOf(
    "Which websites work best?" to "Mobile-friendly (responsive) sites that use https. If your site looks good on a phone browser, it will look good in the app.",
    "What is the difference between APK and AAB?" to "An APK installs directly on Android phones – good for testing and sharing. An AAB is what Google Play needs when you publish.",
    "Will changes on my website show in the app?" to "Yes. The app loads your live website, so content updates appear right away. Rebuild only when you change the app's name, icon, colours or features.",
    "Can I update my app later?" to "Yes. Open the app in My Apps, tap Edit, change what you need and build again. Keep the same signing key so Google Play accepts the update.",
    "Do I need a Google Play developer account?" to "Only to publish on Google Play. You can install and share the APK without one.",
)

@Composable
fun HelpScreen(onBack: () -> Unit, onSupport: () -> Unit) {
    val ctx = LocalContext.current
    var open by rememberSaveable { mutableStateOf(0) }
    var contact by remember { mutableStateOf(false) }
    if (contact) ContactSheet(onDismiss = { contact = false }) { text ->
        contact = false
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "Website to App – support").putExtra(Intent.EXTRA_TEXT, text), null))
    }
    Page("Help & FAQ", onBack) {
        FAQ.forEachIndexed { i, (q, a) ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).clickable { open = if (open == i) -1 else i }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(q, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Icon(if (open == i) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = TextDim)
                }
                if (open == i) Text(a, fontSize = 13.sp, lineHeight = 20.sp, color = TextDim)
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AccentSoft).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Still need help?", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text("Send us a message and we'll get back to you.", fontSize = 13.sp, lineHeight = 20.sp, color = TextDim)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton("Contact support", { contact = true }, Modifier.weight(1f), height = 48.dp, container = W2A.c.bg, content = Ink)
                PrimaryButton("Chat", onSupport, Modifier.weight(0.6f), height = 48.dp, icon = Icons.Rounded.HeadsetMic)
            }
        }
    }
}

/** v4 "Contact support" sheet. Sends through the phone's share sheet (the user picks email/chat app). */
@Composable
private fun ContactSheet(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    W2ASheet(onDismiss) {
        Text("Contact support", fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        FieldLabel("How can we help?")
        OutlinedTextField(
            value = text, onValueChange = { text = it }, minLines = 4, placeholder = { Text("Describe the problem", color = TextDim) },
            shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(), modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton("Send message", { onSend(text) }, enabled = text.isNotBlank(), icon = Icons.Outlined.Share)
        SecondaryButton("Cancel", onDismiss)
    }
}

// ---------------------------------------------------------------- Expert support (chat UI, no backend)

private data class Msg(val mine: Boolean, val text: String)

@Composable
fun SupportScreen(onBack: () -> Unit, onHelp: () -> Unit) {
    val msgs = remember { mutableStateListOf(Msg(false, "Hi! I'm from the app team. How can I help you today?")) }
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { list.animateScrollToItem(msgs.size) }
    fun send(t: String) {
        if (t.isBlank()) return
        msgs += Msg(true, t.trim())
        msgs += Msg(false, "Live expert chat isn't connected to this build server yet, so nobody can answer here. Please check Help & FAQ or use Contact support there.")
        input = ""
    }
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        ScreenHeader("Expert support", onBack) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(TextDim)); Spacer(Modifier.width(6.dp))
                Text("Offline", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextDim)
            }
        }
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Text("Today", Modifier.clip(RoundedCornerShape(8.dp)).background(Gray).padding(horizontal = 10.dp, vertical = 3.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDim)
                }
            }
            items(msgs) { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                    if (!m.mine) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                            Icon(Icons.Rounded.HeadsetMic, null, Modifier.size(16.dp), tint = Color.White)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        m.text,
                        Modifier.widthIn(max = 260.dp).clip(RoundedCornerShape(16.dp)).background(if (m.mine) MaterialTheme.colorScheme.primary else Gray).padding(12.dp),
                        fontSize = 13.sp, lineHeight = 19.sp, color = if (m.mine) Color.White else Ink,
                    )
                }
            }
        }
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Publishing help", "Build failed", "Push alerts", "Help & FAQ")) { c ->
                Text(c, Modifier.clip(RoundedCornerShape(16.dp)).background(AccentSoft).clickable { if (c == "Help & FAQ") onHelp() else send(c) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input, onValueChange = { input = it }, singleLine = true, placeholder = { Text("Type a message", color = TextDim) },
                shape = RoundedCornerShape(24.dp), colors = w2aFieldColors(), modifier = Modifier.weight(1f),
            )
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).clickable { send(input) }, Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.Send, "Send", Modifier.size(20.dp), tint = Color.White)
            }
        }
    }
}

// ---------------------------------------------------------------- Go Pro (UI only – no billing in this app)

@Composable
fun ProScreen(onClose: () -> Unit) {
    var info by remember { mutableStateOf(false) }
    if (info) InfoSheet(
        "Purchases aren't available yet",
        "This version of the builder has no in-app purchases. Nothing was charged. Every feature your build server supports is already available to you.",
        CrownIcon, onDismiss = { info = false },
    )
    Column(Modifier.fillMaxSize().background(W2A.c.bg).navigationBarsPadding()) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(Gold, GoldLight))).statusBarsPadding().padding(bottom = 24.dp),
        ) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = 20.dp).size(160.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
            Box(Modifier.padding(16.dp)) { CircleIconButton(Icons.Rounded.Close, "Close", onClose) }
            Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(Color(0xFF3A2400)), Alignment.Center) {
                    Icon(CrownIcon, null, Modifier.size(44.dp), tint = Gold)
                }
                Spacer(Modifier.height(12.dp))
                Text("Go Pro", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = OnGold)
                Text("Build without limits", fontSize = 14.sp, color = OnGold.copy(alpha = 0.8f))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Features", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDim)
                    Text("Free", Modifier.width(48.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDim, textAlign = TextAlign.Center)
                    Box(Modifier.width(48.dp), Alignment.Center) { GoldTag("PRO") }
                }
                listOf("Push from the app", "Publish for me", "Expert chat", "HTML file apps").forEach { f ->
                    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Box(Modifier.width(48.dp), Alignment.Center) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Soft), Alignment.Center) { Icon(Icons.Rounded.Close, null, Modifier.size(12.dp), tint = TextDim) }
                        }
                        Box(Modifier.width(48.dp), Alignment.Center) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(GoldDeep), Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = Color.White) }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GoldSoft).border(1.5.dp, Gold, RoundedCornerShape(20.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconTile(Icons.Rounded.CardGiftcard, GoldDeep, size = 40.dp, radius = 12.dp, iconSize = 22.dp)
                Column(Modifier.weight(1f)) {
                    Text("Weekly", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("Free trial, then a weekly price (not set up yet)", fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
                }
                GoldTag("FREE TRIAL")
            }
        }
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Start free trial", { info = true }, container = Gold, content = OnGold)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf("Cancel anytime", "Restore", "Terms").forEach { t ->
                    Text(t, Modifier.clickable { if (t == "Restore") info = true }, fontSize = 12.sp, color = TextDim)
                }
            }
        }
    }
}
