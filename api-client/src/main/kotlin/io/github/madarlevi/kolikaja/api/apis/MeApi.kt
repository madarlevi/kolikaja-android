package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.AccountDeletionRequest
import io.github.madarlevi.kolikaja.api.models.ChangeEmailRequest
import io.github.madarlevi.kolikaja.api.models.ChangePasswordRequest
import io.github.madarlevi.kolikaja.api.models.CurrentUser
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.MemberPreferences
import io.github.madarlevi.kolikaja.api.models.MembershipList
import io.github.madarlevi.kolikaja.api.models.MyRatingPage
import io.github.madarlevi.kolikaja.api.models.UpdateCurrentUserRequest
import io.github.madarlevi.kolikaja.api.models.UserDataExport
import io.github.madarlevi.kolikaja.api.models.UserStats

interface MeApi {
    /**
     * PUT me/email
     * Change the e-mail address
     * Requires the current password. A wrong password returns &#x60;422&#x60; with reason &#x60;incorrect&#x60; on &#x60;current_password&#x60;.
     * Responses:
     *  - 200: E-mail address changed.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param changeEmailRequest 
     * @return [CurrentUser]
     */
    @PUT("me/email")
    suspend fun changeEmail(@Body changeEmailRequest: ChangeEmailRequest): Response<CurrentUser>

    /**
     * PUT me/password
     * Change the password
     * Requires the current password. Revokes every other session of the account; the current session stays valid. A wrong password returns &#x60;422&#x60; with reason &#x60;incorrect&#x60; on &#x60;current_password&#x60;. 
     * Responses:
     *  - 204: Password changed; other sessions revoked.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param changePasswordRequest 
     * @return [Unit]
     */
    @PUT("me/password")
    suspend fun changePassword(@Body changePasswordRequest: ChangePasswordRequest): Response<Unit>

    /**
     * POST me/account-deletion
     * Delete the account
     * Deletes the account after password confirmation. Revokes all sessions, ends all memberships, removes the profile picture, comments (text is cleared), photos, ratings, recommendations and notifications, and scrubs the e-mail address and display name. Returns &#x60;409 last_admin&#x60; when the user is the only administrator of a dormitory that still has other members. 
     * Responses:
     *  - 204: Account deleted.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param accountDeletionRequest 
     * @return [Unit]
     */
    @POST("me/account-deletion")
    suspend fun deleteAccount(@Body accountDeletionRequest: AccountDeletionRequest): Response<Unit>

    /**
     * GET me/export
     * Export my data
     * Returns a machine-readable copy of the personal data and content of the current user. Image files are not embedded. 
     * Responses:
     *  - 200: Data export.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [UserDataExport]
     */
    @GET("me/export")
    suspend fun exportMyData(): Response<UserDataExport>

    /**
     * GET me
     * Get the current user
     * 
     * Responses:
     *  - 200: The current user.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [CurrentUser]
     */
    @GET("me")
    suspend fun getCurrentUser(): Response<CurrentUser>

    /**
     * GET me/dormitories/{dormitoryId}/preferences
     * My display preferences in a dormitory
     * Per-member display preferences, stored on the server so they follow the user between devices (docs/DECISIONS.md T-73). The server does not filter menus by them; clients do. 
     * Responses:
     *  - 200: The preferences (defaults when never saved).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [MemberPreferences]
     */
    @GET("me/dormitories/{dormitoryId}/preferences")
    suspend fun getMyDormitoryPreferences(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<MemberPreferences>

    /**
     * GET me/stats
     * Get my statistics
     * Counts cover dormitories in which the user is currently an active member.
     * Responses:
     *  - 200: Statistics of the current user.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [UserStats]
     */
    @GET("me/stats")
    suspend fun getMyStats(): Response<UserStats>

    /**
     * GET me/dormitories
     * List my dormitories
     * 
     * Responses:
     *  - 200: Active memberships of the current user.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [MembershipList]
     */
    @GET("me/dormitories")
    suspend fun listMyDormitories(): Response<MembershipList>

    /**
     * GET me/ratings
     * List my rating history
     * Newest first. Only ratings in dormitories where the user is currently an active member.
     * Responses:
     *  - 200: A page of ratings.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [MyRatingPage]
     */
    @GET("me/ratings")
    suspend fun listMyRatings(@Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<MyRatingPage>

    /**
     * PATCH me
     * Update profile and settings
     * 
     * Responses:
     *  - 200: Updated user.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param updateCurrentUserRequest 
     * @return [CurrentUser]
     */
    @PATCH("me")
    suspend fun updateCurrentUser(@Body updateCurrentUserRequest: UpdateCurrentUserRequest): Response<CurrentUser>

    /**
     * PUT me/dormitories/{dormitoryId}/preferences
     * Save my display preferences in a dormitory
     * 
     * Responses:
     *  - 200: The saved preferences.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param memberPreferences 
     * @return [MemberPreferences]
     */
    @PUT("me/dormitories/{dormitoryId}/preferences")
    suspend fun updateMyDormitoryPreferences(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body memberPreferences: MemberPreferences): Response<MemberPreferences>

}
