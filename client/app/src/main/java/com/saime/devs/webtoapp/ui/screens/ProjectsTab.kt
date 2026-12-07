package com.saime.devs.webtoapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.W2A
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saime.devs.webtoapp.R
import androidx.compose.material.icons.outlined.Download
import com.saime.devs.webtoapp.data.AppDto
import com.saime.devs.webtoapp.ui.MainViewModel
import com.saime.devs.webtoapp.ui.theme.Outline
import com.saime.devs.webtoapp.ui.theme.Surface1
import com.saime.devs.webtoapp.ui.theme.TextDim

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsTab(vm: MainViewModel, nav: Nav) {
    val s by vm.state.collectAsState()
    var confirmDelete by remember { mutableStateOf<AppDto?>(null) }
    var filter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("all") }
    var searching by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val list = vm.filtered(s).filter {
        when (filter) {
            "ready" -> it.latestBuild?.status == "SUCCESS"
            "drafts" -> it.latestBuild?.status != "SUCCESS"
            else -> true
        }
    }

    confirmDelete?.let { a ->
        ConfirmSheet(
            title = stringResource(R.string.delete_title, a.name), body = stringResource(R.string.delete_body), confirm = stringResource(R.string.menu_delete),
            onConfirm = { vm.delete(a.id); confirmDelete = null }, onDismiss = { confirmDelete = null }, icon = Icons.Outlined.Delete,
        )
    }

    Box(Modifier.fillMaxSize().background(W2A.c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PageTitle(stringResource(R.string.projects_title), Modifier.weight(1f))
                CircleIconButton(Icons.Outlined.Search, stringResource(R.string.search_hint), { searching = !searching; if (!searching) vm.setQuery("") })
                CircleIconButton(Icons.Rounded.Add, stringResource(R.string.create_app), { nav.createApp(null, null) })
            }
            if (searching || s.query.isNotEmpty()) OutlinedTextField(
                value = s.query, onValueChange = vm::setQuery, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(20.dp)) },
                placeholder = { Text(stringResource(R.string.search_hint), color = TextDim) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = Ink),
                shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            )
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(stringResource(R.string.filter_all), filter == "all", { filter = "all" })
                PillChip(stringResource(R.string.status_ready), filter == "ready", { filter = "ready" })
                PillChip(stringResource(R.string.filter_drafts), filter == "drafts", { filter = "drafts" })
            }
            PullToRefreshBox(isRefreshing = s.loading && s.apps.isNotEmpty(), onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
                when {
                    s.loading && s.apps.isEmpty() -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(24.dp)).background(Soft.copy(alpha = 0.7f))) }
                    }
                    list.isEmpty() -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
                        EmptyState(Icons.Rounded.GridView, stringResource(R.string.projects_empty), s.error ?: stringResource(R.string.projects_empty_body)) {
                            PrimaryButton(stringResource(R.string.create_first_app), { nav.createApp(null, null) }, Modifier, icon = Icons.Rounded.Add)
                            TextButton(onClick = { vm.refresh() }) {
                                Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.refresh), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    else -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list, key = { it.id }) { a ->
                            AppRow(a, onClick = { nav.openApp(a.id) }) {
                                AppMenu(
                                    onView = { nav.openApp(a.id) }, onEdit = { nav.editApp(a.id) }, onDuplicate = { vm.duplicate(a.id) },
                                    onRebuild = { vm.rebuild(a.id) }, onDelete = { confirmDelete = a },
                                    onApk = if (a.latestBuild?.status == "SUCCESS") ({ vm.download(a, "apk") }) else null,
                                    onAab = if (a.latestBuild?.status == "SUCCESS") ({ vm.download(a, "aab") }) else null,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAction(label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(end = 6.dp).height(28.dp).clip(RoundedCornerShape(8.dp)).background(W2A.c.bg).clickable(onClick = onClick).padding(horizontal = 8.dp),
        Alignment.Center,
    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) }
}

/** My Apps row: gray, radius 24, padding 16, 48dp icon, name 16/800, "url · v1.0.0" 14 text2, status pill. */
@Composable
fun AppRow(a: AppDto, onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface1).clickable(onClick = onClick).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp, 60.dp)) {
                MiniSitePreview(a.name, hexColor(a.themeColor), Modifier.size(46.dp, 54.dp), radius = 8.dp)
                Box(Modifier.align(Alignment.BottomEnd)) { AppIcon(a.name, a.themeColor, a.iconUrl, size = 22.dp) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    a.websiteUrl.removePrefix("https://").removePrefix("http://").trimEnd('/') + " · v" + a.versionName,
                    fontSize = 13.sp, lineHeight = 20.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            StatusChip(a.latestBuild?.status)
            trailing?.invoke()
        }
        val b = a.latestBuild
        if (b?.isActive == true) {
            val p = (b.progress ?: 0) / 100f
            val m = Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp).clip(RoundedCornerShape(3.dp))
            if (p > 0f) LinearProgressIndicator(progress = { p }, modifier = m, trackColor = Soft, drawStopIndicator = {})
            else LinearProgressIndicator(m, trackColor = Soft)
        }
    }
}

@Composable
private fun AppMenu(onView: () -> Unit, onEdit: () -> Unit, onDuplicate: () -> Unit, onRebuild: () -> Unit, onDelete: () -> Unit, onApk: (() -> Unit)? = null, onAab: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Outlined.MoreVert, null, tint = TextDim) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = W2A.c.bg, shape = RoundedCornerShape(16.dp)) {
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_view)) }, leadingIcon = { Icon(Icons.Outlined.Info, null) }, onClick = { open = false; onView() })
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_edit)) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { open = false; onEdit() })
            if (onApk != null) DropdownMenuItem(text = { Text("Download APK") }, leadingIcon = { Icon(Icons.Outlined.Download, null) }, onClick = { open = false; onApk() })
            if (onAab != null) DropdownMenuItem(text = { Text("Download AAB") }, leadingIcon = { Icon(Icons.Outlined.Download, null) }, onClick = { open = false; onAab() })
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_rebuild)) }, leadingIcon = { Icon(Icons.Outlined.Refresh, null) }, onClick = { open = false; onRebuild() })
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_duplicate)) }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }, onClick = { open = false; onDuplicate() })
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_delete)) }, leadingIcon = { Icon(Icons.Outlined.Delete, null) }, onClick = { open = false; onDelete() })
        }
    }
}
