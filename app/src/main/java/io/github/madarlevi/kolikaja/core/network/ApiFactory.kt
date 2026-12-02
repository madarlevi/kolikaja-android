// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import io.github.madarlevi.kolikaja.api.apis.AuthApi
import io.github.madarlevi.kolikaja.api.apis.CommentsApi
import io.github.madarlevi.kolikaja.api.apis.DormitoriesApi
import io.github.madarlevi.kolikaja.api.apis.MeApi
import io.github.madarlevi.kolikaja.api.apis.MealsApi
import io.github.madarlevi.kolikaja.api.apis.MembersApi
import io.github.madarlevi.kolikaja.api.apis.MenusApi
import io.github.madarlevi.kolikaja.api.apis.MetaApi
import io.github.madarlevi.kolikaja.api.apis.ModerationApi
import io.github.madarlevi.kolikaja.api.apis.PhotosApi
import io.github.madarlevi.kolikaja.api.infrastructure.ApiClient
import io.github.madarlevi.kolikaja.api.models.NativeRefreshRequest
import io.github.madarlevi.kolikaja.core.auth.RefreshOutcome
import io.github.madarlevi.kolikaja.core.auth.Session
import io.github.madarlevi.kolikaja.core.auth.SessionManager
import io.github.madarlevi.kolikaja.core.auth.TokenRefresher
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.TimeUnit

/**
 * The generated API services of one server: [plain] for calls without a session (login, refresh, meta),
 * [authed] for everything that sends the access token, [upload] (authenticated, longer call timeout) for photos.
 */
class ApiServices(plain: ApiClient, authed: ApiClient, upload: ApiClient) {
    val auth: AuthApi = plain.createService(AuthApi::class.java)
    val meta: MetaApi = plain.createService(MetaApi::class.java)
    val me: MeApi = authed.createService(MeApi::class.java)
    val dormitories: DormitoriesApi = authed.createService(DormitoriesApi::class.java)
    val members: MembersApi = authed.createService(MembersApi::class.java)
    val menus: MenusApi = authed.createService(MenusApi::class.java)
    val meals: MealsApi = authed.createService(MealsApi::class.java)
    val photos: PhotosApi = upload.createService(PhotosApi::class.java)
    val moderation: ModerationApi = authed.createService(ModerationApi::class.java)
    val comments: CommentsApi = authed.createService(CommentsApi::class.java)
}

/**
 * Builds OkHttp/Retrofit clients. No logging interceptor is installed, so request bodies,
 * passwords and tokens never reach the log.
 */
class ApiFactory(private val sessionManager: SessionManager, private val userAgent: String) {
    private val base: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_SECONDS, TimeUnit.SECONDS)
            // The API never redirects; following a 307/308 would resend passwords or refresh
            // tokens to another location.
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
            .build()
    }

    /**
     * Refresh and other unauthenticated calls get their own dispatcher: the authenticated client
     * blocks its call threads while waiting for a refresh, and with a shared dispatcher (at most
     * five requests per host) the refresh itself could never start.
     */
    private val unauthenticated: OkHttpClient by lazy { base.newBuilder().dispatcher(Dispatcher()).build() }

    @Volatile private var cached: Pair<String, ApiServices>? = null

    /** Services that send the stored access token and refresh it once on 401. */
    fun services(serverUrl: String): ApiServices {
        cached?.let { (url, services) -> if (url == serverUrl) return services }
        val authed = authedBuilder(base)
        val plain = unauthenticated.newBuilder()
        val authedClient = ApiClient(apiBaseUrl(serverUrl), authed)
        val plainClient = ApiClient(apiBaseUrl(serverUrl), plain)
        // Uploads get a longer call timeout than the 30 s of ordinary calls (slow mobile connections).
        val uploadClient = ApiClient(apiBaseUrl(serverUrl), authedBuilder(base).callTimeout(UPLOAD_CALL_SECONDS, TimeUnit.SECONDS))
        val services = ApiServices(plain = plainClient, authed = authedClient, upload = uploadClient)
        cached = serverUrl to services
        return services
    }

    /**
     * Client for user photo images (Coil). Same token rules as the API (origin check, refresh on 401),
     * but its own dispatcher so a page of images can neither starve nor be starved by API calls.
     */
    fun imageClient(): OkHttpClient = authedBuilder(base).dispatcher(Dispatcher()).build()

    private fun authedBuilder(from: OkHttpClient): OkHttpClient.Builder = from.newBuilder()
        .addInterceptor(OriginBearerInterceptor(::credentials))
        .authenticator(RefreshAuthenticator(sessionManager))

    private fun credentials(): Credentials? {
        val state = sessionManager.state.value
        val token = state.session?.accessToken
        val url = state.serverUrl
        return if (token != null && url != null) Credentials(url, token) else null
    }

    /** Auth API without stored credentials (meta, login, register, refresh). */
    fun plainAuth(serverUrl: String): AuthApi =
        ApiClient(apiBaseUrl(serverUrl), unauthenticated.newBuilder()).createService(AuthApi::class.java)

    /** Meta API of a server that is not saved yet. */
    fun meta(serverUrl: String): MetaApi =
        ApiClient(apiBaseUrl(serverUrl), unauthenticated.newBuilder()).createService(MetaApi::class.java)

    /** Auth API that sends [accessToken] (logout accepts an expired token). */
    fun logoutApi(serverUrl: String, accessToken: String): AuthApi {
        val builder = unauthenticated.newBuilder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $accessToken").build())
        }
        return ApiClient(apiBaseUrl(serverUrl), builder).createService(AuthApi::class.java)
    }

    private companion object {
        const val CONNECT_SECONDS = 10L
        const val READ_SECONDS = 20L
        const val CALL_SECONDS = 30L
        const val UPLOAD_CALL_SECONDS = 120L
    }
}

/** On 401, refreshes once (single-flight in [SessionManager]) and retries the request. */
private class RefreshAuthenticator(private val sessionManager: SessionManager) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val header = response.request.header("Authorization") ?: return null
        if (response.priorResponse != null) return null
        val failed = header.removePrefix("Bearer ").trim()
        // A storage or crypto failure must not crash the OkHttp thread; the request just fails.
        val fresh = runCatching { runBlocking { sessionManager.refreshAfterUnauthorized(failed) } }.getOrNull() ?: return null
        return response.request.newBuilder().header("Authorization", "Bearer $fresh").build()
    }
}

/** Exchanges refresh tokens through the plain (unauthenticated) client. */
class ApiTokenRefresher(private val factory: () -> ApiFactory) : TokenRefresher {
    override suspend fun refresh(serverUrl: String, refreshToken: String): RefreshOutcome {
        val result = apiCall { factory().plainAuth(serverUrl).refreshNative(NativeRefreshRequest(refreshToken)) }
        return when (result) {
            is ApiResult.Ok -> RefreshOutcome.Success(
                Session(
                    accessToken = result.value.accessToken,
                    refreshToken = result.value.refreshToken,
                    userId = result.value.user.id.toString(),
                    displayName = result.value.user.displayName,
                    email = result.value.user.email
                )
            )
            is ApiResult.Err -> if (result.error.status in REJECTED) RefreshOutcome.Rejected else RefreshOutcome.Failed
        }
    }

    private companion object {
        val REJECTED = setOf(400, 401, 403)
    }
}
