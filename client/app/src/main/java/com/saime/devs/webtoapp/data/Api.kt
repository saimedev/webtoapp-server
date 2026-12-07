package com.saime.devs.webtoapp.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

interface WebToAppApi {
    @GET("health")
    suspend fun health(): Health

    @POST("v1/auth/device")
    suspend fun registerDevice(@Body body: DeviceRequest): DeviceToken

    @GET("v1/auth/me")
    suspend fun me(): Me

    @PATCH("v1/auth/me")
    suspend fun updateMe(@Body body: MePatch): Me

    @GET("v1/templates")
    suspend fun templates(): Templates

    @GET("v1/site-info")
    suspend fun siteInfo(@Query("url") url: String): SiteInfo

    @GET("v1/site-icon")
    suspend fun siteIcon(@Query("url") url: String): ResponseBody

    @GET("v1/apps")
    suspend fun apps(@Query("page") page: Int = 1, @Query("limit") limit: Int = 100, @Query("q") q: String? = null): Page<AppDto>

    @GET("v1/apps/{id}")
    suspend fun app(@Path("id") id: String): AppDto

    @Multipart
    @POST("v1/apps")
    suspend fun createApp(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part files: List<MultipartBody.Part>,
    ): AppDto

    @Multipart
    @PATCH("v1/apps/{id}")
    suspend fun updateApp(
        @Path("id") id: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part files: List<MultipartBody.Part>,
    ): AppDto

    @DELETE("v1/apps/{id}")
    suspend fun deleteApp(@Path("id") id: String): Response<Unit>

    @DELETE("v1/apps/{id}/splash-image")
    suspend fun deleteSplash(@Path("id") id: String): AppDto

    @DELETE("v1/apps/{id}/google-services")
    suspend fun deleteGoogleServices(@Path("id") id: String): AppDto

    @POST("v1/apps/{id}/duplicate")
    suspend fun duplicate(@Path("id") id: String, @Body body: DuplicateRequest): AppDto

    @POST("v1/apps/{id}/build")
    suspend fun startBuild(@Path("id") id: String): BuildDto

    @GET("v1/apps/{id}/builds")
    suspend fun builds(@Path("id") id: String): Page<BuildDto>

    @GET("v1/builds/{id}")
    suspend fun build(@Path("id") id: String, @Query("tail") tail: Int = 60): BuildDto
}
