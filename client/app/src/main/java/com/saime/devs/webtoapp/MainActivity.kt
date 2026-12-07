package com.saime.devs.webtoapp

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import com.saime.devs.webtoapp.ui.theme.isDarkMode
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.saime.devs.webtoapp.ui.BuildViewModel
import com.saime.devs.webtoapp.ui.MainViewModel
import com.saime.devs.webtoapp.ui.ProfileViewModel
import com.saime.devs.webtoapp.ui.SettingsViewModel
import com.saime.devs.webtoapp.ui.WizardViewModel
import com.saime.devs.webtoapp.ui.screens.BuildScreen
import com.saime.devs.webtoapp.ui.screens.LegalScreen
import com.saime.devs.webtoapp.ui.screens.MainScreen
import com.saime.devs.webtoapp.ui.screens.Nav
import com.saime.devs.webtoapp.ui.screens.OnboardingScreen
import com.saime.devs.webtoapp.ui.screens.PreviewScreen
import com.saime.devs.webtoapp.ui.screens.SettingsScreen
import com.saime.devs.webtoapp.ui.screens.TutorialDetailScreen
import com.saime.devs.webtoapp.ui.screens.WizardScreen
import com.saime.devs.webtoapp.ui.screens.SplashRoute
import com.saime.devs.webtoapp.ui.screens.LanguageScreen
import com.saime.devs.webtoapp.ui.screens.ProScreen
import com.saime.devs.webtoapp.ui.screens.HelpScreen
import com.saime.devs.webtoapp.ui.screens.SupportScreen
import com.saime.devs.webtoapp.ui.screens.PushScreen
import com.saime.devs.webtoapp.ui.screens.StatsScreen
import com.saime.devs.webtoapp.ui.screens.PublishScreen
import com.saime.devs.webtoapp.ui.theme.WebToAppTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** In-app language (Profile > Language); "" keeps the phone's language. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        val tag = newBase.getSharedPreferences("webtoapp_settings", Context.MODE_PRIVATE).getString("language", "") ?: ""
        if (tag.isNotEmpty()) {
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val c = Configuration()
            c.fontScale = 0f
            c.setLocale(locale)
            c.setLayoutDirection(locale)
            applyOverrideConfiguration(c)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WebToAppApplication
        setContent {
            var themeMode by remember { mutableStateOf(app.settings.themeMode) }
            val dark = isDarkMode(themeMode)
            // Status / navigation bar icons follow the app theme (white screens need dark icons).
            DisposableEffect(dark) {
                val t = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                )
                onDispose {}
            }
            WebToAppTheme(themeMode) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    AppNav(
                        app,
                        themeMode = themeMode,
                        onThemeMode = { app.settings.themeMode = it; themeMode = it },
                        onLanguage = { app.settings.language = it; app.settings.languageChosen = true; recreate() },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNav(app: WebToAppApplication, themeMode: String, onThemeMode: (String) -> Unit, onLanguage: (String) -> Unit) {
    val nav = rememberNavController()
    val st = app.settings
    val afterSplash = when {
        !st.languageChosen && !st.onboardingDone -> "language/first"
        !st.onboardingDone -> "onboarding"
        else -> "main"
    }
    val enc = { s: String -> Uri.encode(s) }
    val callbacks = remember(nav) {
        Nav(
            createApp = { url, template ->
                val q = buildList {
                    if (url != null) add("url=${enc(url)}")
                    if (template != null) add("template=${enc(template)}")
                }.joinToString("&")
                nav.navigate("wizard" + if (q.isNotEmpty()) "?$q" else "")
            },
            editApp = { id -> nav.navigate("wizard?appId=$id") },
            openApp = { id -> nav.navigate("app/$id") },
            tutorial = { id -> nav.navigate("tutorial/$id") },
            serverSettings = { nav.navigate("settings") },
            legal = { kind -> nav.navigate("legal/$kind") },
            preview = { url -> nav.navigate("preview?url=${enc(url)}") },
            pro = { nav.navigate("pro") },
            help = { nav.navigate("help") },
            support = { nav.navigate("support") },
            language = { nav.navigate("language/settings") },
            push = { id -> nav.navigate("push/$id") },
            stats = { id -> nav.navigate("stats/$id") },
            publish = { id -> nav.navigate("publish/$id") },
        )
    }
    val opt = { name: String -> navArgument(name) { type = NavType.StringType; nullable = true; defaultValue = null } }

    NavHost(nav, startDestination = "splash") {
        composable("splash") {
            SplashRoute(onReady = { nav.navigate(afterSplash) { popUpTo("splash") { inclusive = true } } })
        }
        composable("language/{mode}") { entry ->
            val first = entry.arguments?.getString("mode") == "first"
            LanguageScreen(
                current = st.language, firstRun = first,
                onBack = if (first) null else ({ nav.popBackStack(); Unit }),
                onDone = { tag ->
                    if (tag == st.language) { st.languageChosen = true; if (first) nav.navigate("onboarding") { popUpTo(0) } else nav.popBackStack() }
                    else onLanguage(tag)
                },
            )
        }
        composable("onboarding") {
            OnboardingScreen(onDone = {
                app.settings.onboardingDone = true
                nav.navigate("main") { popUpTo("onboarding") { inclusive = true } }
            })
        }
        composable("main") {
            MainScreen(
                vm = viewModel { MainViewModel(app) },
                profileVm = viewModel { ProfileViewModel(app) },
                settingsVm = viewModel { SettingsViewModel(app) },
                nav = callbacks,
                themeMode = themeMode,
                language = app.settings.language,
                onThemeMode = onThemeMode,
            )
        }
        composable("wizard?appId={appId}&url={url}&template={template}", arguments = listOf(opt("appId"), opt("url"), opt("template"))) { entry ->
            val appId = entry.arguments?.getString("appId")
            val url = entry.arguments?.getString("url")
            val template = entry.arguments?.getString("template")
            WizardScreen(
                vm = viewModel(key = "wizard-$appId-$url-$template") { WizardViewModel(app, appId, url, template) },
                onBack = { nav.popBackStack() },
                onDone = { id -> nav.navigate("app/$id") { popUpTo("main") } },
                onPreview = callbacks.preview,
                onPro = callbacks.pro,
            )
        }
        composable("app/{appId}") { entry ->
            val appId = entry.arguments?.getString("appId")!!
            BuildScreen(
                vm = viewModel(key = "build-$appId") { BuildViewModel(app, appId) },
                onBack = { nav.popBackStack() },
                onEdit = callbacks.editApp,
                onOpenApp = { id -> nav.navigate("app/$id") { popUpTo("main") } },
                onPreview = callbacks.preview,
                nav = callbacks,
                onMyApps = { nav.popBackStack("main", inclusive = false) },
            )
        }
        composable("tutorial/{id}") { entry -> TutorialDetailScreen(entry.arguments?.getString("id")!!, onBack = { nav.popBackStack() }, onTry = { callbacks.createApp(null, null) }) }
        composable("pro") { ProScreen(onClose = { nav.popBackStack() }) }
        composable("help") { HelpScreen(onBack = { nav.popBackStack() }, onSupport = callbacks.support) }
        composable("support") { SupportScreen(onBack = { nav.popBackStack() }, onHelp = callbacks.help) }
        composable("push/{appId}") { entry ->
            val id = entry.arguments?.getString("appId")!!
            PushScreen(vm = viewModel(key = "build-$id") { BuildViewModel(app, id) }, onBack = { nav.popBackStack() }, onPro = callbacks.pro)
        }
        composable("stats/{appId}") { entry ->
            val id = entry.arguments?.getString("appId")!!
            StatsScreen(vm = viewModel(key = "build-$id") { BuildViewModel(app, id) }, onBack = { nav.popBackStack() })
        }
        composable("publish/{appId}") { entry ->
            val id = entry.arguments?.getString("appId")!!
            PublishScreen(vm = viewModel(key = "build-$id") { BuildViewModel(app, id) }, store = st, onBack = { nav.popBackStack() }, onPro = callbacks.pro)
        }
        composable("legal/{kind}") { entry -> LegalScreen(entry.arguments?.getString("kind")!!, onBack = { nav.popBackStack() }) }
        composable("preview?url={url}", arguments = listOf(opt("url"))) { entry ->
            PreviewScreen(entry.arguments?.getString("url") ?: "about:blank", onClose = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(vm = viewModel { SettingsViewModel(app) }, onBack = { nav.popBackStack() })
        }
    }
}
