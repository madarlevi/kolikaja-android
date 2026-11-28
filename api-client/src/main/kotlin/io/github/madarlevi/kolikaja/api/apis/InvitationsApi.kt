package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CreateInvitationRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.InvitationCodeRequest
import io.github.madarlevi.kolikaja.api.models.InvitationCreated
import io.github.madarlevi.kolikaja.api.models.InvitationPage
import io.github.madarlevi.kolikaja.api.models.InvitationPreview
import io.github.madarlevi.kolikaja.api.models.Membership

interface InvitationsApi {
    /**
     * POST dormitories/{dormitoryId}/invitations
     * Create an invitation code
     * The full code is returned only in this response. Invitations always grant the &#x60;member&#x60; role.
     * Responses:
     *  - 201: Invitation created; `code` is shown once.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createInvitationRequest 
     * @return [InvitationCreated]
     */
    @POST("dormitories/{dormitoryId}/invitations")
    suspend fun createInvitation(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createInvitationRequest: CreateInvitationRequest): Response<InvitationCreated>

    /**
     * GET dormitories/{dormitoryId}/invitations
     * List invitation codes
     * Codes are never shown again after creation; the list shows &#x60;code_hint&#x60; only.
     * Responses:
     *  - 200: A page of invitations.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [InvitationPage]
     */
    @GET("dormitories/{dormitoryId}/invitations")
    suspend fun listInvitations(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<InvitationPage>

    /**
     * POST invitations/preview
     * Preview an invitation code
     * Shows which dormitory a code belongs to without joining. The code travels in the body so it does not appear in URLs or access logs. Invalid, expired, exhausted or revoked codes all return &#x60;404 invitation_invalid&#x60;. Strictly rate limited per user and per IP. 
     * Responses:
     *  - 200: The dormitory of the code.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param invitationCodeRequest 
     * @return [InvitationPreview]
     */
    @POST("invitations/preview")
    suspend fun previewInvitation(@Body invitationCodeRequest: InvitationCodeRequest): Response<InvitationPreview>

    /**
     * POST invitations/redeem
     * Join a dormitory with an invitation code
     * Joins the dormitory of the code as &#x60;member&#x60;. Invalid codes return &#x60;404 invitation_invalid&#x60;; banned users &#x60;403 banned&#x60;; existing members &#x60;409 already_member&#x60;. 
     * Responses:
     *  - 201: Joined.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param invitationCodeRequest 
     * @return [Membership]
     */
    @POST("invitations/redeem")
    suspend fun redeemInvitation(@Body invitationCodeRequest: InvitationCodeRequest): Response<Membership>

    /**
     * DELETE dormitories/{dormitoryId}/invitations/{invitationId}
     * Revoke an invitation code
     * 
     * Responses:
     *  - 204: Invitation revoked.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param invitationId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/invitations/{invitationId}")
    suspend fun revokeInvitation(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("invitationId") invitationId: java.util.UUID): Response<Unit>

}
