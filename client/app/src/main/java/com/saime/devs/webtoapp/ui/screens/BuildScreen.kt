package com.saime.devs.webtoapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.saime.devs.webtoapp.ui.theme.DangerSoft
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Line
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.SuccessSoft
import com.saime.devs.webtoapp.ui.theme.W2A
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.data.AppForm
import com.saime.devs.webtoapp.data.AppDto
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.data.BuildDto
import com.saime.devs.webtoapp.data.Extras
import com.saime.devs.webtoapp.ui.BuildViewModel
import com.saime.devs.webtoapp.ui.DownloadState
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.Outline
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.Surface1
import com.saime.devs.webtoapp.ui.theme.Surface2
import com.saime.devs.webtoapp.ui.theme.TextDim
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.saime.devs.webtoapp.ui.theme.Tile
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.util.formatBytes
import com.saime.devs.webtoapp.util.hexToColor

/** 5 visible v4 build steps, mapped from the server's stage names. */
private fun segmentOf(b: BuildDto?): Int = when (b?.stage) {
    null, "queued" -> -1
    "preparing" -> 0
    "icons" -> 1
    "signing", "compiling" -> 2
    "packaging" -> if ((b.progress ?: 0) >= 92) 4 else 3
    "done" -> 5
    else -> 2
}

private enum class Mode { Building, Failed, Ready, Details }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildScreen(
    vm: BuildViewModel, onBack: () -> Unit, onEdit: (String) -> Unit, onOpenApp: (String) -> Unit, onPreview: (String) -> Unit,
    nav: Nav? = null, onMyApps: () -> Unit = onBack,
) {
    val s by vm.state.collectAsState()
    val app = s.app
    val b = s.build
    var showLog by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var publishSheet by remember { mutableStateOf(false) }
    // v4 "Building" / "App ready" / "Build failed" are full screens shown for a build watched in this session.
    var watched by rememberSaveable { mutableStateOf(false) }
    var background by rememberSaveable { mutableStateOf(false) }
    var resultSeen by rememberSaveable { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { toast?.let { snack.showSnackbar(it); toast = null } }

    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }
    LaunchedEffect(s.duplicatedId) { s.duplicatedId?.let { vm.consumeDuplicate(); onOpenApp(it) } }
    LaunchedEffect(b?.id, b?.isActive) { if (b?.isActive == true) { watched = true; resultSeen = false } }

    val mode = when {
        app == null -> Mode.Details
        b?.isActive == true && !background -> Mode.Building
        b?.status == "FAILED" && watched && !resultSeen -> Mode.Failed
        b?.status == "SUCCESS" && watched && !resultSeen && !background -> Mode.Ready
        else -> Mode.Details
    }
    val goDetails = { resultSeen = true; background = false }
    if (mode != Mode.Details) androidx.activity.compose.BackHandler { if (mode == Mode.Building) background = true else goDetails() }

    if (confirmDelete && app != null) {
        ConfirmSheet(
            title = stringResource(R.string.delete_title, app.name), body = stringResource(R.string.delete_body), confirm = stringResource(R.string.menu_delete),
            onConfirm = { confirmDelete = false; vm.delete() }, onDismiss = { confirmDelete = false }, icon = Icons.Outlined.Delete,
        )
    }
    if (publishSheet && app != null) PublishSheet(
        onDismiss = { publishSheet = false },
        onPlay = { publishSheet = false; nav?.publish?.invoke(app.id) },
        onAppStore = { publishSheet = false; nav?.pro?.invoke() },
    )

    Box(Modifier.fillMaxSize().background(W2A.c.bg)) {
        when (mode) {
            Mode.Building -> BuildingView(b!!, app!!.name, onBackground = { background = true })
            Mode.Failed -> FailedView(app!!, b!!, s.starting, onRetry = vm::rebuild, onEdit = { onEdit(app.id) }, onClose = goDetails)
            Mode.Ready -> ReadyView(
                app!!, b!!, s.downloads["apk"], onClose = goDetails, onDownload = { vm.download("apk") }, onInstall = vm::install,
                onPublish = { publishSheet = true },
                onShare = { if (s.downloads["apk"]?.uri != null) vm.share("apk") else { vm.download("apk"); toast = "Downloading the APK first…" } },
                onMyApps = onMyApps,
            )
            Mode.Details -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BackCircle(onBack)
                    Spacer(Modifier.weight(1f))
                    if (app != null) {
                        CircleIconButton(Icons.Outlined.Delete, stringResource(R.string.menu_delete), { confirmDelete = true }, enabled = b?.isActive != true)
                        Box {
                            CircleIconButton(Icons.Outlined.MoreVert, null, { menu = true })
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = W2A.c.bg, shape = RoundedCornerShape(16.dp)) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.menu_duplicate)) }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                    onClick = { menu = false; vm.duplicate() })
                                DropdownMenuItem(text = { Text("Open Downloads") }, leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                    onClick = { menu = false; vm.openDownloads() })
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (app == null) {
                        if (s.error != null) Text(s.error!!, color = Danger, fontWeight = FontWeight.Bold)
                        else LinearProgressIndicator(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), trackColor = Soft)
                        return@Column
                    }
                    // Preview card
                    Box(Modifier.fillMaxWidth().height(184.dp).clip(RoundedCornerShape(24.dp)).background(AccentSoft).clickable { onPreview(app.websiteUrl) }, Alignment.BottomCenter) {
                        PhoneMock(app.name, app.themeColor, Modifier.padding(top = 16.dp).width(132.dp).height(168.dp).offset(y = 24.dp))
                    }
                    // Header
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.name, app.themeColor, app.iconUrl, size = 56.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.name, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.websiteUrl.removePrefix("https://").removePrefix("http://").trimEnd('/'), fontSize = 13.sp, lineHeight = 18.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusChip(b?.status)
                                Box(Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(Soft).padding(horizontal = 8.dp), Alignment.Center) {
                                    Text("v${app.versionName}" + if (b?.status == "SUCCESS") " · APK" else "", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                }
                            }
                        }
                    }
                    // In-progress build (running in background)
                    if (b?.isActive == true) {
                        val pct = (b.progress ?: 0).coerceIn(0, 100)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AccentSoft).clickable { background = false }.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (b.status == "QUEUED") stringResource(R.string.status_queued) else stringResource(R.string.status_building), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Text("$pct%", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), trackColor = Soft, drawStopIndicator = {})
                        }
                    }
                    // 3×2 action grid
                    val dl = s.downloads["apk"]
                    val ready = b?.status == "SUCCESS"
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionTile(Icons.Rounded.Bolt, stringResource(R.string.build_short), primary = true, enabled = b?.isActive != true && !s.starting, modifier = Modifier.weight(1f), onClick = vm::rebuild)
                        ActionTile(
                            if (dl?.uri != null) Icons.Rounded.Check else Icons.Outlined.Download,
                            when { dl?.uri != null -> "Saved"; dl?.progress != null && !dl.failed -> "${(dl.progress * 100).toInt()}%"; else -> stringResource(R.string.download) },
                            modifier = Modifier.weight(1f),
                        ) { if (ready) vm.download("apk") else { toast = "Build the app first" } }
                        ActionTile(Icons.Outlined.Publish, stringResource(R.string.publish), modifier = Modifier.weight(1f)) { publishSheet = true }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionTile(Icons.Outlined.Visibility, stringResource(R.string.preview), small = true, modifier = Modifier.weight(1f)) { onPreview(app.websiteUrl) }
                        ActionTile(Icons.Outlined.Edit, stringResource(R.string.menu_edit), small = true, enabled = b?.isActive != true, modifier = Modifier.weight(1f)) { onEdit(app.id) }
                        ActionTile(Icons.Outlined.Share, stringResource(R.string.share_file), small = true, modifier = Modifier.weight(1f)) {
                            if (dl?.uri != null) vm.share("apk") else { clipboard.setText(AnnotatedString(app.websiteUrl)); toast = "Link copied" }
                        }
                    }
                    // Push / stats / publish rows
                    GrayCard {
                        DetailRow(Icons.Outlined.Notifications, stringResource(R.string.push_title), "Send a message to your users", pro = true) { nav?.push?.invoke(app.id) }
                        RowDivider()
                        DetailRow(Icons.Outlined.BarChart, stringResource(R.string.stats_title), "Installs and daily use") { nav?.stats?.invoke(app.id) }
                        RowDivider()
                        DetailRow(Icons.Outlined.Publish, stringResource(R.string.publish), "Google Play & App Store") { nav?.publish?.invoke(app.id) }
                    }

                    // Files (kept from v3): APK / AAB / signing key
                    if (b == null) Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Gray).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Not built yet", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text("Tap Build to create the APK and AAB.", fontSize = 14.sp, lineHeight = 20.sp, color = TextDim)
                    }
                    if (b?.status == "FAILED") Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DangerSoft).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Build didn't finish", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Danger)
                        Text(b.errorMessage ?: "Unknown error", fontSize = 13.sp, lineHeight = 18.sp, color = Danger)
                    }
                    if (ready) {
                        GroupLabel("Files")
                        FileRow("APK", formatBytes(b!!.apkSize), "Install on phones", s.downloads["apk"], Icons.Outlined.InstallMobile, { vm.download("apk") }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton(stringResource(R.string.install), vm::install, Modifier.weight(1f), height = 48.dp, icon = Icons.Outlined.InstallMobile)
                                SecondaryButton(stringResource(R.string.share_file), { vm.share("apk") }, Modifier.weight(1f), height = 48.dp, icon = Icons.Outlined.Share)
                            }
                        }
                        FileRow("AAB", formatBytes(b.aabSize), "Upload to Google Play", s.downloads["aab"], Icons.Outlined.Download, { vm.download("aab") }) {
                            SecondaryButton(stringResource(R.string.share_file), { vm.share("aab") }, height = 48.dp, icon = Icons.Outlined.Share)
                        }
                        if (app.hasKeystore) FileRow("Signing key", "zip", "Back it up – needed for every update", s.downloads["keystore"], Icons.Outlined.Key, { vm.download("keystore") }) {
                            SecondaryButton("Open Downloads", vm::openDownloads, height = 48.dp)
                        }
                    }
                    if (b != null) {
                        Text(
                            if (showLog) "Hide build log" else "Show build log",
                            Modifier.clip(RoundedCornerShape(8.dp)).clickable { showLog = !showLog }.padding(vertical = 6.dp, horizontal = 4.dp),
                            fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary,
                        )
                        if (showLog) LogView(b.logTail.orEmpty())
                    }

                    val form = AppForm.from(app)
                    Section("Details", initiallyOpen = false) {
                        Info("Package", app.packageName)
                        Info("Version", "${app.versionName} (${app.versionCode})")
                        Info("Created", app.createdAt.take(16).replace('T', ' ') + " UTC")
                        Info("Updated", app.updatedAt.take(16).replace('T', ' ') + " UTC")
                        Info("Orientation", app.orientation)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Colours", Modifier.weight(0.4f), fontSize = 14.sp, color = TextDim)
                            Row(Modifier.weight(0.6f), horizontalArrangement = Arrangement.End) {
                                listOf(app.themeColor, form.extras.secondaryColor.ifBlank { app.themeColor }, app.splashColor).forEach {
                                    Box(Modifier.padding(start = 6.dp).size(22.dp).clip(CircleShape).background(hexToColor(it)).border(1.dp, Outline, CircleShape))
                                }
                            }
                        }
                    }
                    Section(stringResource(R.string.step_features), initiallyOpen = false) { FeatureChips((app.extras ?: Extras()).sane().featureLabels(form)) }

                    if (s.history.size > 1) Section("Build history", initiallyOpen = false) {
                        s.history.take(10).forEach { h ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("v${h.versionName} (${h.versionCode})", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Text(h.createdAt.take(16).replace('T', ' '), color = TextDim, fontSize = 12.sp)
                                Spacer(Modifier.width(8.dp))
                                StatusChip(h.status)
                            }
                        }
                    }
                    if (s.error != null) Text(s.error!!, color = Danger, fontWeight = FontWeight.Bold)
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Phone outline with the mini site preview inside (v4 details / app ready hero). */
@Composable
fun PhoneMock(name: String, themeHex: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFF1E1240)).padding(5.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color.White)) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF1E1240)).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color.White), Alignment.Center) {
                    Text(name.take(1).uppercase(), fontSize = 7.sp, lineHeight = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1240))
                }
                Spacer(Modifier.width(5.dp))
                Text(name, fontSize = 8.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MiniSitePreview(name, hexColor(themeHex), Modifier.fillMaxWidth().weight(1f), radius = 0.dp)
        }
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, primary: Boolean = false, small: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        modifier.height(if (small) 64.dp else 76.dp).clip(RoundedCornerShape(16.dp))
            .background(if (primary) MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.5f) else Gray)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        if (small) Icon(icon, null, Modifier.size(20.dp), tint = Ink)
        else Box(Modifier.size(32.dp).clip(CircleShape).background(if (primary) Color.White.copy(alpha = 0.2f) else W2A.c.bg), Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = if (primary) Color.White else MaterialTheme.colorScheme.primary)
        }
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (primary) Color.White else Ink, maxLines = 1)
    }
}

@Composable
private fun DetailRow(icon: ImageVector, title: String, sub: String, pro: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(W2A.c.bg), Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = Ink) }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                if (pro) { Spacer(Modifier.width(6.dp)); ProPill(small = true) }
            }
            Text(sub, fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = TextDim)
    }
}

/** v4 "Publish your app" sheet. */
@Composable
fun PublishSheet(onDismiss: () -> Unit, onPlay: () -> Unit, onAppStore: () -> Unit) {
    W2ASheet(onDismiss) {
        Text("Publish your app", fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetOption(Icons.Rounded.Shop, Tile.Green, "Google Play", "Step-by-step guide", false, onPlay)
            SheetOption(Icons.Rounded.PhoneIphone, Tile.Blue, "App Store", "Publish to iPhone users", true, onAppStore)
        }
        SecondaryButton(stringResource(R.string.not_now), onDismiss)
    }
}

@Composable
private fun SheetOption(icon: ImageVector, tile: Color, title: String, sub: String, pro: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gray).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, tile, size = 36.dp, radius = 10.dp, iconSize = 20.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                if (pro) { Spacer(Modifier.width(6.dp)); ProPill(small = true) }
            }
            Text(sub, fontSize = 12.sp, color = TextDim)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Off)
    }
}

/** v4 "Building" screen: ring %, "Step x of 5", 5-step checklist, background button. */
@Composable
private fun BuildingView(b: BuildDto, name: String, onBackground: () -> Unit) {
    val seg = segmentOf(b)
    val labels = listOf("Reading your website", "Creating app icons", "Applying your settings", "Packaging the app", "Signing the file")
    val pct = (b.progress ?: 0).coerceIn(0, 100)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Box(Modifier.fillMaxWidth().height(56.dp), Alignment.Center) {
            Text(stringResource(R.string.status_building), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.size(150.dp), Alignment.Center) {
                if (b.status == "QUEUED" || pct == 0) CircularProgressIndicator(Modifier.fillMaxSize(), strokeWidth = 12.dp, color = MaterialTheme.colorScheme.primary, trackColor = Soft, strokeCap = StrokeCap.Round)
                else CircularProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxSize(), strokeWidth = 12.dp, color = MaterialTheme.colorScheme.primary, trackColor = Soft, strokeCap = StrokeCap.Round, gapSize = 0.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$pct%", fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text(
                        if (b.status == "QUEUED") stringResource(R.string.status_queued) else stringResource(R.string.step_of, (seg + 1).coerceIn(1, 5), 5),
                        fontSize = 11.sp, lineHeight = 14.sp, color = TextDim,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.building_name, name), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
                Text(
                    if (b.status == "QUEUED") "Position in queue: ${b.queuePosition}" else "This can take a minute. Keep the app open.",
                    fontSize = 13.sp, lineHeight = 20.sp, color = TextDim, textAlign = TextAlign.Center,
                )
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(horizontal = 12.dp, vertical = 6.dp)) {
                labels.forEachIndexed { i, l ->
                    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        when {
                            i < seg -> Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                                Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Color.White)
                            }
                            i == seg -> CircularProgressIndicator(Modifier.size(28.dp).padding(2.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary, trackColor = Line)
                            else -> Box(Modifier.size(28.dp).clip(CircleShape).border(2.dp, Line, CircleShape))
                        }
                        Text(l, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (i <= seg) Ink else TextDim)
                    }
                }
            }
        }
        // The server has no cancel endpoint, so this only leaves the screen; the build keeps running.
        SecondaryButton(stringResource(R.string.build_background), onBackground, Modifier.fillMaxWidth().padding(vertical = 12.dp))
    }
}

@Composable
private fun FailedView(app: AppDto, b: BuildDto, starting: Boolean, onRetry: () -> Unit, onEdit: () -> Unit, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f)); CircleIconButton(Icons.Rounded.Close, stringResource(R.string.close), onClose)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            IconTile(Icons.Rounded.Close, DangerSoft, size = 80.dp, radius = 24.dp, tint = Danger, iconSize = 36.dp)
            Text("Build didn't finish", fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
            Text(
                b.errorMessage ?: "We couldn't build ${app.websiteUrl.removePrefix("https://").removePrefix("http://")}. Check the link, then try again.",
                fontSize = 14.sp, lineHeight = 22.sp, color = TextDim, textAlign = TextAlign.Center, maxLines = 6, overflow = TextOverflow.Ellipsis,
            )
            PrimaryButton(stringResource(R.string.try_again), onRetry, enabled = !starting, loading = starting, icon = Icons.Outlined.Refresh)
            SecondaryButton(stringResource(R.string.edit_website), onEdit)
        }
    }
}

@Composable
private fun ReadyView(
    app: AppDto, b: BuildDto, dl: DownloadState?, onClose: () -> Unit, onDownload: () -> Unit, onInstall: () -> Unit,
    onPublish: () -> Unit, onShare: () -> Unit, onMyApps: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f)); CircleIconButton(Icons.Rounded.Close, stringResource(R.string.close), onClose)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(150.dp, 196.dp)) {
                PhoneMock(app.name, app.themeColor, Modifier.align(Alignment.BottomStart).size(136.dp, 184.dp))
                Box(Modifier.align(Alignment.TopEnd).size(36.dp).clip(CircleShape).background(W2A.c.bg).padding(3.dp).clip(CircleShape).background(Success), Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Color.White)
                }
            }
            Text(stringResource(R.string.app_is_ready, app.name), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon(app.name, "#1E1240", app.iconUrl, size = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(app.name, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') + "-${b.versionName}.apk" + (b.apkSize?.let { " · " + formatBytes(it) } ?: ""),
                        fontSize = 12.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(Ink).padding(horizontal = 8.dp), Alignment.Center) {
                    Text("APK", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = W2A.c.bg)
                }
            }
            when {
                dl?.uri != null -> {
                    PrimaryButton(stringResource(R.string.install), onInstall, icon = Icons.Outlined.InstallMobile)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Success); Spacer(Modifier.width(6.dp))
                        Text("Saved to Downloads", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Success)
                    }
                }
                dl?.progress != null && !dl.failed -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("Downloading… ${(dl.progress * 100).toInt()}%", {}, enabled = false)
                    LinearProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), trackColor = Soft, drawStopIndicator = {})
                }
                else -> {
                    PrimaryButton(stringResource(R.string.download_apk), onDownload, icon = Icons.Outlined.Download)
                    if (dl?.failed == true) Text("Download failed. Try again.", color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.publish), onPublish, Modifier.weight(1f), height = 48.dp, icon = Icons.Outlined.Publish)
                SecondaryButton(stringResource(R.string.share_file), onShare, Modifier.weight(1f), height = 48.dp, icon = Icons.Outlined.Share)
            }
        }
        SecondaryButton(stringResource(R.string.go_to_my_apps), onMyApps, Modifier.fillMaxWidth().padding(vertical = 12.dp))
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row {
        Text(label, Modifier.weight(0.4f), fontSize = 14.sp, lineHeight = 20.sp, color = TextDim)
        Text(value, Modifier.weight(0.6f), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.End)
    }
}

@Composable
private fun FileRow(
    title: String, size: String, subtitle: String, dl: DownloadState?, icon: ImageVector, onDownload: () -> Unit, extra: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Surface1).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            IconTile(icon, Ink, size = 48.dp, radius = 16.dp, iconSize = 24.dp, tint = W2A.c.bg)
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("$subtitle · $size", fontSize = 13.sp, lineHeight = 20.sp, color = TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            when {
                dl?.uri != null -> Box(Modifier.size(32.dp).clip(CircleShape).background(SuccessSoft), Alignment.Center) {
                    Icon(Icons.Rounded.Check, "Downloaded", Modifier.size(18.dp), tint = Success)
                }
                dl?.progress != null && !dl.failed -> Text("${(dl.progress * 100).toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                else -> Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary).clickable(onClick = onDownload),
                    Alignment.Center,
                ) { Icon(Icons.Outlined.Download, "Download $title", Modifier.size(20.dp), tint = Color.White) }
            }
        }
        if (dl?.progress != null && dl.uri == null && !dl.failed) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), trackColor = Soft, drawStopIndicator = {})
        }
        if (dl?.failed == true) Text("Download failed. Tap download to try again.", Modifier.padding(top = 8.dp), color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (dl?.uri != null) { Spacer(Modifier.height(12.dp)); extra() }
    }
}

@Composable
private fun LogView(lines: List<String>) {
    val scroll = rememberScrollState()
    LaunchedEffect(lines.lastOrNull(), scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Box(
        Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0F0826))
            .padding(12.dp).verticalScroll(scroll),
    ) {
        Text(
            lines.joinToString("\n"),
            fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = Color(0xFFD9CCFF),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        )
    }
}
