package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CreateReportRequest
import io.github.madarlevi.kolikaja.api.models.CreateSanctionRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.EscalateReportRequest
import io.github.madarlevi.kolikaja.api.models.Report
import io.github.madarlevi.kolikaja.api.models.ReportPage
import io.github.madarlevi.kolikaja.api.models.ReportReceipt
import io.github.madarlevi.kolikaja.api.models.ReportStatus
import io.github.madarlevi.kolikaja.api.models.ResolveReportRequest
import io.github.madarlevi.kolikaja.api.models.RevokeSanctionRequest
import io.github.madarlevi.kolikaja.api.models.Sanction
import io.github.madarlevi.kolikaja.api.models.SanctionPage

interface ModerationApi {
    /**
     * POST dormitories/{dormitoryId}/reports
     * Report a comment, photo or user
     * A report notifies the dormitory&#39;s moderators and administrators (&#x60;moderation.report_created&#x60;). Members can report user photos and the internet photo of a meal (&#x60;stock_photo&#x60;, &#x60;target_id&#x60; &#x3D; meal id) everywhere they are shown (docs/DECISIONS.md T-71). The target must belong to this dormitory (a reported user must be an active member). One open report per reporter and target (&#x60;409 already_reported&#x60;). Users cannot report themselves or their own content. Reports whose subject is a dormitory administrator are escalated to the global administrators automatically. The reporter&#39;s identity is visible only to the people who handle the report. 
     * Responses:
     *  - 201: Report filed.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createReportRequest 
     * @return [ReportReceipt]
     */
    @POST("dormitories/{dormitoryId}/reports")
    suspend fun createReport(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createReportRequest: CreateReportRequest): Response<ReportReceipt>

    /**
     * POST dormitories/{dormitoryId}/sanctions
     * Suspend or ban a member
     * &#x60;suspension&#x60; makes the user read-only in this dormitory until &#x60;ends_at&#x60;. &#x60;ban&#x60; ends the membership and blocks rejoining until &#x60;ends_at&#x60; (or until revoked when &#x60;ends_at&#x60; is omitted). Moderators can sanction members only; administrators can also sanction moderators. &#x60;user_id&#x60; must be a current or former member of this dormitory (otherwise &#x60;404&#x60;), so the operation cannot be used to look up or pre-ban users of other dormitories. A cited &#x60;report_id&#x60; must be a report of this dormitory about this user (&#x60;422&#x60; otherwise; also enforced by the database). The user receives a moderation notification. 
     * Responses:
     *  - 201: Sanction created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createSanctionRequest 
     * @return [Sanction]
     */
    @POST("dormitories/{dormitoryId}/sanctions")
    suspend fun createSanction(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createSanctionRequest: CreateSanctionRequest): Response<Sanction>

    /**
     * POST dormitories/{dormitoryId}/reports/{reportId}/escalate
     * Escalate a report to the global administrators
     * 
     * Responses:
     *  - 200: Report escalated.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param reportId 
     * @param escalateReportRequest 
     * @return [Report]
     */
    @POST("dormitories/{dormitoryId}/reports/{reportId}/escalate")
    suspend fun escalateReport(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("reportId") reportId: java.util.UUID, @Body escalateReportRequest: EscalateReportRequest): Response<Report>

    /**
     * GET dormitories/{dormitoryId}/reports/{reportId}
     * Get a report
     * 
     * Responses:
     *  - 200: The report.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param reportId 
     * @return [Report]
     */
    @GET("dormitories/{dormitoryId}/reports/{reportId}")
    suspend fun getReport(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("reportId") reportId: java.util.UUID): Response<Report>

    /**
     * GET dormitories/{dormitoryId}/reports
     * Moderator review queue
     * Open reports oldest first; resolved reports newest first. A report is visible only to members whose role is higher than the current role of its subject (the reported user or the author of the reported content): moderators see reports about members, administrators also see reports about moderators, and reports about administrators go to the global administrators. Nobody sees reports about themselves. The same rule applies to &#x60;getReport&#x60;, &#x60;resolveReport&#x60; and &#x60;escalateReport&#x60; (&#x60;404&#x60; otherwise). 
     * Responses:
     *  - 200: A page of reports.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param status  (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [ReportPage]
     */
    @GET("dormitories/{dormitoryId}/reports")
    suspend fun listReports(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("status") status: ReportStatus? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<ReportPage>

    /**
     * GET dormitories/{dormitoryId}/sanctions
     * List sanctions of the dormitory
     * 
     * Responses:
     *  - 200: A page of sanctions.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param activeOnly Return only sanctions that are currently in force. (optional, default to true)
     * @param userId Filter by sanctioned user. (optional)
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [SanctionPage]
     */
    @GET("dormitories/{dormitoryId}/sanctions")
    suspend fun listSanctions(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("active_only") activeOnly: kotlin.Boolean? = true, @Query("user_id") userId: java.util.UUID? = null, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<SanctionPage>

    /**
     * POST dormitories/{dormitoryId}/reports/{reportId}/resolve
     * Resolve a report
     * &#x60;content_removed&#x60; removes the reported comment or photo, &#x60;user_sanctioned&#x60; creates the sanction given in &#x60;sanction&#x60;, &#x60;no_action&#x60; and &#x60;dismissed&#x60; close the report. Everything happens in one transaction together with the audit log entry. Other open reports on the same target are resolved the same way. Already resolved reports return &#x60;409 conflict&#x60;. 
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
     * @param dormitoryId 
     * @param reportId 
     * @param resolveReportRequest 
     * @return [Report]
     */
    @POST("dormitories/{dormitoryId}/reports/{reportId}/resolve")
    suspend fun resolveReport(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("reportId") reportId: java.util.UUID, @Body resolveReportRequest: ResolveReportRequest): Response<Report>

    /**
     * POST dormitories/{dormitoryId}/sanctions/{sanctionId}/revoke
     * Lift a sanction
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
     * @param dormitoryId 
     * @param sanctionId 
     * @param revokeSanctionRequest 
     * @return [Sanction]
     */
    @POST("dormitories/{dormitoryId}/sanctions/{sanctionId}/revoke")
    suspend fun revokeSanction(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("sanctionId") sanctionId: java.util.UUID, @Body revokeSanctionRequest: RevokeSanctionRequest): Response<Sanction>

}
