package com.saime.devs.webtoapp.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.W2A
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.ui.MainViewModel
import com.saime.devs.webtoapp.ui.ProfileViewModel
import com.saime.devs.webtoapp.ui.SettingsViewModel

/** Callbacks into the NavHost. */
class Nav(
    val createApp: (url: String?, templateId: String?) -> Unit,
    val editApp: (id: String) -> Unit,
    val openApp: (id: String) -> Unit,
    val tutorial: (id: String) -> Unit,
    val serverSettings: () -> Unit,
    val legal: (kind: String) -> Unit,
    val preview: (url: String) -> Unit,
    val pro: () -> Unit = {},
    val help: () -> Unit = {},
    val support: () -> Unit = {},
    val language: () -> Unit = {},
    val push: (id: String) -> Unit = {},
    val stats: (id: String) -> Unit = {},
    val publish: (id: String) -> Unit = {},
)

@Composable
fun MainScreen(
    vm: MainViewModel,
    profileVm: ProfileViewModel,
    settingsVm: SettingsViewModel,
    nav: Nav,
    themeMode: String,
    language: String,
    onThemeMode: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var askExit by remember { mutableStateOf(false) }
    val s by vm.state.collectAsState()
    val snack = remember { SnackbarHostState() }
    val activity = LocalContext.current as? Activity

    LaunchedEffect(Unit) { vm.refresh(silent = true) }
    LaunchedEffect(s.message) { s.message?.let { snack.showSnackbar(it); vm.clearMessage() } }

    BackHandler { if (tab != 0) tab = 0 else askExit = true }

    if (askExit) {
        ConfirmSheet(
            title = stringResource(R.string.exit_title), body = stringResource(R.string.exit_body), confirm = stringResource(R.string.exit),
            onConfirm = { activity?.finish() }, onDismiss = { askExit = false }, icon = Icons.AutoMirrored.Outlined.Logout, destructive = false,
        )
    }

    val tabs = listOf(
        Triple(R.string.nav_home, Icons.Rounded.Home, "home"),
        Triple(R.string.nav_projects, Icons.Rounded.GridView, "projects"),
        Triple(R.string.nav_tutorials, Icons.Rounded.SmartDisplay, "tutorials"),
        Triple(R.string.nav_profile, Icons.Rounded.Settings, "profile"),
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Each tab applies its own status-bar padding; only the bottom bar height is reserved here.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = { W2ANavBar(tabs.map { stringResource(it.first) to it.second }, tab) { tab = it } },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> HomeTab(vm, nav, onSeeAll = { tab = 1 }, onHelp = { tab = 2 })
                1 -> ProjectsTab(vm, nav)
                2 -> TutorialsTab(nav)
                else -> ProfileTab(profileVm, settingsVm, nav, themeMode, language, onThemeMode, onServerChanged = { vm.refresh(silent = true) })
            }
        }
    }
}

/** Prototype bottom bar: 64dp, white, 0.5dp top hairline, 56×32 accent-soft pill behind the selected icon. */
@Composable
private fun W2ANavBar(items: List<Pair<String, ImageVector>>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(W2A.c.bg).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(W2A.c.navLine))
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            items.forEachIndexed { i, (label, icon) ->
                val sel = i == selected
                val color by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else TextDim, label = "nav")
                val pill by animateColorAsState(if (sel) AccentSoft else Color.Transparent, label = "pill")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.size(56.dp, 32.dp).clip(RoundedCornerShape(16.dp)).background(pill), Alignment.Center) {
                        Icon(icon, label, Modifier.size(22.dp), tint = color)
                    }
                    Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
                }
            }
        }
    }
}
