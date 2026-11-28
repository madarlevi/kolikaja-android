package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.Announcement
import io.github.madarlevi.kolikaja.api.models.AnnouncementPage
import io.github.madarlevi.kolikaja.api.models.CreateAnnouncementRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.UpdateAnnouncementRequest

interface AnnouncementsApi {
    /**
     * POST dormitories/{dormitoryId}/announcements
     * Publish an announcement
     * Announcements with priority &#x60;important&#x60; notify every active member who did not turn announcement notifications off.
     * Responses:
     *  - 201: Announcement published.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createAnnouncementRequest 
     * @return [Announcement]
     */
    @POST("dormitories/{dormitoryId}/announcements")
    suspend fun createAnnouncement(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createAnnouncementRequest: CreateAnnouncementRequest): Response<Announcement>

    /**
     * DELETE dormitories/{dormitoryId}/announcements/{announcementId}
     * Delete an announcement
     * 
     * Responses:
     *  - 204: Announcement deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param announcementId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/announcements/{announcementId}")
    suspend fun deleteAnnouncement(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("announcementId") announcementId: java.util.UUID): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}/announcements/{announcementId}
     * Get an announcement
     * 
     * Responses:
     *  - 200: The announcement.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param announcementId 
     * @return [Announcement]
     */
    @GET("dormitories/{dormitoryId}/announcements/{announcementId}")
    suspend fun getAnnouncement(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("announcementId") announcementId: java.util.UUID): Response<Announcement>

    /**
     * GET dormitories/{dormitoryId}/announcements
     * List announcements
     * Current announcements first (not expired), newest first.
     * Responses:
     *  - 200: A page of announcements.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param includeExpired  (optional, default to false)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [AnnouncementPage]
     */
    @GET("dormitories/{dormitoryId}/announcements")
    suspend fun listAnnouncements(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("include_expired") includeExpired: kotlin.Boolean? = false, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<AnnouncementPage>

    /**
     * PATCH dormitories/{dormitoryId}/announcements/{announcementId}
     * Update an announcement
     * 
     * Responses:
     *  - 200: Updated announcement.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param announcementId 
     * @param updateAnnouncementRequest 
     * @return [Announcement]
     */
    @PATCH("dormitories/{dormitoryId}/announcements/{announcementId}")
    suspend fun updateAnnouncement(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("announcementId") announcementId: java.util.UUID, @Body updateAnnouncementRequest: UpdateAnnouncementRequest): Response<Announcement>

}
