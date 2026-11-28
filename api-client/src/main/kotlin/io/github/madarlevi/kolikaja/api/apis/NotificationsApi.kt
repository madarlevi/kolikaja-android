package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.NotificationPage
import io.github.madarlevi.kolikaja.api.models.UnreadCount

interface NotificationsApi {
    /**
     * GET me/notifications/unread-count
     * Count unread notifications
     * 
     * Responses:
     *  - 200: Number of unread notifications.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [UnreadCount]
     */
    @GET("me/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): Response<UnreadCount>

    /**
     * GET me/notifications
     * List my notifications
     * Newest first. Dormitory notifications appear only while the user is an active member of that dormitory.
     * Responses:
     *  - 200: A page of notifications.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @param unreadOnly Return only unread notifications. (optional, default to false)
     * @return [NotificationPage]
     */
    @GET("me/notifications")
    suspend fun listNotifications(@Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20, @Query("unread_only") unreadOnly: kotlin.Boolean? = false): Response<NotificationPage>

    /**
     * POST me/notifications/read-all
     * Mark all notifications as read
     * 
     * Responses:
     *  - 204: All notifications marked as read.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [Unit]
     */
    @POST("me/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<Unit>

    /**
     * POST me/notifications/{notificationId}/read
     * Mark a notification as read
     * 
     * Responses:
     *  - 204: Marked as read.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param notificationId 
     * @return [Unit]
     */
    @POST("me/notifications/{notificationId}/read")
    suspend fun markNotificationRead(@Path("notificationId") notificationId: java.util.UUID): Response<Unit>

}
