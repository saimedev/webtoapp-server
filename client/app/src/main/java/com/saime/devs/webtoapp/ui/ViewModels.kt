package com.saime.devs.webtoapp.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.saime.devs.webtoapp.WebToAppApplication
import com.saime.devs.webtoapp.data.ApiException
import com.saime.devs.webtoapp.data.AppDto
import com.saime.devs.webtoapp.data.AppForm
import com.saime.devs.webtoapp.data.BuildDto
import com.saime.devs.webtoapp.data.Extras
import com.saime.devs.webtoapp.data.Health
import com.saime.devs.webtoapp.data.Me
import com.saime.devs.webtoapp.data.Repository
import com.saime.devs.webtoapp.data.SettingsStore
import com.saime.devs.webtoapp.data.SiteInfo
import com.saime.devs.webtoapp.data.TemplateDto
import com.saime.devs.webtoapp.util.Validation
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

// ------------------------------------------------------------------ Home + Projects

data class MainState(
    val loading: Boolean = true,
    val apps: List<AppDto> = emptyList(),
    val templates: List<TemplateDto> = emptyList(),
    val serverOk: Boolean? = null,
    val query: String = "",
    val error: String? = null,
    val message: String? = null,
)

class MainViewModel(private val app: WebToAppApplication) : ViewModel() {
    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()
    private var poll: Job? = null

    init { refresh() }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            try {
                val apps = app.repository.apps()
                _state.update { it.copy(loading = false, apps = apps, serverOk = true, error = null) }
                if (_state.value.templates.isEmpty()) loadTemplates()
                schedulePoll(apps.any { it.latestBuild?.isActive == true })
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, serverOk = false, error = e.message) }
            }
        }
    }

    private suspend fun loadTemplates() {
        try { _state.update { it.copy(templates = app.repository.templates()) } } catch (_: Exception) { /* older server */ }
    }

    private fun schedulePoll(needed: Boolean) {
        poll?.cancel()
        if (!needed) return
        poll = viewModelScope.launch { delay(4000); refresh(silent = true) }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }

    fun filtered(s: MainState): List<AppDto> {
        val q = s.query.trim().lowercase()
        if (q.isEmpty()) return s.apps
        return s.apps.filter { a -> listOf(a.name, a.websiteUrl, a.packageName).any { it.lowercase().contains(q) } }
    }

    private fun act(block: suspend () -> String?) {
        viewModelScope.launch {
            try {
                val msg = block(); _state.update { it.copy(message = msg) }; refresh(silent = true)
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message) }
            }
        }
    }

    fun delete(id: String) = act { app.repository.deleteApp(id); null }
    fun duplicate(id: String) = act { "Created \"${app.repository.duplicate(id).name}\"" }
    fun rebuild(id: String) = act {
        try { app.repository.startBuild(id); "Build queued" } catch (e: ApiException) { if (e.code == 409) "A build is already running" else throw e }
    }
    fun clearMessage() = _state.update { it.copy(message = null) }

    /** Quick download from the list (progress shows in the system notification). */
    fun download(a: AppDto, kind: String) {
        val b = a.latestBuild ?: return
        val url = (if (kind == "apk") b.apkDownloadUrl else b.aabDownloadUrl) ?: return
        val name = "${a.name.replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifEmpty { "app" }}-${b.versionName}.$kind"
        val mime = if (kind == "apk") "application/vnd.android.package-archive" else "application/octet-stream"
        try {
            app.downloader.enqueue(app.repository.absolute(url), name, mime, app.repository.currentAuth())
            _state.update { it.copy(message = "Downloading $name to Downloads/WebToApp") }
        } catch (e: Exception) {
            _state.update { it.copy(message = e.message) }
        }
    }
}

// ------------------------------------------------------------------ Create / edit wizard

const val WIZARD_STEPS = 5

data class WizardState(
    val step: Int = 0,
    val form: AppForm = AppForm(),
    val iconUri: Uri? = null,
    val splashUri: Uri? = null,
    val googleServicesUri: Uri? = null,
    val googleServicesName: String? = null,
    val existingIconUrl: String? = null,
    val existingSplashUrl: String? = null,
    val hasGoogleServices: Boolean = false,
    val site: SiteInfo? = null,
    val checking: Boolean = false,
    val fetchingIcon: Boolean = false,
    val packageTouched: Boolean = false,
    val nameTouched: Boolean = false,
    val splashSameAsTheme: Boolean = true,
    val errors: Map<String, String> = emptyMap(),
    val saving: Boolean = false,
    val loading: Boolean = false,
    val message: String? = null,
    val done: String? = null, // appId
    val templates: List<TemplateDto> = emptyList(),
)

class WizardViewModel(
    private val app: WebToAppApplication,
    private val appId: String?,
    initialUrl: String?,
    private val templateId: String?,
) : ViewModel() {
    private val gson = Gson()
    private val _state = MutableStateFlow(WizardState(loading = appId != null))
    val state: StateFlow<WizardState> = _state.asStateFlow()
    val isEdit get() = appId != null

    init {
        if (appId != null) viewModelScope.launch {
            try {
                val a = app.repository.app(appId)
                _state.update {
                    it.copy(
                        loading = false, form = AppForm.from(a), existingIconUrl = if (a.hasCustomIcon) a.iconUrl else null,
                        existingSplashUrl = if (a.hasSplashImage) a.splashImageUrl else null, hasGoogleServices = a.hasGoogleServices,
                        packageTouched = true, nameTouched = true, splashSameAsTheme = a.splashColor == a.themeColor,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, message = e.message) }
            }
        } else {
            if (!initialUrl.isNullOrBlank()) { setUrl(initialUrl); checkSite(autoApply = true) }
            viewModelScope.launch {
                try {
                    val all = app.repository.templates()
                    _state.update { it.copy(templates = all) }
                    if (templateId != null) all.firstOrNull { it.id == templateId }?.let(::applyTemplate)
                } catch (_: Exception) { }
            }
        }
    }

    // --- form editing
    fun update(f: (AppForm) -> AppForm) = _state.update { s ->
        var form = f(s.form)
        if (s.splashSameAsTheme) form = form.copy(splashColor = form.themeColor)
        s.copy(form = form, errors = emptyMap())
    }
    fun extras(f: (Extras) -> Extras) = update { it.copy(extras = f(it.extras)) }

    fun setUrl(url: String) = _state.update { s ->
        var form = s.form.copy(websiteUrl = url)
        if (!s.nameTouched) form = form.copy(name = Validation.suggestName(url))
        if (!s.packageTouched && !isEdit) form = form.copy(packageName = Validation.suggestPackage(form.name, url))
        s.copy(form = form, errors = emptyMap(), site = null)
    }

    fun setName(name: String) = _state.update { s ->
        var form = s.form.copy(name = name)
        if (!s.packageTouched && !isEdit) form = form.copy(packageName = Validation.suggestPackage(name, form.websiteUrl))
        s.copy(form = form, nameTouched = true, errors = emptyMap())
    }

    fun setPackage(p: String) = _state.update { it.copy(form = it.form.copy(packageName = p), packageTouched = true, errors = emptyMap()) }
    fun setIcon(uri: Uri?) = _state.update { it.copy(iconUri = uri) }
    fun setSplash(uri: Uri?) = _state.update { it.copy(splashUri = uri) }
    fun setGoogleServices(uri: Uri?, name: String?) = _state.update { it.copy(googleServicesUri = uri, googleServicesName = name, errors = emptyMap()) }
    fun setSplashSame(same: Boolean) = _state.update {
        it.copy(splashSameAsTheme = same, form = if (same) it.form.copy(splashColor = it.form.themeColor) else it.form)
    }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun removeSplash() {
        val id = appId
        if (_state.value.splashUri != null || id == null || _state.value.existingSplashUrl == null) { setSplash(null); return }
        viewModelScope.launch {
            try { app.repository.deleteSplash(id); _state.update { it.copy(existingSplashUrl = null) } }
            catch (e: Exception) { _state.update { it.copy(message = e.message) } }
        }
    }

    fun removeGoogleServices() {
        val id = appId
        if (_state.value.googleServicesUri != null || id == null || !_state.value.hasGoogleServices) { setGoogleServices(null, null); return }
        viewModelScope.launch {
            try { app.repository.deleteGoogleServices(id); _state.update { it.copy(hasGoogleServices = false) } }
            catch (e: Exception) { _state.update { it.copy(message = e.message) } }
        }
    }

    fun applyTemplate(t: TemplateDto) = _state.update { s ->
        val tree = gson.toJsonTree(s.form.extras).asJsonObject
        t.extras?.forEach { (k, v) -> tree.add(k, gson.toJsonTree(v)) }
        t.category?.let { tree.addProperty("category", it) }
        t.secondaryColor?.let { tree.addProperty("secondaryColor", it) }
        val extras = gson.fromJson(tree, Extras::class.java).sane()
        val a = t.app.orEmpty()
        fun b(key: String, cur: Boolean) = (a[key] as? Boolean) ?: cur
        var form = s.form.copy(
            extras = extras,
            themeColor = t.themeColor ?: s.form.themeColor,
            pullToRefresh = b("pullToRefresh", s.form.pullToRefresh), loader = b("loader", s.form.loader),
            fullScreenMode = b("fullScreenMode", s.form.fullScreenMode), navigationButtons = b("navigationButtons", s.form.navigationButtons),
            externalLinksInBrowser = b("externalLinksInBrowser", s.form.externalLinksInBrowser),
            notificationsEnabled = b("notificationsEnabled", s.form.notificationsEnabled),
            orientation = (a["orientation"] as? String) ?: s.form.orientation,
        )
        if (s.splashSameAsTheme) form = form.copy(splashColor = form.themeColor)
        s.copy(form = form, message = "Template \"${t.title}\" applied")
    }

    // --- website check / auto-fill
    fun checkSite(autoApply: Boolean = false) {
        val url = _state.value.form.websiteUrl.trim()
        if (!Validation.isValidUrl(url)) { _state.update { it.copy(errors = mapOf("websiteUrl" to "Enter a full link like https://mysite.com")) }; return }
        _state.update { it.copy(checking = true, site = null) }
        viewModelScope.launch {
            try {
                val info = app.repository.siteInfo(url)
                _state.update { it.copy(checking = false, site = info) }
                if (autoApply && info.reachable) applySite(fetchIcon = true)
            } catch (e: Exception) {
                _state.update { it.copy(checking = false, message = e.message) }
            }
        }
    }

    fun applySite(fetchIcon: Boolean = true) {
        val info = _state.value.site ?: return
        _state.update { s ->
            val name = (info.siteName ?: info.title)?.trim()?.take(50)?.takeIf { it.length >= 2 }
            var form = s.form
            if (name != null && !(isEdit && s.nameTouched)) form = form.copy(name = name)
            if (!info.themeColor.isNullOrBlank() && Validation.isValidColor(info.themeColor)) form = form.copy(themeColor = info.themeColor.uppercase())
            if (!info.description.isNullOrBlank() && form.extras.description.isBlank()) form = form.copy(extras = form.extras.copy(description = info.description.take(500)))
            if (!s.packageTouched && !isEdit) form = form.copy(packageName = Validation.suggestPackage(form.name, form.websiteUrl))
            if (s.splashSameAsTheme) form = form.copy(splashColor = form.themeColor)
            s.copy(form = form, nameTouched = s.nameTouched || name != null)
        }
        if (fetchIcon && _state.value.iconUri == null && _state.value.existingIconUrl == null) fetchIcon()
    }

    fun fetchIcon() {
        val url = _state.value.form.websiteUrl.trim()
        if (!Validation.isValidUrl(url)) return
        _state.update { it.copy(fetchingIcon = true) }
        viewModelScope.launch {
            try {
                val f = File(app.cacheDir, "site-icon-${System.currentTimeMillis()}.png")
                if (app.repository.fetchSiteIcon(url, f)) _state.update { it.copy(iconUri = Uri.fromFile(f), fetchingIcon = false) }
                else _state.update { it.copy(fetchingIcon = false, message = "No usable icon found on that website") }
            } catch (e: Exception) {
                _state.update { it.copy(fetchingIcon = false, message = e.message) }
            }
        }
    }

    // --- steps
    fun goTo(step: Int) = _state.update { it.copy(step = step.coerceIn(0, WIZARD_STEPS - 1)) }

    fun next() {
        val s = _state.value
        val errs = stepErrors(s, s.step)
        if (errs.isNotEmpty()) { _state.update { it.copy(errors = errs, message = errs.values.first()) }; return }
        goTo(s.step + 1)
    }

    fun back(): Boolean {
        val s = _state.value
        if (s.step == 0) return false
        goTo(s.step - 1); return true
    }

    private fun stepErrors(s: WizardState, step: Int): Map<String, String> = when (step) {
        0 -> buildMap { if (!Validation.isValidUrl(s.form.websiteUrl)) put("websiteUrl", "Enter a full link like https://mysite.com") }
        1 -> buildMap {
            val f = s.form
            if (f.name.trim().length < 2) put("name", "Enter an app name (2–50 characters)")
            else if (f.name.length > 50) put("name", "At most 50 characters")
            if (!isEdit && f.packageName.isNotBlank() && !Validation.isValidPackage(f.packageName)) put("packageName", "Use a form like com.mysite.app")
            val vc = f.versionCode.toIntOrNull()
            if (vc == null || vc < 1) put("versionCode", "Whole number ≥ 1")
            if (f.versionName.isBlank()) put("versionName", "e.g. 1.0.0")
        }
        2 -> buildMap {
            val f = s.form
            if (!Validation.isValidColor(f.themeColor)) put("themeColor", "Pick a colour")
            for ((k, v) in listOf("secondaryColor" to f.extras.secondaryColor, "statusBarColor" to f.extras.statusBarColor, "fabColor" to f.extras.fabColor)) {
                if (v.isNotBlank() && !Validation.isValidColor(v)) put("extras.$k", "Invalid colour")
            }
        }
        3 -> Validation.extrasErrors(s.form.extras, s.googleServicesUri != null || s.hasGoogleServices)
        else -> emptyMap()
    }

    private fun stepForField(key: String): Int = when {
        key == "websiteUrl" -> 0
        key in setOf("name", "packageName", "versionName", "versionCode", "orientation") || key == "extras.category" || key == "extras.description" -> 1
        key in setOf("themeColor", "splashColor", "icon", "splashImage") || key.startsWith("extras.secondaryColor") ||
            key.startsWith("extras.statusBarColor") || key.startsWith("extras.darkMode") || key.startsWith("extras.splash") || key.startsWith("extras.loader") -> 2
        else -> 3
    }

    /** Save (and optionally queue a build). */
    fun save(build: Boolean) {
        val s = _state.value
        for (step in 0 until WIZARD_STEPS - 1) {
            val errs = stepErrors(s, step)
            if (errs.isNotEmpty()) { _state.update { it.copy(errors = errs, step = step, message = errs.values.first()) }; return }
        }
        _state.update { it.copy(saving = true, message = null) }
        viewModelScope.launch {
            try {
                val files = Repository.Uploads(s.iconUri, s.splashUri, s.googleServicesUri)
                val saved = if (appId == null) app.repository.createApp(s.form, files) else app.repository.updateApp(appId, s.form, files)
                if (build) {
                    try { app.repository.startBuild(saved.id) } catch (e: ApiException) { if (e.code != 409) throw e }
                }
                _state.update { it.copy(saving = false, done = saved.id) }
            } catch (e: ApiException) {
                val step = e.fieldErrors.keys.firstOrNull()?.let(::stepForField) ?: _state.value.step
                _state.update { it.copy(saving = false, errors = e.fieldErrors, message = e.message, step = step) }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, message = e.message) }
            }
        }
    }
}

// ------------------------------------------------------------------ Build / details

data class DownloadState(val progress: Float? = null, val uri: Uri? = null, val failed: Boolean = false)

data class BuildState(
    val app: AppDto? = null,
    val build: BuildDto? = null,
    val history: List<BuildDto> = emptyList(),
    val error: String? = null,
    val starting: Boolean = false,
    val deleted: Boolean = false,
    val duplicatedId: String? = null,
    val downloads: Map<String, DownloadState> = emptyMap(), // "apk" | "aab" | "keystore"
)

class BuildViewModel(private val app: WebToAppApplication, private val appId: String) : ViewModel() {
    private val _state = MutableStateFlow(BuildState())
    val state: StateFlow<BuildState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive && !_state.value.deleted) {
                val active = refreshOnce()
                delay(if (active) 2000 else 15000)
            }
        }
    }

    private suspend fun refreshOnce(): Boolean = try {
        val a = app.repository.app(appId)
        val latest = a.latestBuild?.let { app.repository.build(it.id) }
        val history = app.repository.builds(appId)
        _state.update { it.copy(app = a, build = latest, history = history, error = null) }
        latest?.isActive == true
    } catch (e: Exception) {
        _state.update { it.copy(error = e.message) }
        true
    }

    fun rebuild() {
        _state.update { it.copy(starting = true) }
        viewModelScope.launch {
            try {
                app.repository.startBuild(appId)
                _state.update { it.copy(downloads = emptyMap()) }
                refreshOnce()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _state.update { it.copy(starting = false) }
            }
        }
    }

    fun delete() = viewModelScope.launch {
        try { app.repository.deleteApp(appId); _state.update { it.copy(deleted = true) } }
        catch (e: Exception) { _state.update { it.copy(error = e.message) } }
    }

    fun duplicate() = viewModelScope.launch {
        try { val d = app.repository.duplicate(appId); _state.update { it.copy(duplicatedId = d.id) } }
        catch (e: Exception) { _state.update { it.copy(error = e.message) } }
    }

    fun consumeDuplicate() = _state.update { it.copy(duplicatedId = null) }

    fun download(kind: String) {
        val s = _state.value
        val a = s.app ?: return
        val b = s.build
        val (url, name, mime) = when (kind) {
            "apk" -> Triple(b?.apkDownloadUrl, "${slug(a.name)}-${b?.versionName}.apk", "application/vnd.android.package-archive")
            "aab" -> Triple(b?.aabDownloadUrl, "${slug(a.name)}-${b?.versionName}.aab", "application/octet-stream")
            else -> Triple(a.keystoreUrl, "${slug(a.name)}-keystore.zip", "application/zip")
        }
        url ?: return
        val id = try {
            app.downloader.enqueue(app.repository.absolute(url), name, mime, app.repository.currentAuth())
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message) }; return
        }
        setDl(kind, DownloadState(progress = 0f))
        viewModelScope.launch {
            val uri = app.downloader.await(id) { p -> setDl(kind, DownloadState(progress = p)) }
            setDl(kind, if (uri != null) DownloadState(progress = 1f, uri = uri) else DownloadState(failed = true))
        }
    }

    fun install() {
        val uri = _state.value.downloads["apk"]?.uri ?: return
        if (!app.downloader.canInstall()) { app.downloader.openInstallPermissionSettings(); return }
        try { app.downloader.install(uri) } catch (e: Exception) { _state.update { it.copy(error = e.message) } }
    }

    fun share(kind: String) {
        val uri = _state.value.downloads[kind]?.uri ?: return
        val mime = if (kind == "apk") "application/vnd.android.package-archive" else "application/octet-stream"
        try { app.downloader.share(uri, mime) } catch (e: Exception) { _state.update { it.copy(error = e.message) } }
    }

    fun openDownloads() = app.downloader.openDownloads()

    private fun setDl(kind: String, d: DownloadState) = _state.update { it.copy(downloads = it.downloads + (kind to d)) }
    private fun slug(s: String) = s.replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifEmpty { "app" }
}

// ------------------------------------------------------------------ Profile

data class ProfileState(val me: Me? = null, val name: String = "", val saving: Boolean = false, val message: String? = null, val error: String? = null)

class ProfileViewModel(private val app: WebToAppApplication) : ViewModel() {
    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        try { val me = app.repository.me(); _state.update { it.copy(me = me, name = me.displayName ?: "", error = null) } }
        catch (e: Exception) { _state.update { it.copy(error = e.message) } }
    }

    fun setName(n: String) = _state.update { it.copy(name = n.take(40)) }

    fun saveName() {
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try { val me = app.repository.updateMe(_state.value.name.trim()); _state.update { it.copy(me = me, saving = false, message = "Saved") } }
            catch (e: Exception) { _state.update { it.copy(saving = false, message = e.message) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}

// ------------------------------------------------------------------ Server settings

data class SettingsState(
    val serverUrl: String = "",
    val apiKey: String = "",
    val registrationSecret: String = "",
    val testing: Boolean = false,
    val health: Health? = null,
    val error: String? = null,
    val saved: Boolean = false,
)

class SettingsViewModel(private val app: WebToAppApplication) : ViewModel() {
    private val store = app.settings
    private val _state = MutableStateFlow(
        SettingsState(serverUrl = store.serverUrl, apiKey = store.apiKey, registrationSecret = store.registrationSecret),
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun edit(f: (SettingsState) -> SettingsState) = _state.update { f(it).copy(saved = false, health = null, error = null) }

    fun save() {
        val s = _state.value
        store.serverUrl = s.serverUrl.ifBlank { SettingsStore.DEFAULT_SERVER }
        store.apiKey = s.apiKey
        store.registrationSecret = s.registrationSecret
        _state.update { it.copy(serverUrl = store.serverUrl, saved = true) }
    }

    fun test() {
        save()
        _state.update { it.copy(testing = true, error = null, health = null) }
        viewModelScope.launch {
            try {
                val h = app.repository.health()
                app.repository.apps() // also checks auth / registers this device
                _state.update { it.copy(testing = false, health = h) }
            } catch (e: Exception) {
                _state.update { it.copy(testing = false, error = e.message) }
            }
        }
    }

    /** Re-read the stored values (after the Advanced screen changed them). */
    fun reload() = _state.update { it.copy(serverUrl = store.serverUrl, apiKey = store.apiKey, registrationSecret = store.registrationSecret) }

    fun resetToken() {
        store.setToken(store.serverUrl, null)
        _state.update { it.copy(error = null, health = null, saved = true) }
    }
}
