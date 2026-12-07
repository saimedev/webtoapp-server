package com.saime.devs.webtoapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.data.AppDto
import com.saime.devs.webtoapp.data.TemplateDto
import com.saime.devs.webtoapp.ui.MainViewModel
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.DangerSoft
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.Tile
import com.saime.devs.webtoapp.ui.theme.W2A
import com.saime.devs.webtoapp.util.Validation

@Composable
fun HomeTab(vm: MainViewModel, nav: Nav, onSeeAll: () -> Unit, onHelp: () -> Unit = {}) {
    val s by vm.state.collectAsState()
    var url by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val invalid = stringResource(R.string.invalid_url)
    var howTo by rememberSaveable { mutableStateOf(false) }
    if (howTo) HowToSheet(onDismiss = { howTo = false }, onTutorial = { howTo = false; onHelp() })

    fun convert() {
        val u = url.trim().let { if (!it.startsWith("http")) "https://$it" else it }
        if (!Validation.isValidUrl(u)) { error = invalid; return }
        error = null
        nav.createApp(u, null)
    }

    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding()) {
        // Header: 72dp, title 18/800, "?" and server status.
        Row(
            Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_header), fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CircleIconButton(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.how_to_title), { howTo = true })
            ProPill(onClick = nav.pro)
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (s.serverOk == false) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(DangerSoft).clickable { nav.serverSettings() }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconTile(Icons.Outlined.CloudOff, Color.White, size = 32.dp, radius = 10.dp, tint = Danger, iconSize = 18.dp)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.server_offline_title), color = Danger, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(stringResource(R.string.server_offline_sub), color = Danger.copy(alpha = 0.8f), fontSize = 11.sp, lineHeight = 14.sp)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Danger)
                }
            }

            // Create your app card (--accent-soft, radius 24).
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AccentSoft).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.home_hero_title), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                OutlinedTextField(
                    value = url, onValueChange = { url = it.trim(); error = null },
                    placeholder = { Text(stringResource(R.string.home_url_hint), fontSize = 15.sp, color = TextDim) },
                    leadingIcon = { Icon(Icons.Outlined.Public, null, Modifier.size(20.dp)) },
                    trailingIcon = {
                        Box(
                            Modifier.padding(end = 8.dp).size(40.dp).clip(RoundedCornerShape(12.dp)).background(AccentSoft)
                                .clickable(role = Role.Button) { clipboard.getText()?.text?.trim()?.let { url = it; error = null } },
                            Alignment.Center,
                        ) { Icon(Icons.Outlined.ContentPaste, stringResource(R.string.paste), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) }
                    },
                    isError = error != null, supportingText = error?.let { { Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold) } }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = Ink),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { convert() }),
                    shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(container = W2A.c.bg), modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(stringResource(R.string.convert), ::convert, height = 48.dp, icon = Icons.Rounded.Add)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(stringResource(R.string.home_templates))
                LazyRow(
                    Modifier.padding(horizontal = 0.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    if (s.templates.isNotEmpty()) items(s.templates, key = { it.id }) { t -> TemplateCard(t) { nav.createApp(null, t.id) } }
                    // Server templates not loaded (offline / first launch): show the v4 defaults, opening a blank wizard.
                    else items(FALLBACK_TEMPLATES, key = { it.id }) { t -> TemplateCard(t) { nav.createApp(null, null) } }
                }
            }

            if (s.apps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(stringResource(R.string.home_recent)) {
                        Text(
                            stringResource(R.string.see_all), Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSeeAll).padding(horizontal = 4.dp, vertical = 6.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(end = 4.dp)) {
                        items(s.apps.take(10), key = { it.id }) { a -> HomeAppCard(a) { nav.openApp(a.id) } }
                    }
                }
            } else if (!s.loading) {
                // First time: 3-step guide instead of a list.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(stringResource(R.string.home_steps_title))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        StepLine(1, R.string.home_step1_title, R.string.home_step1_body)
                        StepLine(2, R.string.home_step2_title, R.string.home_step2_body)
                        StepLine(3, R.string.home_step3_title, R.string.home_step3_body)
                    }
                }
            } else {
                // Loading: v4 skeleton blocks.
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(2) { Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).background(Soft.copy(alpha = 0.7f))) }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        trailing()
    }
}

@Composable
private fun StepLine(n: Int, title: Int, body: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(if (n == 1) MaterialTheme.colorScheme.primary else Soft), Alignment.Center) {
            Text("$n", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (n == 1) Color.White else TextDim)
        }
        Column {
            Text(stringResource(title), fontSize = 14.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text(stringResource(body), fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
        }
    }
}

/** Colour + icon per template, from the prototype's Quick create palette. */
private fun templateLook(t: TemplateDto): Triple<Color, Color, ImageVector> = when (t.category ?: t.id) {
    "store" -> Triple(Tile.OrangeSoft, Tile.Orange, Icons.Rounded.ShoppingBag)
    "news" -> Triple(Tile.GreenSoft, Tile.Green, Icons.AutoMirrored.Rounded.Article)
    "restaurant" -> Triple(Tile.AmberSoft, Tile.Amber, Icons.Rounded.Restaurant)
    "education" -> Triple(Tile.BlueSoft, Tile.Blue, Icons.Rounded.School)
    "social" -> Triple(Tile.PinkSoft, Tile.Pink, Icons.Rounded.Groups)
    "portfolio" -> Triple(Tile.PurpleSoft, Tile.Purple, Icons.Rounded.Work)
    "business" -> Triple(Tile.BlueSoft, Tile.Blue, Icons.Rounded.Business)
    "blog" -> Triple(Tile.PinkSoft, Tile.Pink, Icons.Rounded.EditNote)
    "saas" -> Triple(Tile.GreenSoft, Tile.Green, Icons.Rounded.Dashboard)
    else -> Triple(Tile.PurpleSoft, Tile.Purple, Icons.Rounded.CropSquare)
}

/** Quick create tile: 112×104, radius 20, soft tint, 40dp icon square radius 12, 13sp ExtraBold label. */
@Composable
private fun TemplateCard(t: TemplateDto, onClick: () -> Unit) {
    val (soft, solid, icon) = templateLook(t)
    Column(
        Modifier.width(112.dp).height(104.dp).clip(RoundedCornerShape(20.dp)).background(if (W2A.c.dark) Gray else soft)
            .clickable(onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        IconTile(icon, solid, size = 40.dp, radius = 12.dp, iconSize = 22.dp)
        Text(t.title, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Home "My apps" row: gray, radius 16, 44dp icon, status pill, chevron. */
@Composable
private fun HomeAppRow(a: AppDto, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gray).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AppIcon(a.name, a.themeColor, a.iconUrl, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(a.name, fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(a.websiteUrl.removePrefix("https://").removePrefix("http://"), fontSize = 12.sp, lineHeight = 16.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusChip(a.latestBuild?.status)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = com.saime.devs.webtoapp.ui.theme.Off)
        }
        val b = a.latestBuild
        if (b?.isActive == true) {
            val p = (b.progress ?: 0) / 100f
            val m = Modifier.fillMaxWidth().padding(top = 10.dp).height(6.dp).clip(RoundedCornerShape(3.dp))
            if (p > 0f) LinearProgressIndicator(progress = { p }, modifier = m, trackColor = Soft, drawStopIndicator = {})
            else LinearProgressIndicator(m, trackColor = Soft)
        }
    }
}

/** v4 Home "My apps" carousel card: mock phone screen in the app colour, icon badge, name + status. */
@Composable
private fun HomeAppCard(a: AppDto, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(150.dp).height(176.dp).clip(RoundedCornerShape(20.dp)).background(Gray).padding(6.dp)) {
            MiniSitePreview(a.name, hexColor(a.themeColor), Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.BottomStart).padding(6.dp)) { AppIcon(a.name, a.themeColor, a.iconUrl, size = 36.dp) }
            val b = a.latestBuild
            if (b?.isActive == true) {
                val p = (b.progress ?: 0) / 100f
                val m = Modifier.align(Alignment.BottomEnd).padding(start = 52.dp, end = 8.dp, bottom = 12.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                if (p > 0f) LinearProgressIndicator(progress = { p }, modifier = m, trackColor = Soft, drawStopIndicator = {})
                else LinearProgressIndicator(m, trackColor = Soft)
            }
        }
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(a.name, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            StatusChip(a.latestBuild?.status)
        }
    }
}

/** v4 "How to create an app" sheet (opened from the header "?"). */
@Composable
private fun HowToSheet(onDismiss: () -> Unit, onTutorial: () -> Unit) {
    W2ASheet(onDismiss) {
        Text(stringResource(R.string.how_to_title), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StepLine(1, R.string.home_step1_title, R.string.home_step1_body)
            StepLine(2, R.string.home_step2_title, R.string.home_step2_body)
            StepLine(3, R.string.home_step3_title, R.string.home_step3_body)
        }
        PrimaryButton(stringResource(R.string.got_it), onDismiss)
        SecondaryButton(stringResource(R.string.watch_tutorial), onTutorial)
    }
}

private val FALLBACK_TEMPLATES = listOf(
    TemplateDto("store", "E-commerce", null, "store", null, null, null, null),
    TemplateDto("news", "News", null, "news", null, null, null, null),
    TemplateDto("restaurant", "Restaurant", null, "restaurant", null, null, null, null),
)
