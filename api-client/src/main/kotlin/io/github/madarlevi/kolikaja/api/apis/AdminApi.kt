package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.AdminCreateSanctionRequest
import io.github.madarlevi.kolikaja.api.models.AdminDormitory
import io.github.madarlevi.kolikaja.api.models.AdminDormitoryPage
import io.github.madarlevi.kolikaja.api.models.AdminUpdateUserRequest
import io.github.madarlevi.kolikaja.api.models.AdminUser
import io.github.madarlevi.kolikaja.api.models.AdminUserPage
import io.github.madarlevi.kolikaja.api.models.ApiKeyCreated
import io.github.madarlevi.kolikaja.api.models.ApiKeyList
import io.github.madarlevi.kolikaja.api.models.AssignDormitoryAdminRequest
import io.github.madarlevi.kolikaja.api.models.AuditLogPage
import io.github.madarlevi.kolikaja.api.models.CreateApiKeyRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.InstanceStats
import io.github.madarlevi.kolikaja.api.models.Member
import io.github.madarlevi.kolikaja.api.models.PasswordResetTokenCreated
import io.github.madarlevi.kolikaja.api.models.Report
import io.github.madarlevi.kolikaja.api.models.ReportPage
import io.github.madarlevi.kolikaja.api.models.ReportStatus
import io.github.madarlevi.kolikaja.api.models.ResolveReportRequest
import io.github.madarlevi.kolikaja.api.models.RevokeSanctionRequest
import io.github.madarlevi.kolikaja.api.models.Sanction

interface AdminApi {
    /**
     * POST admin/dormitories/{dormitoryId}/admins
     * Promote a member to dormitory administrator
     * For dormitories without a reachable administrator. The user must already be an active member of the dormitory (otherwise &#x60;404&#x60;), must not be the caller (&#x60;403 forbidden&#x60;) and must not be banned from it. No membership is ever created here, so global administrators cannot place themselves or anyone else into a private dormitory. The &#x60;reason&#x60; is audit-logged and sent to the promoted user and to every current administrator and moderator of the dormitory (&#x60;membership.admin_assigned&#x60;). Already an administrator → &#x60;409 conflict&#x60;. 
     * Responses:
     *  - 200: The user is now an administrator of the dormitory.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param assignDormitoryAdminRequest 
     * @return [Member]
     */
    @POST("admin/dormitories/{dormitoryId}/admins")
    suspend fun adminAssignDormitoryAdmin(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body assignDormitoryAdminRequest: AssignDormitoryAdminRequest): Response<Member>

    /**
     * POST admin/api-keys
     * Create an instance-level service key
     * Instance-level keys are not bound to a dormitory and may only use the &#x60;dormitories:read&#x60; scope.
     * Responses:
     *  - 201: API key created; `key` is shown once.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param createApiKeyRequest 
     * @return [ApiKeyCreated]
     */
    @POST("admin/api-keys")
    suspend fun adminCreateApiKey(@Body createApiKeyRequest: CreateApiKeyRequest): Response<ApiKeyCreated>

    /**
     * POST admin/users/{userId}/password-reset-tokens
     * Issue a one-time password reset token
     * For users who forgot their password (there is no e-mail delivery in this version). The token (32 random bytes, base64url) is shown once, expires after one hour and replaces any earlier unused token. Hand it to the verified account owner out of band. Global administrators cannot issue tokens for themselves, for other global administrators, or for users who were global administrators within the last 30 days (&#x60;403 forbidden&#x60;); their recovery goes through the operator CLI. The account owner receives an &#x60;account.password_reset_issued&#x60; notification, every other global administrator an &#x60;admin.oversight&#x60; notification, and the action is audit-logged. Outstanding tokens are consumed when the password changes or the account is deleted. 
     * Responses:
     *  - 201: Token created; shown once.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param userId 
     * @return [PasswordResetTokenCreated]
     */
    @POST("admin/users/{userId}/password-reset-tokens")
    suspend fun adminCreatePasswordResetToken(@Path("userId") userId: java.util.UUID): Response<PasswordResetTokenCreated>

    /**
     * POST admin/users/{userId}/sanctions
     * Suspend or ban a user instance-wide
     * &#x60;suspension&#x60; makes the account read-only everywhere; &#x60;ban&#x60; blocks login and revokes all sessions. Global administrators cannot sanction themselves, other global administrators, or users who were global administrators within the last 30 days (&#x60;403 forbidden&#x60;). Every other global administrator receives an &#x60;admin.oversight&#x60; notification. 
     * Responses:
     *  - 201: Sanction created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param userId 
     * @param adminCreateSanctionRequest 
     * @return [Sanction]
     */
    @POST("admin/users/{userId}/sanctions")
    suspend fun adminCreateSanction(@Path("userId") userId: java.util.UUID, @Body adminCreateSanctionRequest: AdminCreateSanctionRequest): Response<Sanction>

    /**
     * DELETE admin/dormitories/{dormitoryId}
     * Delete a dormitory
     * Same effect as &#x60;deleteDormitory&#x60;, without membership.
     * Responses:
     *  - 204: Dormitory deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [Unit]
     */
    @DELETE("admin/dormitories/{dormitoryId}")
    suspend fun adminDeleteDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<Unit>

    /**
     * GET admin/stats
     * Instance statistics
     * 
     * Responses:
     *  - 200: Instance-wide counts.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [InstanceStats]
     */
    @GET("admin/stats")
    suspend fun adminGetInstanceStats(): Response<InstanceStats>

    /**
     * GET admin/users/{userId}
     * Get a user
     * 
     * Responses:
     *  - 200: The user.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param userId 
     * @return [AdminUser]
     */
    @GET("admin/users/{userId}")
    suspend fun adminGetUser(@Path("userId") userId: java.util.UUID): Response<AdminUser>

    /**
     * GET admin/api-keys
     * List instance-level service keys
     * 
     * Responses:
     *  - 200: Instance-level API keys.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [ApiKeyList]
     */
    @GET("admin/api-keys")
    suspend fun adminListApiKeys(): Response<ApiKeyList>

    /**
     * GET admin/audit-logs
     * Instance audit log
     * 
     * Responses:
     *  - 200: A page of audit log entries (newest first).
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param action Filter by action name or prefix, for example &#x60;comment.&#x60; or &#x60;auth.login_failed&#x60;. (optional)
     * @param dormitoryId  (optional)
     * @param actorUserId  (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [AuditLogPage]
     */
    @GET("admin/audit-logs")
    suspend fun adminListAuditLogs(@Query("action") action: kotlin.String? = null, @Query("dormitory_id") dormitoryId: java.util.UUID? = null, @Query("actor_user_id") actorUserId: java.util.UUID? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<AuditLogPage>

    /**
     * GET admin/dormitories
     * List all dormitories
     * Includes private dormitories. Returns metadata and counts only, no dormitory content.
     * Responses:
     *  - 200: A page of dormitories.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param q  (optional)
     * @param includeDeleted  (optional, default to false)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [AdminDormitoryPage]
     */
    @GET("admin/dormitories")
    suspend fun adminListDormitories(@Query("q") q: kotlin.String? = null, @Query("include_deleted") includeDeleted: kotlin.Boolean? = false, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<AdminDormitoryPage>

    /**
     * GET admin/reports
     * Escalated reports
     * Reports escalated by moderators and reports about dormitory administrators (escalated automatically). Reports whose subject is the caller are never listed; they stay with the other global administrators (with a single global administrator, the operator must appoint another one). 
     * Responses:
     *  - 200: A page of escalated reports.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param status  (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [ReportPage]
     */
    @GET("admin/reports")
    suspend fun adminListEscalatedReports(@Query("status") status: ReportStatus? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<ReportPage>

    /**
     * GET admin/users
     * List users
     * 
     * Responses:
     *  - 200: A page of users.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param q Case-insensitive search in e-mail address and display name. (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [AdminUserPage]
     */
    @GET("admin/users")
    suspend fun adminListUsers(@Query("q") q: kotlin.String? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<AdminUserPage>

    /**
     * POST admin/reports/{reportId}/resolve
     * Resolve an escalated report
     * Same semantics as &#x60;resolveReport&#x60;. Only escalated reports can be resolved here; a sanction created here is instance-wide. Reports whose subject is the caller return &#x60;404&#x60;. 
     * Responses:
     *  - 200: Report resolved.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param reportId 
     * @param resolveReportRequest 
     * @return [Report]
     */
    @POST("admin/reports/{reportId}/resolve")
    suspend fun adminResolveReport(@Path("reportId") reportId: java.util.UUID, @Body resolveReportRequest: ResolveReportRequest): Response<Report>

    /**
     * POST admin/dormitories/{dormitoryId}/restore
     * Restore a deleted dormitory
     * Restores the dormitory record. Memberships ended by the deletion are not restored; assign an administrator afterwards.
     * Responses:
     *  - 200: Dormitory restored.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [AdminDormitory]
     */
    @POST("admin/dormitories/{dormitoryId}/restore")
    suspend fun adminRestoreDormitory(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<AdminDormitory>

    /**
     * DELETE admin/api-keys/{apiKeyId}
     * Revoke any API key
     * 
     * Responses:
     *  - 204: API key revoked.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param apiKeyId 
     * @return [Unit]
     */
    @DELETE("admin/api-keys/{apiKeyId}")
    suspend fun adminRevokeApiKey(@Path("apiKeyId") apiKeyId: java.util.UUID): Response<Unit>

    /**
     * POST admin/sanctions/{sanctionId}/revoke
     * Lift any sanction
     * 
     * Responses:
     *  - 200: Sanction lifted.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param sanctionId 
     * @param revokeSanctionRequest 
     * @return [Sanction]
     */
    @POST("admin/sanctions/{sanctionId}/revoke")
    suspend fun adminRevokeSanction(@Path("sanctionId") sanctionId: java.util.UUID, @Body revokeSanctionRequest: RevokeSanctionRequest): Response<Sanction>

    /**
     * PATCH admin/users/{userId}
     * Grant or revoke global administrator rights
     * The last global administrator cannot be demoted (&#x60;409 last_admin&#x60;). Every grant or revocation is audit-logged and notifies all global administrators (&#x60;admin.oversight&#x60;). A user demoted within the last 30 days stays protected like a global administrator (no reset tokens, no sanctions), so a demotion cannot be used to take over or ban a peer. 
     * Responses:
     *  - 200: Updated user.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param userId 
     * @param adminUpdateUserRequest 
     * @return [AdminUser]
     */
    @PATCH("admin/users/{userId}")
    suspend fun adminUpdateUser(@Path("userId") userId: java.util.UUID, @Body adminUpdateUserRequest: AdminUpdateUserRequest): Response<AdminUser>

}
