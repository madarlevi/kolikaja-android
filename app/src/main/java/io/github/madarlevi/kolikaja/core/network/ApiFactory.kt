// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import io.github.madarlevi.kolikaja.api.apis.AuthApi
import io.github.madarlevi.kolikaja.api.apis.DormitoriesApi
import io.github.madarlevi.kolikaja.api.apis.MeApi
import io.github.madarlevi.kolikaja.api.apis.MealsApi
import io.github.madarlevi.kolikaja.api.apis.MembersApi
import io.github.madarlevi.kolikaja.api.apis.MenusApi
import io.github.madarlevi.kolikaja.api.apis.MetaApi
import io.github.madarlevi.kolikaja.api.infrastructure.ApiClient
import io.github.madarlevi.kolikaja.api.models.NativeRefreshRequest
import io.github.madarlevi.kolikaja.core.auth.RefreshOutcome
import io.github.madarlevi.kolikaja.core.auth.Session
import io.github.madarlevi.kolikaja.core.auth.SessionManager
import io.github.madarlevi.kolikaja.core.auth.TokenRefresher
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.TimeUnit

/** The generated API services of one server. */
class ApiServices(
    val auth: AuthApi,
    val meta: MetaApi,
    val me: MeApi,
    val dormitories: DormitoriesApi,
    val members: MembersApi,
    val menus: MenusApi,
    val meals: MealsApi
)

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
        val authed = base.newBuilder()
            .addInterceptor(BearerInterceptor(sessionManager))
            .authenticator(RefreshAuthenticator(sessionManager))
        val plain = unauthenticated.newBuilder()
        val authedClient = ApiClient(apiBaseUrl(serverUrl), authed)
        val plainClient = ApiClient(apiBaseUrl(serverUrl), plain)
        val services = ApiServices(
            auth = plainClient.createService(AuthApi::class.java),
            meta = plainClient.createService(MetaApi::class.java),
            me = authedClient.createService(MeApi::class.java),
            dormitories = authedClient.createService(DormitoriesApi::class.java),
            members = authedClient.createService(MembersApi::class.java),
            menus = authedClient.createService(MenusApi::class.java),
            meals = authedClient.createService(MealsApi::class.java)
        )
        cached = serverUrl to services
        return services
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
    }
}

/** Adds the access token, but only to requests for the saved server's host. */
private class BearerInterceptor(private val sessionManager: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val state = sessionManager.state.value
        val token = state.session?.accessToken
        val serverHost = state.serverUrl?.toHttpUrlOrNull()?.host
        if (token == null || request.header("Authorization") != null || request.url.host != serverHost) {
            return chain.proceed(request)
        }
        return chain.proceed(request.newBuilder().header("Authorization", "Bearer $token").build())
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
