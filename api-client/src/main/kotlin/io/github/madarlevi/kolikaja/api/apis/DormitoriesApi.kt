package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CreateDormitoryRequest
import io.github.madarlevi.kolikaja.api.models.Dormitory
import io.github.madarlevi.kolikaja.api.models.DormitorySummaryPage
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.UpdateDormitoryRequest

interface DormitoriesApi {
    /**
     * POST dormitories
     * Create a dormitory
     * Creates a dormitory and makes the caller its administrator. Who may create dormitories is an instance setting (&#x60;dormitory_creation&#x60; in &#x60;GET /meta&#x60;): only global administrators (default) or every user. Otherwise &#x60;403 forbidden&#x60;. 
     * Responses:
     *  - 201: Dormitory created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param createDormitoryRequest 
     * @return [Dormitory]
     */
    @POST("dormitories")
    suspend fun createDormitory(@Body createDormitoryRequest: CreateDormitoryRequest): Response<Dormitory>

    /**
     * DELETE dormitories/{dormitoryId}
     * Delete a dormitory
     * Soft-deletes the dormitory. All memberships end, API keys and invitations are revoked, and the content becomes unreachable. The caller must repeat the dormitory slug in &#x60;confirm_slug&#x60;. Global administrators can restore a deleted dormitory within the retention period. 
     * Responses:
     *  - 204: Dormitory deleted.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param confirmSlug Must equal the slug of the dormitory.
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}")
    suspend fun deleteDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("confirm_slug") confirmSlug: kotlin.String): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}
     * Get a dormitory
     * Members see every field. Non-members see public dormitories only (&#x60;my_membership&#x60; is null); a private dormitory returns &#x60;404&#x60; to non-members. 
     * Responses:
     *  - 200: The dormitory.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [Dormitory]
     */
    @GET("dormitories/{dormitoryId}")
    suspend fun getDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<Dormitory>

    /**
     * GET dormitories
     * Search public dormitories
     * Lists public dormitories, sorted by name. Private dormitories never appear here; they are reached only through an invitation code or an existing membership. 
     * Responses:
     *  - 200: A page of public dormitories.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param q Case-insensitive search in name and city. (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [DormitorySummaryPage]
     */
    @GET("dormitories")
    suspend fun searchDormitories(@Query("q") q: kotlin.String? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<DormitorySummaryPage>

    /**
     * PATCH dormitories/{dormitoryId}
     * Update dormitory information and settings
     * 
     * Responses:
     *  - 200: Updated dormitory.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param updateDormitoryRequest 
     * @return [Dormitory]
     */
    @PATCH("dormitories/{dormitoryId}")
    suspend fun updateDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body updateDormitoryRequest: UpdateDormitoryRequest): Response<Dormitory>

}
