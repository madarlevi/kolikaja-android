package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.Member
import io.github.madarlevi.kolikaja.api.models.MemberPage
import io.github.madarlevi.kolikaja.api.models.MemberProfile
import io.github.madarlevi.kolikaja.api.models.Membership
import io.github.madarlevi.kolikaja.api.models.UpdateMemberRequest

interface MembersApi {
    /**
     * GET dormitories/{dormitoryId}/members/{userId}
     * Get a member profile
     * Profile of an active member with statistics and reputation computed from this dormitory only. Users who are not active members of the dormitory return &#x60;404&#x60;. 
     * Responses:
     *  - 200: The member profile.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param userId 
     * @return [MemberProfile]
     */
    @GET("dormitories/{dormitoryId}/members/{userId}")
    suspend fun getMember(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("userId") userId: java.util.UUID): Response<MemberProfile>

    /**
     * POST dormitories/{dormitoryId}/join
     * Join a public dormitory
     * Joins a public dormitory whose &#x60;join_policy&#x60; is &#x60;open&#x60;. Dormitories that require an invitation return &#x60;403 invitation_required&#x60;; private dormitories return &#x60;404&#x60;. A user banned from the dormitory receives &#x60;403 banned&#x60;. Existing members receive &#x60;409 already_member&#x60;. 
     * Responses:
     *  - 201: Joined.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [Membership]
     */
    @POST("dormitories/{dormitoryId}/join")
    suspend fun joinDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<Membership>

    /**
     * POST dormitories/{dormitoryId}/leave
     * Leave a dormitory
     * Ends the caller&#39;s membership. The only administrator of a dormitory with other members must first promote another administrator (&#x60;409 last_admin&#x60;). Notifications of the dormitory are deleted. Active sanctions stay in force if the user joins again. 
     * Responses:
     *  - 204: Membership ended.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [Unit]
     */
    @POST("dormitories/{dormitoryId}/leave")
    suspend fun leaveDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}/members
     * List members
     * 
     * Responses:
     *  - 200: A page of members.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param role Filter by role. (optional)
     * @param q Case-insensitive search in display names. (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [MemberPage]
     */
    @GET("dormitories/{dormitoryId}/members")
    suspend fun listMembers(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("role") role: DormitoryRole? = null, @Query("q") q: kotlin.String? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<MemberPage>

    /**
     * DELETE dormitories/{dormitoryId}/members/{userId}
     * Remove a member
     * Ends another user&#39;s membership. Moderators may remove members; administrators may also remove moderators. Nobody can remove a user with an equal or higher role. To prevent rejoining, create a &#x60;ban&#x60; sanction instead. 
     * Responses:
     *  - 204: Member removed.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param userId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/members/{userId}")
    suspend fun removeMember(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("userId") userId: java.util.UUID): Response<Unit>

    /**
     * PATCH dormitories/{dormitoryId}/members/{userId}
     * Change role or trusted reviewer status
     * Moderators may change &#x60;is_trusted_reviewer&#x60;. Only dormitory administrators may change &#x60;role&#x60;. Nobody can change their own role or trusted reviewer status, and the last administrator cannot be demoted (&#x60;409 last_admin&#x60;). When an administrator is demoted, the API keys and invitation codes they created for this dormitory are revoked in the same transaction. 
     * Responses:
     *  - 200: Updated member.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param userId 
     * @param updateMemberRequest 
     * @return [Member]
     */
    @PATCH("dormitories/{dormitoryId}/members/{userId}")
    suspend fun updateMember(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("userId") userId: java.util.UUID, @Body updateMemberRequest: UpdateMemberRequest): Response<Member>

}
