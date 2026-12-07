package com.saime.devs.webtoapp.data

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val fieldErrors: Map<String, String> = emptyMap(), val code: Int = 0) : Exception(message)

/** Talks to the build server. Rebuilds Retrofit when the server URL changes. */
class Repository(private val settings: SettingsStore, private val resolver: ContentResolver) {
    private val gson = Gson()
    @Volatile private var cached: Pair<String, WebToAppApi>? = null

    /** Adds the Authorization header (admin key or device token). */
    private val authInterceptor = Interceptor { chain ->
        val req = chain.request()
        val token = currentAuth()
        val out = if (token != null && !req.url.encodedPath.endsWith("/auth/device")) {
            req.newBuilder().header("Authorization", "Bearer $token").build()
        } else req
        chain.proceed(out)
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .build()

    fun currentAuth(): String? = settings.apiKey.ifBlank { null } ?: settings.tokenFor(settings.serverUrl)

    private fun api(): WebToAppApi {
        val url = settings.serverUrl
        cached?.let { if (it.first == url) return it.second }
        val api = Retrofit.Builder()
            .baseUrl("$url/")
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(WebToAppApi::class.java)
        cached = url to api
        return api
    }

    private suspend fun ensureAuth() {
        if (settings.apiKey.isNotBlank() || settings.tokenFor(settings.serverUrl) != null) return
        val label = "${Build.MANUFACTURER} ${Build.MODEL}".take(80)
        val tok = api().registerDevice(DeviceRequest(settings.deviceId, label, settings.registrationSecret.ifBlank { null }))
        settings.setToken(settings.serverUrl, tok.token)
    }

    /** Runs a call with auth; re-registers once if the device token was rejected (e.g. server DB reset). */
    private suspend fun <T> call(block: suspend (WebToAppApi) -> T): T {
        try {
            ensureAuth()
            return try {
                block(api())
            } catch (e: HttpException) {
                if (e.code() == 401 && settings.apiKey.isBlank()) {
                    settings.setToken(settings.serverUrl, null)
                    ensureAuth()
                    block(api())
                } else throw e
            }
        } catch (e: HttpException) {
            throw toApiException(e)
        } catch (e: IOException) {
            throw ApiException("Can't reach the server at ${settings.serverUrl}. Check Settings and that the PC is on the same Wi-Fi. (${e.message})")
        }
    }

    private fun toApiException(e: HttpException): ApiException {
        val body = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
        val err = try { gson.fromJson(body, ApiError::class.java) } catch (_: Exception) { null }
        return ApiException(err?.message ?: "Server error ${e.code()}", err?.details ?: emptyMap(), e.code())
    }

    suspend fun health(): Health = try { api().health() } catch (e: HttpException) { throw toApiException(e) } catch (e: IOException) {
        throw ApiException("Can't reach ${settings.serverUrl}: ${e.message}")
    }

    suspend fun apps(q: String? = null): List<AppDto> = call { it.apps(q = q?.ifBlank { null }).items }
    suspend fun me(): Me = call { it.me() }
    suspend fun updateMe(name: String): Me = call { it.updateMe(MePatch(name)) }
    suspend fun templates(): List<TemplateDto> = call { it.templates().items }
    suspend fun siteInfo(url: String): SiteInfo = call { it.siteInfo(url) }
    suspend fun duplicate(id: String): AppDto = call { it.duplicate(id, DuplicateRequest()) }
    suspend fun deleteSplash(id: String): AppDto = call { it.deleteSplash(id) }
    suspend fun deleteGoogleServices(id: String): AppDto = call { it.deleteGoogleServices(id) }

    /** Saves the website's best icon (as PNG) to [dest]; returns false when the site has none. */
    suspend fun fetchSiteIcon(url: String, dest: java.io.File): Boolean = try {
        call { api -> api.siteIcon(url).use { body -> dest.outputStream().use { body.byteStream().copyTo(it) } } }
        true
    } catch (e: ApiException) {
        if (e.code == 404) false else throw e
    }
    suspend fun app(id: String): AppDto = call { it.app(id) }
    suspend fun builds(appId: String): List<BuildDto> = call { it.builds(appId).items }
    suspend fun build(id: String): BuildDto = call { it.build(id) }
    suspend fun startBuild(appId: String): BuildDto = call { it.startBuild(appId) }
    suspend fun deleteApp(id: String) = call { r ->
        val res = r.deleteApp(id)
        if (!res.isSuccessful) throw HttpException(res)
    }

    /** Files picked in the wizard; null = unchanged. */
    data class Uploads(val icon: Uri? = null, val splash: Uri? = null, val googleServices: Uri? = null)

    suspend fun createApp(form: AppForm, files: Uploads): AppDto = call { it.createApp(parts(form, true), fileParts(files)) }
    suspend fun updateApp(id: String, form: AppForm, files: Uploads): AppDto = call { it.updateApp(id, parts(form, false), fileParts(files)) }

    private fun parts(form: AppForm, includePackage: Boolean): Map<String, RequestBody> =
        form.toFields(includePackage, gson.toJson(form.extras)).mapValues { it.value.toRequestBody("text/plain".toMediaType()) }

    private fun fileParts(f: Uploads): List<MultipartBody.Part> = listOfNotNull(
        filePart("icon", "icon.png", f.icon, 2 * 1024 * 1024, "Icon"),
        filePart("splashImage", "splash.png", f.splash, 5 * 1024 * 1024, "Splash image"),
        filePart("googleServicesJson", "google-services.json", f.googleServices, 1024 * 1024, "google-services.json", "application/json"),
    )

    private fun filePart(field: String, name: String, uri: Uri?, max: Int, label: String, forcedType: String? = null): MultipartBody.Part? {
        uri ?: return null
        val bytes = (if (uri.scheme == "file") java.io.File(uri.path!!).readBytes() else resolver.openInputStream(uri)?.use { it.readBytes() })
            ?: return null
        if (bytes.size > max) throw ApiException("$label must be at most ${max / 1048576} MB", mapOf(field to "too large"))
        val type = forcedType ?: resolver.getType(uri) ?: "image/png"
        return MultipartBody.Part.createFormData(field, name, bytes.toRequestBody(type.toMediaType()))
    }

    /** Absolute URL for a server path (download URLs are already absolute but may use the wrong host). */
    fun absolute(url: String): String {
        val base = settings.serverUrl
        val path = Regex("^https?://[^/]+").replace(url, "")
        return base + path
    }
}
