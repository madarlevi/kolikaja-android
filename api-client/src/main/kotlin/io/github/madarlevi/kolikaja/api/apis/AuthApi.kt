package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.AuthSession
import io.github.madarlevi.kolikaja.api.models.CurrentUser
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.LoginRequest
import io.github.madarlevi.kolikaja.api.models.NativeLoginRequest
import io.github.madarlevi.kolikaja.api.models.NativeRefreshRequest
import io.github.madarlevi.kolikaja.api.models.NativeTokens
import io.github.madarlevi.kolikaja.api.models.PasswordResetRequest
import io.github.madarlevi.kolikaja.api.models.RegisterRequest

interface AuthApi {
    /**
     * POST auth/setup
     * Create the first administrator (first-run setup)
     * First-run setup of a new instance. While the instance has no account at all (&#x60;GET /meta&#x60; returns &#x60;setup_required: true&#x60;), this creates the first account as the instance&#39;s global administrator; afterwards it returns &#x60;409 setup_completed&#x60;. Accounts are never hard-deleted, so setup never reopens. It does not log in; call a login operation afterwards. Whoever reaches a fresh instance first can claim it, so the operator completes setup right after the first start, before sharing the address (docs/DECISIONS.md T-65). Same password rules as &#x60;register&#x60;. Against DNS rebinding, setup is accepted only when the instance is addressed by an IP address, &#x60;localhost&#x60;, a local name (no dot, or ending in &#x60;.local&#x60;, &#x60;.lan&#x60;, &#x60;.home.arpa&#x60;, &#x60;.internal&#x60;) or the host of its configured public address; otherwise &#x60;403 setup_host_not_allowed&#x60;. 
     * Responses:
     *  - 201: Administrator account created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param registerRequest 
     * @return [CurrentUser]
     */
    @POST("auth/setup")
    suspend fun completeSetup(@Body registerRequest: RegisterRequest): Response<CurrentUser>

    /**
     * POST auth/native/login
     * Log in (native apps)
     * Native login for the Android and iOS apps. Returns an access token and a refresh token in the body. Store both in the Android Keystore / iOS Keychain only. A wrong e-mail address and a wrong password both return &#x60;401 invalid_credentials&#x60;. 
     * Responses:
     *  - 200: Logged in.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param nativeLoginRequest 
     * @return [NativeTokens]
     */
    @POST("auth/native/login")
    suspend fun loginNative(@Body nativeLoginRequest: NativeLoginRequest): Response<NativeTokens>

    /**
     * POST auth/web/login
     * Log in (web)
     * Web login. The &#x60;Origin&#x60; header must match the configured web origin. On success the response sets three cookies: &#x60;__Host-kk_access&#x60; (access token, HttpOnly), &#x60;__Secure-kk_refresh&#x60; (refresh token, HttpOnly, SameSite&#x3D;Strict, Path&#x3D;/api/v1/auth/web/refresh) and &#x60;__Host-kk_csrf&#x60; (CSRF token, readable by JavaScript). Tokens are never returned in the body. A wrong e-mail address and a wrong password both return &#x60;401 invalid_credentials&#x60;. 
     * Responses:
     *  - 200: Logged in; cookies are set.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param loginRequest 
     * @return [AuthSession]
     */
    @POST("auth/web/login")
    suspend fun loginWeb(@Body loginRequest: LoginRequest): Response<AuthSession>

    /**
     * POST auth/logout
     * Log out
     * Revokes the current session. An access token that has expired but carries a valid signature is accepted here (only to identify the session), so logging out works after the access token ran out. For web clients the auth cookies are always cleared. Native clients delete their stored tokens afterwards. 
     * Responses:
     *  - 204: Logged out.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [Unit]
     */
    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    /**
     * POST auth/native/refresh
     * Refresh native tokens
     * Exchanges a refresh token for a new access token and a new refresh token. The presented refresh token becomes invalid. Presenting it again revokes the whole session (&#x60;401 session_revoked&#x60;). Unknown or expired tokens, and tokens of web sessions, return &#x60;401 invalid_token&#x60;. Run at most one refresh at a time per app. 
     * Responses:
     *  - 200: New tokens.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param nativeRefreshRequest 
     * @return [NativeTokens]
     */
    @POST("auth/native/refresh")
    suspend fun refreshNative(@Body nativeRefreshRequest: NativeRefreshRequest): Response<NativeTokens>

    /**
     * POST auth/web/refresh
     * Refresh the web session
     * Rotates the refresh cookie and issues a new access cookie. Requires the &#x60;__Secure-kk_refresh&#x60; cookie and the &#x60;X-CSRF-Token&#x60; header. An already used refresh token revokes the session (&#x60;401 session_revoked&#x60;); an unknown or expired token, or a token of a native session, returns &#x60;401 invalid_token&#x60;. The web client serializes refreshes across tabs. 
     * Responses:
     *  - 200: Session refreshed; new cookies are set.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [AuthSession]
     */
    @POST("auth/web/refresh")
    suspend fun refreshWeb(): Response<AuthSession>

    /**
     * POST auth/register
     * Create an account
     * Creates an account. Registration does not log in; call a login operation afterwards. On a new instance without any account, registration returns &#x60;403 setup_required&#x60; until the first-run setup (&#x60;completeSetup&#x60;) has created the administrator. Passwords must be 12-128 characters and are rejected if they are common or equal to the e-mail address. An already registered e-mail address returns &#x60;409 already_exists&#x60;. This reveals that the address is registered; without e-mail delivery there is no uniform alternative, so it is an accepted risk limited by the &#x60;register&#x60; rate limit (docs/DECISIONS.md T-27). 
     * Responses:
     *  - 201: Account created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param registerRequest 
     * @return [CurrentUser]
     */
    @POST("auth/register")
    suspend fun register(@Body registerRequest: RegisterRequest): Response<CurrentUser>

    /**
     * POST auth/password-reset
     * Reset a password with a one-time token
     * Sets a new password with a one-time token that a global administrator issued (&#x60;POST /admin/users/{userId}/password-reset-tokens&#x60;) and handed over out of band. Revokes all sessions of the account. Unknown, used or expired tokens return &#x60;401 invalid_token&#x60;. 
     * Responses:
     *  - 204: Password changed; all sessions revoked.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param passwordResetRequest 
     * @return [Unit]
     */
    @POST("auth/password-reset")
    suspend fun resetPassword(@Body passwordResetRequest: PasswordResetRequest): Response<Unit>

}
