package com.saime.devs.webtoapp.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Line
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.W2A
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Rocket
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.data.Options
import com.saime.devs.webtoapp.ui.WIZARD_STEPS
import com.saime.devs.webtoapp.ui.WizardState
import com.saime.devs.webtoapp.ui.WizardViewModel
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.Outline
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.Surface2
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.Warn
import com.saime.devs.webtoapp.util.hexToColor
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.OutlinedTextField
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.AccentSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WizardScreen(vm: WizardViewModel, onBack: () -> Unit, onDone: (appId: String) -> Unit, onPreview: (String) -> Unit, onPro: () -> Unit = {}) {
    val s by vm.state.collectAsState()
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(s.done) { s.done?.let(onDone) }
    LaunchedEffect(s.message) { s.message?.let { snack.showSnackbar(it); vm.clearMessage() } }
    BackHandler { if (!vm.back()) onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Prototype header: 64dp, round back button + segmented progress (6dp bars, gap 6).
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding().height(64.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BackCircle({ if (!vm.back()) onBack() })
                StepBar(s.step, WIZARD_STEPS, Modifier.weight(1f)) { vm.goTo(it) }
            }
        },
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding()) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(W2A.c.navLine))
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (s.step == WIZARD_STEPS - 1) {
                        SecondaryButton(stringResource(R.string.save_only), { vm.save(build = false) }, Modifier.widthIn(min = 88.dp), enabled = !s.saving)
                        PrimaryButton(stringResource(R.string.build_app), { vm.save(build = true) }, Modifier.weight(1f), enabled = !s.loading, loading = s.saving, icon = Icons.Rounded.Bolt)
                    } else {
                        val urlOk = s.step != 0 || com.saime.devs.webtoapp.util.Validation.isValidUrl(s.form.websiteUrl.trim().let { if (it.isNotEmpty() && !it.startsWith("http")) "https://$it" else it })
                        PrimaryButton(stringResource(R.string.continue_), vm::next, Modifier.weight(1f), enabled = !s.loading && urlOk, trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight)
                    }
                }
            }
        },
    ) { pad ->
        if (s.loading) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, trackColor = Soft) }
            return@Scaffold
        }
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(if (vm.isEdit) R.string.wizard_edit else R.string.wizard_create) + " · " + stringResource(R.string.step_of, s.step + 1, WIZARD_STEPS),
                            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = TextDim,
                        )
                        Text(stringResource(stepHeadings[s.step]), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    }
                    if (s.step == 3) {
                        val n = (s.form.extras.sane()).featureLabels(s.form).size
                        Box(Modifier.padding(bottom = 6.dp).height(26.dp).clip(RoundedCornerShape(13.dp)).background(AccentSoft).padding(horizontal = 10.dp), Alignment.Center) {
                            Text(stringResource(R.string.n_on, n), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                when (s.step) {
                    0 -> StepWebsite(s, vm, onPreview, onPro)
                    1 -> StepBasic(s, vm)
                    2 -> StepBranding(s, vm)
                    3 -> StepFeatures(s, vm)
                    else -> StepReview(s, vm)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private val stepHeadings = listOf(R.string.step_h_website, R.string.step_h_basic, R.string.step_h_branding, R.string.step_h_features, R.string.step_h_review)

@Composable
private fun StepBar(step: Int, total: Int, modifier: Modifier = Modifier, onTap: (Int) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (i <= step) MaterialTheme.colorScheme.primary else Line)
                    .clickable(enabled = i < step) { onTap(i) },
            )
        }
    }
}

// ------------------------------------------------------------------ step 1: website

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepWebsite(s: WizardState, vm: WizardViewModel, onPreview: (String) -> Unit, onPro: () -> Unit) {
    var source by rememberSaveable { mutableStateOf(0) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    // v4 source tabs: Website URL | HTML file (PRO). The build server has no HTML-file builds, so that tab is informational.
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gray).padding(4.dp)) {
        listOf(stringResource(R.string.website_url) to Icons.Outlined.Public, stringResource(R.string.html_file) to Icons.Outlined.Description).forEachIndexed { i, (l, ic) ->
            Row(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (source == i) MaterialTheme.colorScheme.background else Color.Transparent)
                    .clickable { source = i },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                Icon(ic, null, Modifier.size(16.dp), tint = Ink); Spacer(Modifier.width(6.dp))
                Text(l, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (source == i) Ink else TextDim)
                if (i == 1) { Spacer(Modifier.width(6.dp)); Box(Modifier.height(18.dp).clip(RoundedCornerShape(6.dp)).background(com.saime.devs.webtoapp.ui.theme.Gold).padding(horizontal = 5.dp), Alignment.Center) {
                    Text("PRO", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = com.saime.devs.webtoapp.ui.theme.OnGold) } }
            }
        }
    }
    if (source == 1) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(com.saime.devs.webtoapp.ui.theme.GoldSoft).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.html_file_title), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text(stringResource(R.string.html_file_body), fontSize = 13.sp, lineHeight = 20.sp, color = TextDim)
            PrimaryButton(stringResource(R.string.see_pro), onPro, height = 48.dp, container = com.saime.devs.webtoapp.ui.theme.Gold, content = com.saime.devs.webtoapp.ui.theme.OnGold)
        }
        return
    }
    val ok = s.site?.reachable == true
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.website_url))
        OutlinedTextField(
            value = s.form.websiteUrl, onValueChange = { vm.setUrl(it.trim()) },
            placeholder = { Text("https://yourwebsite.com", color = TextDim.copy(alpha = 0.8f)) },
            leadingIcon = { Icon(Icons.Outlined.Public, null, Modifier.size(20.dp)) },
            trailingIcon = {
                if (ok) Box(Modifier.padding(end = 8.dp).size(36.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Color.White)
                } else Box(
                    Modifier.padding(end = 8.dp).size(36.dp).clip(RoundedCornerShape(12.dp)).background(AccentSoft)
                        .clickable { clipboard.getText()?.text?.trim()?.let { vm.setUrl(it) } },
                    Alignment.Center,
                ) { Icon(Icons.Outlined.ContentPaste, stringResource(R.string.paste), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) }
            },
            isError = s.errors["websiteUrl"] != null,
            supportingText = s.errors["websiteUrl"]?.let { { Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold) } },
            singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = Ink),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(), modifier = Modifier.fillMaxWidth(),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton(
            if (s.checking) stringResource(R.string.checking) else if (ok) stringResource(R.string.website_ok) else stringResource(R.string.check_website),
            { vm.checkSite() }, Modifier.weight(1f), loading = s.checking, icon = if (ok) Icons.Rounded.Check else Icons.Rounded.Search,
        )
        SecondaryButton(stringResource(R.string.preview), { onPreview(s.form.websiteUrl.trim()) }, Modifier, icon = Icons.Outlined.Visibility)
    }
    s.site?.let { info ->
        // "Site found" card: white, 2dp accent ring, radius 24.
        val ok = info.reachable
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.background)
                .border(2.dp, if (ok) MaterialTheme.colorScheme.primary else Danger, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val name = info.siteName ?: info.title ?: s.form.name.ifBlank { "W" }
                AppIcon(name, info.themeColor ?: "#1E1240", null, size = 56.dp, model = s.iconUri ?: s.existingIconUrl)
                Column(Modifier.weight(1f)) {
                    Text(info.siteName ?: info.title ?: info.finalUrl ?: "", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text((info.finalUrl ?: s.form.websiteUrl).removePrefix("https://").removePrefix("http://"), fontSize = 14.sp, lineHeight = 24.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(32.dp).clip(CircleShape).background(if (ok) MaterialTheme.colorScheme.primary else Danger), Alignment.Center) {
                    Icon(if (ok) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(18.dp), tint = Color.White)
                }
            }
            Text(
                if (ok) "Reachable · HTTP ${info.status} · ${info.loadMs} ms" else "Not reachable: ${info.error ?: "HTTP ${info.status}"}",
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = if (ok) Success else Danger,
            )
            if (ok) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (info.https != false) SoftTag("Secure (https)", Icons.Outlined.Lock)
                if (!info.themeColor.isNullOrBlank()) SoftTag("Colour ${info.themeColor}", Icons.Outlined.Palette)
            }
            if (ok && info.https == false) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, null, Modifier.size(18.dp), tint = Warn); Spacer(Modifier.width(8.dp))
                Text("This site isn't HTTPS. Play Store apps should use https://", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Warn)
            }
            if (!info.description.isNullOrBlank()) Text(info.description, fontSize = 14.sp, lineHeight = 20.sp, color = TextDim, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (ok) PrimaryButton(stringResource(R.string.use_site_details), { vm.applySite(fetchIcon = true) }, height = 48.dp, icon = Icons.Outlined.CloudDownload)
        }
    }
    if (s.templates.isNotEmpty() && !vm.isEdit) {
        Text(stringResource(R.string.home_templates), fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(s.templates, key = { it.id }) { t -> PillChip(t.title, false, { vm.applyTemplate(t) }) }
        }
    }
}

// ------------------------------------------------------------------ step 2: basic info

@Composable
private fun StepBasic(s: WizardState, vm: WizardViewModel) {
    val f = s.form
    Field(stringResource(R.string.app_name_label), f.name, vm::setName, s.errors["name"], supporting = "${f.name.length}/50")
    Field(
        stringResource(R.string.package_label), f.packageName, vm::setPackage, s.errors["packageName"], enabled = !vm.isEdit,
        supporting = if (vm.isEdit) "Can't change after the first build" else "Permanent ID on Google Play, e.g. com.mysite.app",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Field("Version name", f.versionName, { v -> vm.update { it.copy(versionName = v) } }, s.errors["versionName"], modifier = Modifier.weight(1f))
        Field("Version code", f.versionCode, { v -> vm.update { it.copy(versionCode = v.filter(Char::isDigit)) } }, s.errors["versionCode"],
            keyboard = KeyboardType.Number, modifier = Modifier.weight(1f))
    }
    Choice("Category", Options.CATEGORIES.map { it to (if (it == "saas") "SaaS" else it.replaceFirstChar(Char::uppercase)) }, f.extras.category) { v -> vm.extras { it.copy(category = v) } }
    Field("Description", f.extras.description, { v -> vm.extras { it.copy(description = v.take(500)) } }, s.errors["extras.description"], minLines = 3)
    Choice("Orientation", listOf("auto" to "Auto", "portrait" to "Portrait", "landscape" to "Landscape"), f.orientation) { v -> vm.update { it.copy(orientation = v) } }
}

// ------------------------------------------------------------------ step 3: branding

@Composable
private fun StepBranding(s: WizardState, vm: WizardViewModel) {
    val f = s.form
    val e = f.extras
    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.setIcon(uri) }
    val pickSplash = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.setSplash(uri) }
    val images = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    // v4 live preview: phone with the app + icon tile, name and colour dots.
    Row(
        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)).background(AccentSoft),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
    ) {
        PhoneMock(f.name.ifBlank { "App" }, f.themeColor, Modifier.size(112.dp, 184.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(f.name, f.themeColor, null, size = 64.dp, model = s.iconUri ?: s.existingIconUrl)
            Text(f.name.ifBlank { "App" }, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(f.themeColor, e.secondaryColor.ifBlank { f.themeColor }).forEach { Box(Modifier.size(12.dp).clip(CircleShape).background(hexToColor(it))) }
            }
        }
    }

    Section(stringResource(R.string.icon), Icons.Outlined.Image) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction(stringResource(R.string.pick_image), { pickIcon.launch(images) }, icon = Icons.Outlined.Image)
            SmallAction(stringResource(R.string.fetch_icon), vm::fetchIcon, enabled = !s.fetchingIcon, loading = s.fetchingIcon, icon = Icons.Outlined.Public)
        }
        Text("PNG / JPG / WebP up to 2 MB, square works best. Without an icon a letter icon in your theme colour is used.", color = TextDim, style = MaterialTheme.typography.bodyMedium)
        if (s.errors["icon"] != null) Text(s.errors["icon"]!!, color = Danger)
    }
    Section("Colours", Icons.Outlined.Palette) {
        ColorPicker("Theme colour (toolbar, status bar)", f.themeColor, error = s.errors["themeColor"]) { c -> vm.update { it.copy(themeColor = c) } }
        ColorPicker("Secondary colour (loader, buttons) · A = theme", e.secondaryColor, allowDefault = true, error = s.errors["extras.secondaryColor"]) { c -> vm.extras { it.copy(secondaryColor = c) } }
        ColorPicker("Status bar colour · A = theme", e.statusBarColor, allowDefault = true, error = s.errors["extras.statusBarColor"]) { c -> vm.extras { it.copy(statusBarColor = c) } }
    }
    Section("Splash screen", Icons.Outlined.Image) {
        Toggle("Splash colour = theme colour", null, s.splashSameAsTheme, onChange = vm::setSplashSame)
        if (!s.splashSameAsTheme) ColorPicker("Splash background", f.splashColor) { c -> vm.update { it.copy(splashColor = c) } }
        Text(stringResource(R.string.splash_image), style = MaterialTheme.typography.labelLarge, color = TextDim)
        val splashModel: Any? = s.splashUri ?: s.existingSplashUrl
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(72.dp, 128.dp).clip(RoundedCornerShape(12.dp)).background(hexToColor(f.splashColor)).border(1.dp, Outline, RoundedCornerShape(12.dp)),
                Alignment.Center,
            ) {
                if (splashModel != null) AsyncImage(splashModel, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else AppIcon(f.name, f.themeColor, null, size = 36.dp, model = s.iconUri ?: s.existingIconUrl)
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallAction(stringResource(R.string.pick_image), { pickSplash.launch(images) }, icon = Icons.Outlined.Image)
                if (splashModel != null) SmallAction(stringResource(R.string.remove), vm::removeSplash)
            }
        }
        Text("Optional full-screen image (up to 5 MB, fitted to 1080×1920). Without it the icon on your splash colour is shown.", color = TextDim, style = MaterialTheme.typography.bodyMedium)
        Stepper("Show splash at least", e.splashDurationMs, 0..10_000, step = 250, suffix = " ms") { v -> vm.extras { it.copy(splashDurationMs = v) } }
    }
    Section("Look", Icons.Outlined.DarkMode) {
        Choice("Dark mode", listOf("off" to "Off", "system" to "Follow phone", "always" to "Always dark"), e.darkMode) { v -> vm.extras { it.copy(darkMode = v) } }
        Toggle("Loading indicator", "Shown while pages load", f.loader) { v -> vm.update { it.copy(loader = v) } }
        if (f.loader) Choice("Loader style", listOf("bar" to "Top bar", "spinner" to "Spinner", "both" to "Both"), e.loaderStyle) { v -> vm.extras { it.copy(loaderStyle = v) } }
    }
}

// ------------------------------------------------------------------ step 4: features

@Composable
private fun HostsField(label: String, hosts: List<String>, error: String?, onChange: (List<String>) -> Unit) {
    var text by remember { mutableStateOf(hosts.joinToString(", ")) }
    Field(label, text, { v -> text = v; onChange(v.split(',', ' ', '\n').map { it.trim().lowercase() }.filter { it.isNotEmpty() }) },
        error, placeholder = "pay.example.com, *.cdn.example.com", keyboard = KeyboardType.Uri)
}

@Composable
private fun StepFeatures(s: WizardState, vm: WizardViewModel) {
    val f = s.form
    val e = f.extras
    val err = s.errors
    val ctx = LocalContext.current
    val pickJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            vm.setGoogleServices(uri, name ?: "google-services.json")
        }
    }

    Section("Navigation & layout", Icons.Outlined.Menu, initiallyOpen = true,
        subtitle = on(f.pullToRefresh, f.navigationButtons, f.fullScreenMode, e.toolbarEnabled, e.drawerEnabled, e.bottomBarEnabled, e.fabEnabled)) {
        Toggle("Pull to refresh", "Swipe down to reload", f.pullToRefresh) { v -> vm.update { it.copy(pullToRefresh = v) } }
        Toggle("Navigation buttons", "Back / forward / reload / home bar", f.navigationButtons) { v -> vm.update { it.copy(navigationButtons = v) } }
        Toggle("Full screen", "Hide status and navigation bars", f.fullScreenMode) { v -> vm.update { it.copy(fullScreenMode = v) } }
        HorizontalDivider()
        Toggle("Toolbar", "Title bar with menu: reload, share, open in browser, about, exit", e.toolbarEnabled) { v -> vm.extras { it.copy(toolbarEnabled = v) } }
        if (e.toolbarEnabled) Field("Toolbar title (empty = app name)", e.toolbarTitle, { v -> vm.extras { it.copy(toolbarTitle = v.take(40)) } })
        HorizontalDivider()
        Toggle("Side menu (drawer)", "Header with icon + your links", e.drawerEnabled) { v -> vm.extras { it.copy(drawerEnabled = v) } }
        if (e.drawerEnabled) {
            Field("Header subtitle", e.drawerHeaderSubtitle, { v -> vm.extras { it.copy(drawerHeaderSubtitle = v.take(80)) } })
            NavItemsEditor(e.drawerItems, 20, err["extras.drawerItems"]) { v -> vm.extras { it.copy(drawerItems = v) } }
        }
        HorizontalDivider()
        Toggle("Bottom navigation bar", "2–5 tabs", e.bottomBarEnabled) { v -> vm.extras { it.copy(bottomBarEnabled = v) } }
        if (e.bottomBarEnabled) NavItemsEditor(e.bottomBarItems, 5, err["extras.bottomBarItems"]) { v -> vm.extras { it.copy(bottomBarItems = v) } }
        HorizontalDivider()
        Toggle("Floating action button", "WhatsApp, call, e-mail, share…", e.fabEnabled) { v -> vm.extras { it.copy(fabEnabled = v) } }
        if (e.fabEnabled) {
            Dropdown("Action", Options.FAB_ACTIONS, e.fabAction) { v ->
                vm.extras { it.copy(fabAction = v, fabIcon = when (v) { "whatsapp" -> "whatsapp"; "call" -> "phone"; "email" -> "mail"; "sms" -> "chat"; "reload" -> "reload"; "home" -> "home"; "url" -> "globe"; else -> it.fabIcon }) }
            }
            if (e.fabAction in setOf("whatsapp", "call", "sms", "email", "url")) Field(
                when (e.fabAction) { "email" -> "E-mail address"; "url" -> "Link"; else -> "Phone number (with country code)" },
                e.fabValue, { v -> vm.extras { it.copy(fabValue = v.take(300)) } }, err["extras.fabValue"],
                keyboard = when (e.fabAction) { "email" -> KeyboardType.Email; "url" -> KeyboardType.Uri; else -> KeyboardType.Phone },
            )
            Dropdown("Icon", Options.ICONS, e.fabIcon) { v -> vm.extras { it.copy(fabIcon = v) } }
            ColorPicker("Button colour · A = secondary", e.fabColor, allowDefault = true, error = err["extras.fabColor"]) { c -> vm.extras { it.copy(fabColor = c) } }
        }
    }

    Section("Web content", Icons.Outlined.Code, initiallyOpen = false,
        subtitle = on(e.enableJavaScript, e.enableDomStorage, e.enableZoom, e.acceptCookies, e.thirdPartyCookies, e.enableOfflineCache, f.externalLinksInBrowser, e.allowFileDownloads, e.allowFileUploads, f.notificationsEnabled, e.jsBridge)) {
        Toggle("JavaScript", null, e.enableJavaScript) { v -> vm.extras { it.copy(enableJavaScript = v) } }
        Toggle("DOM storage", "localStorage / sessionStorage", e.enableDomStorage) { v -> vm.extras { it.copy(enableDomStorage = v) } }
        Toggle("Pinch to zoom", null, e.enableZoom) { v -> vm.extras { it.copy(enableZoom = v) } }
        Toggle("Cookies", "Keep users logged in", e.acceptCookies) { v -> vm.extras { it.copy(acceptCookies = v) } }
        Toggle("Third-party cookies", "Needed by some logins and payment pages", e.thirdPartyCookies, enabled = e.acceptCookies) { v -> vm.extras { it.copy(thirdPartyCookies = v) } }
        Choice("User agent", listOf("default" to "Mobile (default)", "desktop" to "Desktop view", "custom" to "Custom"), e.userAgentMode) { v -> vm.extras { it.copy(userAgentMode = v) } }
        if (e.userAgentMode == "custom") Field("Custom user agent", e.customUserAgent, { v -> vm.extras { it.copy(customUserAgent = v.take(400)) } }, err["extras.customUserAgent"])
        Choice("Cache", listOf("default" to "Normal", "cacheFirst" to "Cache first", "noCache" to "No cache"), e.cacheMode) { v -> vm.extras { it.copy(cacheMode = v) } }
        Toggle("Offline cache", "Show cached pages when there's no internet", e.enableOfflineCache) { v -> vm.extras { it.copy(enableOfflineCache = v) } }
        Toggle("Open external links in browser", "Other websites open outside the app", f.externalLinksInBrowser) { v -> vm.update { it.copy(externalLinksInBrowser = v) } }
        HostsField("Internal domains (open inside the app)", e.internalHosts, err["extras.internalHosts"]) { v -> vm.extras { it.copy(internalHosts = v) } }
        Toggle("File downloads", "Save files to Downloads, then open/share", e.allowFileDownloads) { v -> vm.extras { it.copy(allowFileDownloads = v) } }
        Toggle("File uploads", "Let forms pick photos and files", e.allowFileUploads) { v -> vm.extras { it.copy(allowFileUploads = v) } }
        Toggle("Web notifications", "Website Notification API → Android notifications", f.notificationsEnabled) { v -> vm.update { it.copy(notificationsEnabled = v) } }
        Toggle("JavaScript bridge", "window.WebToApp: share, toast, vibrate, notify, rewarded ads…", e.jsBridge) { v -> vm.extras { it.copy(jsBridge = v) } }
        Field("Custom CSS", e.customCss, { v -> vm.extras { it.copy(customCss = v.take(20_000)) } }, err["extras.customCss"], minLines = 3, mono = true, placeholder = ".site-header{display:none}")
        Field("Custom JavaScript", e.customJs, { v -> vm.extras { it.copy(customJs = v.take(50_000)) } }, err["extras.customJs"], minLines = 3, mono = true, placeholder = "console.log('in app')")
    }

    Section("Offline, screen & exit", Icons.Outlined.WifiOff, initiallyOpen = false, subtitle = on(e.showNoInternetAlert, e.keepScreenOn, e.exitConfirmation, e.doubleBackToExit)) {
        Toggle("No-internet alert", "Pop-up with Retry / Settings when offline", e.showNoInternetAlert) { v -> vm.extras { it.copy(showNoInternetAlert = v) } }
        Field("Offline page title", e.offlineTitle, { v -> vm.extras { it.copy(offlineTitle = v.take(60)) } }, placeholder = "You're offline")
        Field("Offline page message", e.offlineMessage, { v -> vm.extras { it.copy(offlineMessage = v.take(200)) } }, placeholder = "Check your connection and try again.")
        Toggle("Keep screen on", null, e.keepScreenOn) { v -> vm.extras { it.copy(keepScreenOn = v) } }
        Toggle("Exit confirmation dialog", null, e.exitConfirmation) { v -> vm.extras { it.copy(exitConfirmation = v) } }
        if (e.exitConfirmation) {
            Field("Dialog title", e.exitDialogTitle, { v -> vm.extras { it.copy(exitDialogTitle = v.take(60)) } }, placeholder = "Exit ${f.name}?")
            Field("Dialog message", e.exitDialogMessage, { v -> vm.extras { it.copy(exitDialogMessage = v.take(200)) } })
        } else Toggle("Press back twice to exit", null, e.doubleBackToExit) { v -> vm.extras { it.copy(doubleBackToExit = v) } }
    }

    Section("Permissions", Icons.Outlined.Lock, initiallyOpen = false, subtitle = on(e.permissionLocation, e.permissionCamera, e.permissionMicrophone, e.permissionStorage) + " · switched-off ones are removed") {
        Toggle("Location", "Maps, store finders", e.permissionLocation) { v -> vm.extras { it.copy(permissionLocation = v) } }
        Toggle("Camera", "Video calls, photo capture", e.permissionCamera) { v -> vm.extras { it.copy(permissionCamera = v) } }
        Toggle("Microphone", "Voice and video calls", e.permissionMicrophone) { v -> vm.extras { it.copy(permissionMicrophone = v) } }
        Toggle("Storage (Android 9 and older)", "Saving downloads on old phones", e.permissionStorage) { v -> vm.extras { it.copy(permissionStorage = v) } }
    }

    Section("Deep links", Icons.Outlined.Link, initiallyOpen = false, subtitle = on(e.deepLinksEnabled)) {
        Toggle("App links", "https links to your site open this app", e.deepLinksEnabled) { v -> vm.extras { it.copy(deepLinksEnabled = v) } }
        if (e.deepLinksEnabled) HostsField("Extra domains", e.deepLinkHosts, null) { v -> vm.extras { it.copy(deepLinkHosts = v) } }
        Field("Custom scheme (optional)", e.customScheme, { v -> vm.extras { it.copy(customScheme = v.lowercase().take(31)) } }, err["extras.customScheme"],
            placeholder = "myshop", supporting = "myshop://product/42 opens /product/42")
    }

    Section("Engagement", Icons.Outlined.Star, initiallyOpen = false, subtitle = on(e.ratingDialogEnabled, e.shareAppEnabled, e.privacyConsentOnFirstLaunch)) {
        Toggle("Ask for a rating", "Shows a rate dialog after some launches", e.ratingDialogEnabled) { v -> vm.extras { it.copy(ratingDialogEnabled = v) } }
        if (e.ratingDialogEnabled) Stepper("After launches", e.ratingAfterLaunches, 1..100) { v -> vm.extras { it.copy(ratingAfterLaunches = v) } }
        Toggle("Share app", "Menu item to share the Play Store link", e.shareAppEnabled) { v -> vm.extras { it.copy(shareAppEnabled = v) } }
        if (e.shareAppEnabled) Field("Share text (optional)", e.shareText, { v -> vm.extras { it.copy(shareText = v.take(300)) } })
        Field("Privacy policy URL", e.privacyPolicyUrl, { v -> vm.extras { it.copy(privacyPolicyUrl = v.trim()) } }, err["extras.privacyPolicyUrl"], keyboard = KeyboardType.Uri)
        Toggle("Ask to accept the policy on first launch", null, e.privacyConsentOnFirstLaunch, enabled = e.privacyPolicyUrl.isNotBlank()) { v -> vm.extras { it.copy(privacyConsentOnFirstLaunch = v) } }
    }

    Section("Ads (your AdMob)", Icons.Outlined.AdsClick, initiallyOpen = e.adsEnabled, subtitle = if (e.adsEnabled) "On · in your generated app" else "Off") {
        Toggle("Show AdMob ads", "Revenue goes to your own AdMob account", e.adsEnabled) { v -> vm.extras { it.copy(adsEnabled = v) } }
        if (e.adsEnabled) {
            Toggle("Use Google test ads", "Safe for testing – no real revenue", e.adsUseTestIds) { v -> vm.extras { it.copy(adsUseTestIds = v) } }
            if (!e.adsUseTestIds) {
                Field("AdMob app ID", e.admobAppId, { v -> vm.extras { it.copy(admobAppId = v.trim()) } }, err["extras.admobAppId"], placeholder = "ca-app-pub-…~…")
                Field("Banner ad unit", e.bannerAdId, { v -> vm.extras { it.copy(bannerAdId = v.trim()) } }, err["extras.bannerAdId"], placeholder = "ca-app-pub-…/…")
                Field("Interstitial ad unit", e.interstitialAdId, { v -> vm.extras { it.copy(interstitialAdId = v.trim()) } }, err["extras.interstitialAdId"])
                Field("Rewarded ad unit", e.rewardedAdId, { v -> vm.extras { it.copy(rewardedAdId = v.trim()) } }, err["extras.rewardedAdId"])
                Field("Native ad unit (exit dialog)", e.nativeAdId, { v -> vm.extras { it.copy(nativeAdId = v.trim()) } }, err["extras.nativeAdId"])
                Field("App-open ad unit", e.appOpenAdId, { v -> vm.extras { it.copy(appOpenAdId = v.trim()) } }, err["extras.appOpenAdId"])
            }
            Stepper("Interstitial every", e.interstitialEveryNPages, 1..100, suffix = " pages") { v -> vm.extras { it.copy(interstitialEveryNPages = v) } }
            Stepper("At most every", e.interstitialMinIntervalSec, 0..3600, step = 15, suffix = " s") { v -> vm.extras { it.copy(interstitialMinIntervalSec = v) } }
        }
    }

    Section("Firebase (push, analytics)", Icons.Outlined.NotificationsActive, initiallyOpen = e.pushEnabled || e.analyticsEnabled || e.crashlyticsEnabled, subtitle = on(e.pushEnabled, e.analyticsEnabled, e.crashlyticsEnabled)) {
        val gsName = s.googleServicesName ?: if (s.hasGoogleServices) "google-services.json (uploaded)" else null
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(gsName ?: "No google-services.json", Modifier.weight(1f), color = if (gsName != null) Success else TextDim)
            if (gsName != null) SmallAction(stringResource(R.string.remove), vm::removeGoogleServices)
            else SmallAction("Upload", { pickJson.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) })
        }
        if (err["googleServicesJson"] != null) Text(err["googleServicesJson"]!!, color = Danger)
        Text("From Firebase console → Project settings → your Android app (package ${f.packageName.ifBlank { "…" }}).", color = TextDim, style = MaterialTheme.typography.bodyMedium)
        Toggle("Push notifications (FCM)", "Send from Firebase → Messaging", e.pushEnabled) { v -> vm.extras { it.copy(pushEnabled = v) } }
        if (e.pushEnabled) Field("Topic", e.pushTopic, { v -> vm.extras { it.copy(pushTopic = v.trim()) } }, err["extras.pushTopic"])
        Toggle("Google Analytics", null, e.analyticsEnabled) { v -> vm.extras { it.copy(analyticsEnabled = v) } }
        Toggle("Crashlytics", "Crash reports", e.crashlyticsEnabled) { v -> vm.extras { it.copy(crashlyticsEnabled = v) } }
    }

    Section("Build", Icons.Outlined.Build, initiallyOpen = false, subtitle = on(e.validateUrlBeforeBuild)) {
        Toggle("Check the website before building", "Warns in the log if it can't be reached", e.validateUrlBeforeBuild) { v -> vm.extras { it.copy(validateUrlBeforeBuild = v) } }
    }
}

// ------------------------------------------------------------------ step 5: review

@Composable
private fun StepReview(s: WizardState, vm: WizardViewModel) {
    val f = s.form
    Row(
        Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(24.dp)).background(AccentSoft),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhoneMock(f.name.ifBlank { "App" }, f.themeColor, Modifier.padding(start = 12.dp).offset(y = 8.dp).size(76.dp, 120.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            AppIcon(f.name, f.themeColor, null, size = 40.dp, model = s.iconUri ?: s.existingIconUrl)
            Spacer(Modifier.height(4.dp))
            Text(f.name, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(f.packageName.ifBlank { "(automatic)" } + " · v${f.versionName} (${f.versionCode})", fontSize = 12.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Section(stringResource(R.string.step_review)) {
        ReviewRow("Website", f.websiteUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')) { vm.goTo(0) }
        ReviewRow("Category", f.extras.category.replaceFirstChar(Char::uppercase)) { vm.goTo(1) }
        ReviewRow("Orientation", f.orientation.replaceFirstChar(Char::uppercase)) { vm.goTo(1) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { vm.goTo(2) }) {
            Text("Colours", Modifier.weight(1f), fontSize = 14.sp, color = TextDim)
            listOf(f.themeColor, f.extras.secondaryColor.ifBlank { f.themeColor }, f.splashColor).forEach {
                Box(Modifier.padding(start = 6.dp).size(22.dp).clip(CircleShape).background(hexToColor(it)).border(1.dp, Outline, CircleShape))
            }
        }
        ReviewRow("Splash", "${f.extras.splashDurationMs} ms" + if (s.splashUri != null || s.existingSplashUrl != null) " · image" else "") { vm.goTo(2) }
    }
    Section(stringResource(R.string.step_features) + " · " + f.extras.featureLabels(f).size) {
        FeatureChips(f.extras.featureLabels(f))
    }
    if (f.extras.adsEnabled && !f.extras.adsUseTestIds) Text("Live AdMob IDs: don't tap your own ads.", color = Warn)
}

@Composable
private fun ReviewRow(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(label, Modifier.weight(0.4f), fontSize = 14.sp, color = TextDim)
        Text(value, Modifier.weight(0.6f), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Compact white/gray action button (40dp, radius 12, accent label). */
@Composable
private fun SmallAction(text: String, onClick: () -> Unit, enabled: Boolean = true, loading: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(12.dp))
            .background(if (LocalOnCard.current) MaterialTheme.colorScheme.background else com.saime.devs.webtoapp.ui.theme.Gray)
            .clickable(enabled = enabled && !loading, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
        else if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (enabled) MaterialTheme.colorScheme.primary else TextDim, maxLines = 1)
    }
}

@Composable
private fun on(vararg b: Boolean): String = stringResource(R.string.n_on, b.count { it })
