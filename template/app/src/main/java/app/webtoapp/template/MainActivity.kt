package app.webtoapp.template

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.widget.Toolbar
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import app.webtoapp.template.ads.Ads
import app.webtoapp.template.push.Push
import org.json.JSONObject

class MainActivity : ComponentActivity() {

    private lateinit var cfg: AppConfig
    private lateinit var web: WebView
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var progress: ProgressBar
    private lateinit var spinner: ProgressBar
    private lateinit var offline: LinearLayout
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var navBar: LinearLayout
    private lateinit var drawer: DrawerLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var toolbar: Toolbar
    private val prefs by lazy { getSharedPreferences("w2a", MODE_PRIVATE) }
    private val main = Handler(Looper.getMainLooper())

    private var firstPageReady = false
    private var splashDone = false
    private var lastFailedUrl: String? = null
    private var lastShownUrl: String? = null
    private var mainHost: String = ""
    @Volatile private var currentHost: String = ""
    private var lastBackPress = 0L
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var noInternetDialog: AlertDialog? = null
    private var appOpenShown = false
    private val bottomViews = mutableListOf<Pair<NavItem, LinearLayout>>()

    // Pending callbacks for runtime-permission / picker flows
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingGeo: Pair<String, GeolocationPermissions.Callback>? = null
    private var pendingWebPermission: PermissionRequest? = null
    private var pendingDownload: (() -> Unit)? = null
    private val myDownloads = mutableSetOf<Long>()

    private val fileChooser = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        filePathCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res.resultCode, res.data))
        filePathCallback = null
    }

    private val geoPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result.values.any { it }
        pendingGeo?.let { (origin, cb) -> cb.invoke(origin, granted, false) }
        pendingGeo = null
    }

    private val mediaPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        pendingWebPermission?.let { grantWebPermission(it) }
        pendingWebPermission = null
    }

    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingDownload?.invoke()
        pendingDownload = null
    }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val downloadDone = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (id in myDownloads) { myDownloads.remove(id); onDownloadFinished(id) }
        }
    }

    // ---------------------------------------------------------------- dark mode

    /** "off" forces light resources, "always" forces night resources, "system" follows the phone. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        val mode = try { AppConfig.load(newBase).darkMode } catch (_: Exception) { "off" }
        val night = when (mode) {
            "always" -> Configuration.UI_MODE_NIGHT_YES
            "system" -> null
            else -> Configuration.UI_MODE_NIGHT_NO
        }
        if (night != null) {
            val c = Configuration()
            c.fontScale = 0f // 0 = "not overridden", keeps the user's font size
            c.uiMode = (newBase.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            applyOverrideConfiguration(c)
        }
    }

    private fun isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        cfg = AppConfig.load(this)
        val started = SystemClock.elapsedRealtime()
        // System splash: until the first page renders (max 2.5 s), or the configured minimum.
        // With a custom splash image the system splash leaves at once and the image overlay takes over.
        splash.setKeepOnScreenCondition {
            val t = SystemClock.elapsedRealtime() - started
            if (cfg.hasSplashImage) false
            else (!firstPageReady && t < 2500) || t < cfg.splashDurationMs
        }

        requestedOrientation = when (cfg.orientation) {
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (cfg.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_main)
        web = findViewById(R.id.web)
        swipe = findViewById(R.id.swipe)
        progress = findViewById(R.id.progress)
        spinner = findViewById(R.id.spinner)
        offline = findViewById(R.id.offline)
        fullscreenContainer = findViewById(R.id.fullscreen_container)
        navBar = findViewById(R.id.nav_bar)
        drawer = findViewById(R.id.drawer)
        bottomBar = findViewById(R.id.bottom_bar)
        toolbar = findViewById(R.id.toolbar)
        mainHost = hostOf(cfg.url)

        setupWindow()
        setupSplashImage()
        setupWebView()
        setupChrome()
        setupNavigation()
        setupToolbar()
        setupDrawer()
        setupBottomBar()
        setupFab()
        setupBack()
        setupOfflineTexts()

        Notifications.ensureChannels(this)
        if (cfg.notificationsEnabled || cfg.pushEnabled) askNotificationPermission()
        if (cfg.pushEnabled && Push.AVAILABLE) Push.init(this, cfg.pushTopic)
        ContextCompat.registerReceiver(this, downloadDone, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_EXPORTED)

        val launches = prefs.getInt("launches", 0) + if (savedInstanceState == null) 1 else 0
        prefs.edit().putInt("launches", launches).apply()

        runAfterConsent {
            startAds()
            if (savedInstanceState != null) web.restoreState(savedInstanceState) else loadStart(intent)
            if (!isOnline() && cfg.showNoInternetAlert) showNoInternetAlert()
            main.postDelayed({ maybeAskForRating() }, 4000)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        startUrlFrom(intent)?.let { showOffline(false); web.loadUrl(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() { super.onResume(); web.onResume() }

    override fun onPause() { web.onPause(); CookieManager.getInstance().flush(); super.onPause() }

    override fun onDestroy() {
        try { unregisterReceiver(downloadDone) } catch (_: Exception) { }
        Ads.destroy()
        web.destroy()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- window / insets

    private fun contrastOn(color: Int) = if (ColorUtils.calculateLuminance(color) > 0.5) Color.BLACK else Color.WHITE

    private fun setupWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val root = findViewById<View>(R.id.root)
        root.setBackgroundColor(cfg.statusBarColor)
        val controller = WindowInsetsControllerCompat(window, root)
        controller.isAppearanceLightStatusBars = ColorUtils.calculateLuminance(cfg.statusBarColor) > 0.5
        if (cfg.fullScreenMode) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        val panel = findViewById<View>(R.id.drawer_header)
        val headerPad = panel.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val types = if (cfg.fullScreenMode) WindowInsetsCompat.Type.displayCutout()
            else WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            val bars = insets.getInsets(types)
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            panel.setPadding(panel.paddingLeft, headerPad + bars.top, panel.paddingRight, panel.paddingBottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && (cfg.fullScreenMode || customView != null)) {
            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun setupSplashImage() {
        val overlay = findViewById<View>(R.id.splash_overlay)
        if (!cfg.hasSplashImage) { splashDone = true; return }
        overlay.setBackgroundColor(cfg.splashColor)
        overlay.isVisible = true
        val min = maxOf(cfg.splashDurationMs, 600).toLong()
        main.postDelayed({
            overlay.animate().alpha(0f).setDuration(250).withEndAction {
                overlay.isVisible = false
                splashDone = true
                maybeShowAppOpen()
            }.start()
        }, min)
    }

    // ---------------------------------------------------------------- WebView

    private fun userAgent(default: String): String = when (cfg.userAgentMode) {
        "custom" -> cfg.customUserAgent.ifBlank { default }
        "desktop" -> {
            val chrome = Regex("Chrome/([\\d.]+)").find(default)?.groupValues?.get(1) ?: "124.0.0.0"
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chrome Safari/537.36"
        }
        else -> "$default WebToApp/2.0"
    }

    private fun cacheModeNow(): Int = when {
        cfg.cacheMode == "noCache" -> WebSettings.LOAD_NO_CACHE
        cfg.cacheMode == "cacheFirst" -> WebSettings.LOAD_CACHE_ELSE_NETWORK
        !isOnline() && cfg.enableOfflineCache -> WebSettings.LOAD_CACHE_ELSE_NETWORK
        else -> WebSettings.LOAD_DEFAULT
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        with(web.settings) {
            javaScriptEnabled = cfg.enableJavaScript
            domStorageEnabled = cfg.enableDomStorage
            databaseEnabled = cfg.enableDomStorage
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = cfg.enableZoom
            displayZoomControls = false
            setSupportZoom(cfg.enableZoom)
            mediaPlaybackRequiresUserGesture = false
            setGeolocationEnabled(cfg.permissionLocation)
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = cacheModeNow()
            userAgentString = userAgent(userAgentString)
        }
        if (cfg.darkMode != "off" && WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(web.settings, true)
        }
        if (isNight()) web.setBackgroundColor(ContextCompat.getColor(this, R.color.w2a_surface))
        CookieManager.getInstance().setAcceptCookie(cfg.acceptCookies)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, cfg.acceptCookies && cfg.thirdPartyCookies)

        if (cfg.notificationsEnabled) web.addJavascriptInterface(NativeBridge(), "WebToAppNative")
        if (cfg.jsBridge && cfg.enableJavaScript) web.addJavascriptInterface(AppBridge(), "WebToApp")

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                handleUrl(request.url, request.isForMainFrame)

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                currentHost = hostOf(url)
                showLoading(true)
            }

            override fun onPageFinished(view: WebView, url: String) {
                firstPageReady = true
                swipe.isRefreshing = false
                showLoading(false)
                updateNavButtons()
                updateBottomSelection(url)
                if (cfg.notificationsEnabled) view.evaluateJavascript(NOTIFICATION_SHIM, null)
                if (isInternal(hostOf(url))) injectCustomCode(view)
                if (cfg.toolbarEnabled && cfg.toolbarTitle.isBlank()) toolbar.title = view.title
                if (url != lastShownUrl && url.startsWith("http") && offline.visibility != View.VISIBLE) {
                    if (lastShownUrl != null) Ads.onPageShown(this@MainActivity)
                    lastShownUrl = url
                }
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    lastFailedUrl = request.url.toString()
                    showOffline(true)
                    if (cfg.showNoInternetAlert && !isOnline()) showNoInternetAlert()
                }
            }
        }

        web.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (!cfg.allowFileDownloads) toast(getString(R.string.downloads_disabled))
            else download(url, userAgent, contentDisposition, mimeType)
        }
    }

    private fun showLoading(on: Boolean) {
        if (!cfg.loader) return
        val bar = cfg.loaderStyle == "bar" || cfg.loaderStyle == "both"
        val spin = cfg.loaderStyle == "spinner" || cfg.loaderStyle == "both"
        if (bar) progress.isVisible = on
        if (spin) spinner.isVisible = on && !swipe.isRefreshing
    }

    /** Owner-supplied CSS and JS, injected into the app's own pages after each load. */
    private fun injectCustomCode(view: WebView) {
        if (!cfg.enableJavaScript) return
        if (cfg.customCss.isNotBlank()) {
            val b64 = Base64.encodeToString(cfg.customCss.toByteArray(), Base64.NO_WRAP)
            view.evaluateJavascript(
                "(function(){var s=document.getElementById('w2a-css');if(!s){s=document.createElement('style');s.id='w2a-css';" +
                    "(document.head||document.documentElement).appendChild(s);}" +
                    "s.textContent=decodeURIComponent(escape(atob('$b64')));})();",
                null,
            )
        }
        if (cfg.customJs.isNotBlank()) {
            val b64 = Base64.encodeToString(cfg.customJs.toByteArray(), Base64.NO_WRAP)
            view.evaluateJavascript(
                "(function(){if(window.__w2aJs)return;window.__w2aJs=1;try{(0,eval)(decodeURIComponent(escape(atob('$b64'))));}" +
                    "catch(e){console.error('WebToApp custom JS: '+e);}})();",
                null,
            )
        }
    }

    private fun setupChrome() {
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress > 10) firstPageReady = true
                if (cfg.loader) {
                    progress.progress = newProgress
                    if (newProgress >= 100) showLoading(false)
                }
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (cfg.toolbarEnabled && cfg.toolbarTitle.isBlank() && !title.isNullOrBlank()) toolbar.title = title
            }

            override fun onShowFileChooser(
                webView: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams,
            ): Boolean {
                if (!cfg.allowFileUploads) return false
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = params.createIntent().apply {
                        if (params.mode == FileChooserParams.MODE_OPEN_MULTIPLE) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    fileChooser.launch(Intent.createChooser(intent, params.title ?: "Choose file"))
                    true
                } catch (_: ActivityNotFoundException) {
                    filePathCallback = null
                    false
                }
            }

            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                if (!cfg.permissionLocation) { callback.invoke(origin, false, false); return }
                val perms = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                if (perms.any { granted(it) }) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeo = origin to callback
                    geoPermission.launch(perms)
                }
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    val needed = androidPermsFor(request).filterNot { granted(it) }
                    if (needed.isEmpty()) grantWebPermission(request)
                    else {
                        pendingWebPermission = request
                        mediaPermission.launch(needed.toTypedArray())
                    }
                }
            }

            // window.open / target=_blank: load in the same WebView (or externally per rules)
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val temp = WebView(this@MainActivity)
                temp.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                        if (!handleUrl(request.url, true)) web.loadUrl(request.url.toString())
                        v.destroy()
                        return true
                    }
                }
                (resultMsg.obj as WebView.WebViewTransport).webView = temp
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) { callback.onCustomViewHidden(); return }
                customView = view
                customViewCallback = callback
                fullscreenContainer.addView(view)
                fullscreenContainer.isVisible = true
                WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
            }

            override fun onHideCustomView() = exitCustomView()
        }
    }

    private fun exitCustomView() {
        val v = customView ?: return
        fullscreenContainer.removeView(v)
        fullscreenContainer.isVisible = false
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        if (!cfg.fullScreenMode) WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }

    private fun androidPermsFor(request: PermissionRequest): List<String> = buildList {
        if (cfg.permissionCamera && PermissionRequest.RESOURCE_VIDEO_CAPTURE in request.resources) add(Manifest.permission.CAMERA)
        if (cfg.permissionMicrophone && PermissionRequest.RESOURCE_AUDIO_CAPTURE in request.resources) add(Manifest.permission.RECORD_AUDIO)
    }

    private fun grantWebPermission(request: PermissionRequest) {
        val allowed = request.resources.filter {
            when (it) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> cfg.permissionCamera && granted(Manifest.permission.CAMERA)
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> cfg.permissionMicrophone && granted(Manifest.permission.RECORD_AUDIO)
                PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
                else -> false
            }
        }
        if (allowed.isEmpty()) request.deny() else request.grant(allowed.toTypedArray())
    }

    // ---------------------------------------------------------------- navigation

    private fun origin(): String {
        val u = Uri.parse(cfg.url)
        return "${u.scheme}://${u.encodedAuthority}"
    }

    /** "/shop" -> https://site/shop; full URLs unchanged; anything else returned as is. */
    private fun resolve(target: String): String =
        if (target.startsWith("/")) origin() + target else target

    private fun startUrlFrom(intent: Intent?): String? {
        intent?.getStringExtra(EXTRA_URL)?.takeIf { it.startsWith("http") }?.let { return it }
        val data = intent?.data ?: return null
        val scheme = data.scheme?.lowercase() ?: return null
        if (scheme == "http" || scheme == "https") return data.toString()
        // Custom scheme: myapp://open?url=https://site/x  or  myapp://shop/item?id=1 -> https://site/shop/item?id=1
        data.getQueryParameter("url")?.takeIf { it.startsWith("http") && isInternal(hostOf(it)) }?.let { return it }
        val path = listOfNotNull(data.host, data.path?.trim('/')).filter { it.isNotBlank() }.joinToString("/")
        val q = data.encodedQuery?.let { "?$it" } ?: ""
        return origin() + "/" + path + q
    }

    private fun loadStart(intent: Intent?) {
        web.loadUrl(startUrlFrom(intent) ?: cfg.url)
    }

    private fun isInternal(host: String): Boolean {
        if (host.isBlank()) return false
        if (host == mainHost || host.endsWith(".$mainHost")) return true
        return cfg.internalHosts.any { h ->
            val clean = h.removePrefix("*.").removePrefix("www.")
            host == clean || host.endsWith(".$clean")
        }
    }

    /** true = handled outside the WebView. */
    private fun handleUrl(uri: Uri, mainFrame: Boolean): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme == "http" || scheme == "https") {
            if (!mainFrame) return false
            val internal = isInternal(hostOf(uri.toString()))
            if (!internal && cfg.externalLinksInBrowser) {
                openExternal(Intent(Intent.ACTION_VIEW, uri))
                return true
            }
            return false
        }
        if (scheme == "about" || scheme == "javascript" || scheme == "blob" || scheme == "data") return false
        if (scheme == "intent") {
            try {
                val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE); component = null; selector = null
                }
                try { startActivity(intent) } catch (_: ActivityNotFoundException) {
                    val fallback = intent.getStringExtra("browser_fallback_url")
                    if (fallback != null) web.loadUrl(fallback) else toast(getString(R.string.no_app_to_open))
                }
            } catch (_: Exception) { toast(getString(R.string.no_app_to_open)) }
            return true
        }
        // tel:, mailto:, sms:, whatsapp:, market:, geo:, upi: ...
        openExternal(Intent(Intent.ACTION_VIEW, uri))
        return true
    }

    /** Used by drawer / bottom bar / FAB / toolbar targets. */
    private fun openTarget(target: String) {
        val url = resolve(target.trim())
        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            if (!isInternal(hostOf(url)) && cfg.externalLinksInBrowser) openExternal(Intent(Intent.ACTION_VIEW, uri))
            else { showOffline(false); web.loadUrl(url) }
        } else handleUrl(uri, true)
    }

    private fun openExternal(intent: Intent) {
        try { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: ActivityNotFoundException) {
            toast(getString(R.string.no_app_to_open))
        }
    }

    private fun setupNavigation() {
        swipe.isEnabled = cfg.pullToRefresh
        swipe.setColorSchemeColors(cfg.secondaryColor, cfg.themeColor)
        swipe.setOnChildScrollUpCallback { _, _ -> web.scrollY > 0 }
        swipe.setOnRefreshListener { reload() }
        progress.progressTintList = ColorStateList.valueOf(cfg.secondaryColor)
        spinner.indeterminateTintList = ColorStateList.valueOf(cfg.secondaryColor)

        findViewById<View>(R.id.retry).apply {
            backgroundTintList = ColorStateList.valueOf(cfg.themeColor)
            setOnClickListener { reload() }
        }
        findViewById<ImageView>(R.id.offline_icon).imageTintList = ColorStateList.valueOf(cfg.themeColor)

        navBar.isVisible = cfg.navigationButtons
        if (cfg.navigationButtons) {
            navBar.setBackgroundColor(cfg.themeColor)
            val tint = contrastOn(cfg.themeColor)
            listOf(R.id.nav_back, R.id.nav_forward, R.id.nav_reload, R.id.nav_home).forEach {
                findViewById<ImageButton>(it).setColorFilter(tint)
            }
            findViewById<View>(R.id.nav_back).setOnClickListener { if (web.canGoBack()) web.goBack() }
            findViewById<View>(R.id.nav_forward).setOnClickListener { if (web.canGoForward()) web.goForward() }
            findViewById<View>(R.id.nav_reload).setOnClickListener { reload() }
            findViewById<View>(R.id.nav_home).setOnClickListener { goHome() }
        }
    }

    private fun setupOfflineTexts() {
        if (cfg.offlineTitle.isNotBlank()) findViewById<TextView>(R.id.offline_title).text = cfg.offlineTitle
        if (cfg.offlineMessage.isNotBlank()) findViewById<TextView>(R.id.offline_body).text = cfg.offlineMessage
    }

    private fun goHome() { showOffline(false); web.loadUrl(cfg.url) }

    private fun updateNavButtons() {
        if (!cfg.navigationButtons) return
        findViewById<View>(R.id.nav_back).alpha = if (web.canGoBack()) 1f else 0.4f
        findViewById<View>(R.id.nav_forward).alpha = if (web.canGoForward()) 1f else 0.4f
    }

    private fun reload() {
        web.settings.cacheMode = cacheModeNow()
        val failed = lastFailedUrl
        showOffline(false)
        if (failed != null) { lastFailedUrl = null; web.loadUrl(failed) } else web.reload()
    }

    private fun showOffline(show: Boolean) {
        offline.isVisible = show
        if (show) { swipe.isRefreshing = false; progress.isVisible = false; spinner.isVisible = false; firstPageReady = true }
    }

    private fun showNoInternetAlert() {
        if (noInternetDialog?.isShowing == true || isFinishing) return
        noInternetDialog = AlertDialog.Builder(this)
            .setTitle(R.string.no_internet_title)
            .setMessage(R.string.no_internet_message)
            .setPositiveButton(R.string.retry) { _, _ -> reload() }
            .setNeutralButton(R.string.settings) { _, _ -> openExternal(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    // ---------------------------------------------------------------- toolbar / drawer / bottom bar / FAB

    private object MenuIds {
        const val RELOAD = 1; const val SHARE_PAGE = 2; const val BROWSER = 3; const val SHARE_APP = 4
        const val RATE = 5; const val PRIVACY = 6; const val ABOUT = 7; const val EXIT = 8; const val HOME = 9
    }

    private fun setupToolbar() {
        toolbar.isVisible = cfg.toolbarEnabled
        if (!cfg.toolbarEnabled) return
        val fg = contrastOn(cfg.themeColor)
        toolbar.setBackgroundColor(cfg.themeColor)
        toolbar.title = cfg.toolbarTitle
        toolbar.setTitleTextColor(fg)
        if (cfg.drawerEnabled) {
            toolbar.navigationIcon = ContextCompat.getDrawable(this, R.drawable.w2a_ic_menu)?.mutate()?.apply { setTint(fg) }
            toolbar.navigationContentDescription = getString(R.string.menu)
            toolbar.setNavigationOnClickListener { drawer.openDrawer(GravityCompat.START) }
        }
        toolbar.overflowIcon = ContextCompat.getDrawable(this, R.drawable.w2a_ic_more)?.mutate()?.apply { setTint(fg) }
        val m = toolbar.menu
        m.add(Menu.NONE, MenuIds.RELOAD, 0, R.string.menu_reload).apply {
            icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.w2a_ic_reload)?.mutate()?.apply { setTint(fg) }
            setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_IF_ROOM)
        }
        m.add(Menu.NONE, MenuIds.HOME, 1, R.string.nav_home)
        m.add(Menu.NONE, MenuIds.SHARE_PAGE, 2, R.string.menu_share_page)
        m.add(Menu.NONE, MenuIds.BROWSER, 3, R.string.menu_open_browser)
        if (cfg.shareAppEnabled) m.add(Menu.NONE, MenuIds.SHARE_APP, 4, R.string.menu_share_app)
        if (cfg.ratingDialogEnabled) m.add(Menu.NONE, MenuIds.RATE, 5, R.string.menu_rate)
        if (cfg.privacyPolicyUrl.isNotBlank()) m.add(Menu.NONE, MenuIds.PRIVACY, 6, R.string.menu_privacy)
        m.add(Menu.NONE, MenuIds.ABOUT, 7, R.string.menu_about)
        m.add(Menu.NONE, MenuIds.EXIT, 8, R.string.menu_exit)
        toolbar.setOnMenuItemClickListener { onMenu(it.itemId); true }
    }

    private fun onMenu(id: Int) {
        when (id) {
            MenuIds.RELOAD -> reload()
            MenuIds.HOME -> goHome()
            MenuIds.SHARE_PAGE -> shareText(web.title ?: cfg.name, web.url ?: cfg.url)
            MenuIds.BROWSER -> openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(web.url ?: cfg.url)))
            MenuIds.SHARE_APP -> shareApp()
            MenuIds.RATE -> openStore()
            MenuIds.PRIVACY -> openTarget(cfg.privacyPolicyUrl)
            MenuIds.ABOUT -> showAbout()
            MenuIds.EXIT -> finish()
        }
    }

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun setupDrawer() {
        if (!cfg.drawerEnabled) { drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED); return }
        val fg = contrastOn(cfg.themeColor)
        findViewById<View>(R.id.drawer_header).setBackgroundColor(cfg.themeColor)
        findViewById<TextView>(R.id.drawer_title).apply { text = cfg.name; setTextColor(fg) }
        findViewById<TextView>(R.id.drawer_subtitle).apply {
            text = cfg.drawerHeaderSubtitle.ifBlank { hostOf(cfg.url) }
            setTextColor(ColorUtils.setAlphaComponent(fg, 200))
        }
        val list = findViewById<LinearLayout>(R.id.drawer_list)
        val onSurface = ContextCompat.getColor(this, R.color.w2a_on_surface)
        fun row(title: String, icon: Int, action: () -> Unit) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20), 0, dp(20), 0)
                minimumHeight = dp(52)
                val tv = TypedValue(); theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                setBackgroundResource(tv.resourceId)
                setOnClickListener { drawer.closeDrawer(GravityCompat.START); action() }
            }
            r.addView(ImageView(this).apply {
                setImageResource(icon); imageTintList = ColorStateList.valueOf(cfg.themeColor)
            }, LinearLayout.LayoutParams(dp(24), dp(24)))
            r.addView(TextView(this).apply {
                text = title; textSize = 15f; setTextColor(onSurface); setPadding(dp(24), 0, 0, 0)
            })
            list.addView(r, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        for (item in cfg.drawerItems) row(item.title, Icons.of(item.icon)) { openTarget(item.url) }
        list.addView(View(this).apply { setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.w2a_divider)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply { setMargins(0, dp(8), 0, dp(8)) })
        if (cfg.shareAppEnabled) row(getString(R.string.menu_share_app), R.drawable.w2a_ic_share) { shareApp() }
        if (cfg.ratingDialogEnabled) row(getString(R.string.menu_rate), R.drawable.w2a_ic_star) { openStore() }
        if (cfg.privacyPolicyUrl.isNotBlank()) row(getString(R.string.menu_privacy), R.drawable.w2a_ic_privacy) { openTarget(cfg.privacyPolicyUrl) }
        row(getString(R.string.menu_about), R.drawable.w2a_ic_info) { showAbout() }
        row(getString(R.string.menu_exit), R.drawable.w2a_ic_exit) { finish() }
    }

    private fun setupBottomBar() {
        if (!cfg.bottomBarEnabled || cfg.bottomBarItems.size < 2) return
        bottomBar.isVisible = true
        for (item in cfg.bottomBarItems) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val tv = TypedValue(); theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
                setBackgroundResource(tv.resourceId)
                setOnClickListener { selectBottom(item); openTarget(item.url) }
                contentDescription = item.title
            }
            cell.addView(ImageView(this).apply { setImageResource(Icons.of(item.icon)) }, LinearLayout.LayoutParams(dp(24), dp(24)))
            cell.addView(TextView(this).apply { text = item.title; textSize = 11f; gravity = Gravity.CENTER; maxLines = 1 })
            bottomBar.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            bottomViews += item to cell
        }
        selectBottom(cfg.bottomBarItems.first())
    }

    private fun selectBottom(selected: NavItem) {
        val off = ContextCompat.getColor(this, R.color.w2a_on_surface_muted)
        val on = if (isNight() && ColorUtils.calculateLuminance(cfg.themeColor) < 0.15) cfg.secondaryColor else cfg.themeColor
        for ((item, cell) in bottomViews) {
            val c = if (item == selected) on else off
            (cell.getChildAt(0) as ImageView).imageTintList = ColorStateList.valueOf(c)
            (cell.getChildAt(1) as TextView).setTextColor(c)
        }
    }

    private fun updateBottomSelection(url: String) {
        if (bottomViews.isEmpty()) return
        val clean = url.substringBefore('#').trimEnd('/')
        val match = bottomViews.map { it.first }
            .filter { resolve(it.url).startsWith("http") }
            .sortedByDescending { resolve(it.url).length }
            .firstOrNull { val t = resolve(it.url).trimEnd('/'); clean == t || (t != origin() && clean.startsWith("$t/")) }
            ?: bottomViews.firstOrNull { resolve(it.first.url).trimEnd('/') == origin() && clean == origin() }?.first
        if (match != null) selectBottom(match)
    }

    private fun setupFab() {
        if (!cfg.fabEnabled) return
        val fab = findViewById<ImageButton>(R.id.fab)
        fab.isVisible = true
        fab.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(cfg.fabColor) }
        fab.setImageResource(Icons.of(cfg.fabIcon))
        fab.imageTintList = ColorStateList.valueOf(contrastOn(cfg.fabColor))
        fab.setOnClickListener { fabAction() }
    }

    private fun fabAction() {
        val v = cfg.fabValue.trim()
        when (cfg.fabAction) {
            "whatsapp" -> openExternal(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${v.filter { it.isDigit() }}")))
            "call" -> openExternal(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$v")))
            "sms" -> openExternal(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$v")))
            "email" -> openExternal(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$v")))
            "url" -> openTarget(v)
            "reload" -> reload()
            "home" -> goHome()
            "scrollTop" -> web.evaluateJavascript("window.scrollTo({top:0,behavior:'smooth'})", null)
            else -> shareText(web.title ?: cfg.name, web.url ?: cfg.url)
        }
    }

    // ---------------------------------------------------------------- dialogs

    private fun shareText(subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, text)
        }
        openExternal(Intent.createChooser(send, getString(R.string.share_via)))
    }

    private fun storeUrl() = "https://play.google.com/store/apps/details?id=$packageName"

    private fun shareApp() =
        shareText(cfg.name, cfg.shareText.ifBlank { getString(R.string.share_app_text, cfg.name, storeUrl()) })

    private fun openStore() {
        prefs.edit().putBoolean("rated", true).apply()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl())))
        }
    }

    private fun showAbout() {
        AlertDialog.Builder(this)
            .setTitle(cfg.name)
            .setIcon(R.mipmap.ic_launcher)
            .setMessage(getString(R.string.about_message, cfg.versionName, cfg.description.ifBlank { hostOf(cfg.url) }, cfg.url))
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun maybeAskForRating() {
        if (!cfg.ratingDialogEnabled || isFinishing) return
        if (prefs.getBoolean("rated", false) || prefs.getBoolean("rate_never", false)) return
        if (prefs.getInt("launches", 0) - prefs.getInt("rate_base", 0) < cfg.ratingAfterLaunches) return
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.rate_title, cfg.name))
            .setMessage(R.string.rate_message)
            .setPositiveButton(R.string.rate_now) { _, _ -> openStore() }
            .setNeutralButton(R.string.rate_later) { _, _ -> prefs.edit().putInt("rate_base", prefs.getInt("launches", 0)).apply() }
            .setNegativeButton(R.string.rate_never) { _, _ -> prefs.edit().putBoolean("rate_never", true).apply() }
            .show()
    }

    /** First-launch privacy consent (blocks the app until accepted), then continues. */
    private fun runAfterConsent(next: () -> Unit) {
        if (!cfg.privacyConsentOnFirstLaunch || cfg.privacyPolicyUrl.isBlank() || prefs.getBoolean("privacy_ok", false)) { next(); return }
        val d = AlertDialog.Builder(this)
            .setTitle(R.string.privacy_title)
            .setMessage(getString(R.string.privacy_message, cfg.name))
            .setCancelable(false)
            .setPositiveButton(R.string.privacy_accept) { _, _ -> prefs.edit().putBoolean("privacy_ok", true).apply(); next() }
            .setNegativeButton(R.string.privacy_decline) { _, _ -> finish() }
            .setNeutralButton(R.string.privacy_read, null)
            .create()
        d.setOnShowListener {
            d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(cfg.privacyPolicyUrl)))
            }
        }
        d.show()
    }

    private fun confirmExit() {
        val container = FrameLayout(this)
        val d = AlertDialog.Builder(this)
            .setTitle(cfg.exitDialogTitle.ifBlank { getString(R.string.exit_title, cfg.name) })
            .setMessage(cfg.exitDialogMessage.ifBlank { getString(R.string.exit_message) })
            .setView(container)
            .setPositiveButton(R.string.exit_yes) { _, _ -> finish() }
            .setNegativeButton(R.string.cancel, null)
            .apply { if (cfg.ratingDialogEnabled && !prefs.getBoolean("rated", false)) setNeutralButton(R.string.menu_rate) { _, _ -> openStore() } }
            .create()
        d.show()
        Ads.loadNative(this) { v -> if (v != null && d.isShowing) container.addView(v) }
    }

    // ---------------------------------------------------------------- ads

    private fun startAds() {
        if (!cfg.ads.enabled || !Ads.AVAILABLE) return
        Ads.init(this, cfg.ads) {
            Ads.attachBanner(this, findViewById(R.id.banner_container))
            maybeShowAppOpen()
        }
    }

    private fun maybeShowAppOpen() {
        if (appOpenShown || !splashDone || !cfg.ads.enabled || cfg.ads.appOpenAdId.isBlank()) return
        appOpenShown = true
        Ads.showAppOpen(this)
    }

    // ---------------------------------------------------------------- back

    private fun setupBack() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    drawer.isDrawerOpen(GravityCompat.START) -> drawer.closeDrawer(GravityCompat.START)
                    customView != null -> exitCustomView()
                    offline.isVisible && web.canGoBack() -> { showOffline(false); lastFailedUrl = null; web.goBack() }
                    web.canGoBack() -> web.goBack()
                    cfg.exitConfirmation -> confirmExit()
                    !cfg.doubleBackToExit -> finish()
                    System.currentTimeMillis() - lastBackPress < 2000 -> finish()
                    else -> { lastBackPress = System.currentTimeMillis(); toast(getString(R.string.press_back_again)) }
                }
            }
        })
    }

    // ---------------------------------------------------------------- downloads

    private fun download(url: String, userAgent: String, contentDisposition: String?, mimeType: String?) {
        if (!url.startsWith("http")) { toast(getString(R.string.download_unsupported)); return }
        val action = {
            val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                addRequestHeader("User-Agent", userAgent)
                setTitle(name)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            }
            try {
                myDownloads += (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                toast(getString(R.string.download_started, name))
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.download_unsupported))
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !granted(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            pendingDownload = action
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else action()
    }

    /** Offer to open or share a finished download. */
    private fun onDownloadFinished(id: Long) {
        val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
        val uri = dm.getUriForDownloadedFile(id) ?: return
        val mime = dm.getMimeTypeForDownloadedFile(id) ?: "*/*"
        var name = uri.lastPathSegment ?: ""
        dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(DownloadManager.COLUMN_TITLE)
                if (i >= 0) name = c.getString(i) ?: name
            }
        }
        if (isFinishing) return
        AlertDialog.Builder(this)
            .setTitle(R.string.download_done)
            .setMessage(getString(R.string.download_done_body, name))
            .setPositiveButton(R.string.open) { _, _ ->
                openExternal(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            }
            .setNeutralButton(R.string.share) { _, _ ->
                val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                openExternal(Intent.createChooser(send, getString(R.string.share_via)))
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    // ---------------------------------------------------------------- notifications / bridges

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun postNotification(title: String?, body: String?) {
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) return
        val open = packageManager.getLaunchIntentForPackage(packageName)
        val pi = android.app.PendingIntent.getActivity(
            this, 0, open, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(this, Notifications.WEB)
            .setSmallIcon(R.drawable.w2a_ic_bell)
            .setContentTitle(title?.take(100) ?: cfg.name)
            .setContentText(body?.take(500) ?: "")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body?.take(500) ?: ""))
            .setColor(cfg.themeColor)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % 100000).toInt(), n)
        } catch (_: SecurityException) { }
    }

    private fun trusted() = isInternal(currentHost)

    /** Legacy bridge behind the Web Notification API shim. */
    inner class NativeBridge {
        @JavascriptInterface
        fun notify(title: String?, body: String?) { if (trusted()) postNotification(title, body) }

        @JavascriptInterface
        fun permission(): String =
            if (Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS)) "granted" else "default"
    }

    /** window.WebToApp — only answers the app's own website (and listed internal hosts). */
    inner class AppBridge {
        @JavascriptInterface
        fun getAppInfo(): String {
            if (!trusted()) return "{}"
            return JSONObject()
                .put("name", cfg.name).put("packageName", packageName).put("versionName", cfg.versionName)
                .put("platform", "android").put("sdkInt", Build.VERSION.SDK_INT)
                .put("darkMode", isNight()).put("ads", cfg.ads.enabled && Ads.AVAILABLE).put("push", cfg.pushEnabled && Push.AVAILABLE)
                .toString()
        }

        @JavascriptInterface
        fun share(text: String?, url: String?) {
            if (trusted()) runOnUiThread { shareText(cfg.name, listOfNotNull(text, url).filter { it.isNotBlank() }.joinToString(" ")) }
        }

        @JavascriptInterface
        fun toast(msg: String?) { if (trusted() && !msg.isNullOrBlank()) runOnUiThread { this@MainActivity.toast(msg.take(200)) } }

        @JavascriptInterface
        fun vibrate(ms: Int) {
            if (!trusted()) return
            val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
            val d = ms.coerceIn(1, 2000).toLong()
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(d, VibrationEffect.DEFAULT_AMPLITUDE))
            else @Suppress("DEPRECATION") v.vibrate(d)
        }

        @JavascriptInterface
        fun openExternal(url: String?) {
            if (trusted() && url != null && url.startsWith("http")) runOnUiThread { this@MainActivity.openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }

        @JavascriptInterface
        fun notify(title: String?, body: String?) { if (trusted()) postNotification(title, body) }

        @JavascriptInterface
        fun requestNotificationPermission() { if (trusted()) runOnUiThread { askNotificationPermission() } }

        @JavascriptInterface
        fun getPushToken(): String = if (trusted() && Push.AVAILABLE) Push.token(this@MainActivity) else ""

        @JavascriptInterface
        fun showRewardedAd() {
            if (!trusted()) return
            runOnUiThread {
                Ads.showRewarded(this@MainActivity,
                    { amount, type -> web.evaluateJavascript("window.onWebToAppReward&&window.onWebToAppReward($amount,${JSONObject.quote(type)})", null) },
                    { err -> web.evaluateJavascript("window.onWebToAppRewardFailed&&window.onWebToAppRewardFailed(${JSONObject.quote(err)})", null) })
            }
        }

        @JavascriptInterface
        fun exitApp() { if (trusted()) runOnUiThread { finish() } }
    }

    // ---------------------------------------------------------------- helpers

    private fun granted(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun isOnline(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun hostOf(url: String): String =
        Uri.parse(url).host?.lowercase()?.removePrefix("www.") ?: ""

    companion object {
        const val EXTRA_URL = "w2a_url"

        /** Maps the standard Web Notification API onto the native bridge when WebView lacks it. */
        private const val NOTIFICATION_SHIM = """
            (function(){
              if (!window.WebToAppNative || window.__w2aNotif) return;
              window.__w2aNotif = true;
              function N(title, opts){ WebToAppNative.notify(String(title), opts && opts.body ? String(opts.body) : ''); }
              Object.defineProperty(N, 'permission', { get: function(){ return WebToAppNative.permission(); } });
              N.requestPermission = function(cb){ var p = WebToAppNative.permission(); if (cb) cb(p); return Promise.resolve(p); };
              window.Notification = N;
            })();
        """
    }
}
