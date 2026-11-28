package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.SessionList

interface SessionsApi {
    /**
     * GET me/sessions
     * List my active sessions
     * 
     * Responses:
     *  - 200: Active sessions; `current` marks the session of this request.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [SessionList]
     */
    @GET("me/sessions")
    suspend fun listMySessions(): Response<SessionList>

    /**
     * DELETE me/sessions/{sessionId}
     * Revoke one of my sessions
     * 
     * Responses:
     *  - 204: Session revoked.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param sessionId 
     * @return [Unit]
     */
    @DELETE("me/sessions/{sessionId}")
    suspend fun revokeMySession(@Path("sessionId") sessionId: java.util.UUID): Response<Unit>

    /**
     * POST me/sessions/revoke-others
     * Log out everywhere else
     * Revokes every session of the current user except the one making this request.
     * Responses:
     *  - 204: Other sessions revoked.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [Unit]
     */
    @POST("me/sessions/revoke-others")
    suspend fun revokeOtherSessions(): Response<Unit>

}
