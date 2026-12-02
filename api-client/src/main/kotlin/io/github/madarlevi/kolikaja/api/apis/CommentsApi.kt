package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.Comment
import io.github.madarlevi.kolikaja.api.models.CommentPage
import io.github.madarlevi.kolikaja.api.models.CreateCommentRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.UpdateCommentRequest

interface CommentsApi {
    /**
     * POST dormitories/{dormitoryId}/meals/{mealId}/comments
     * Comment on a meal
     * Only on published meals, at any time (no rating window). Plain text, 1–2000 characters after trimming. Returns &#x60;403 feature_disabled&#x60; when the dormitory turned comments off and &#x60;403 suspended&#x60; for suspended users. Earlier commenters of the meal are notified (&#x60;comment.created&#x60;, grouped per meal while unread). 
     * Responses:
     *  - 201: Comment created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @param createCommentRequest 
     * @return [Comment]
     */
    @POST("dormitories/{dormitoryId}/meals/{mealId}/comments")
    suspend fun createComment(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Body createCommentRequest: CreateCommentRequest): Response<Comment>

    /**
     * DELETE dormitories/{dormitoryId}/comments/{commentId}
     * Delete a comment
     * The author can delete their own comment. Moderators can remove comments of members ranked below them; the removal is audit-logged and the author is notified (&#x60;moderation.content_removed&#x60;). 
     * Responses:
     *  - 204: Comment deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param commentId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/comments/{commentId}")
    suspend fun deleteComment(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("commentId") commentId: java.util.UUID): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}/meals/{mealId}/comments
     * List comments of a meal
     * Newest first. Only for meals the caller can see (published menus; moderators also drafts). An empty page when the dormitory turned comments off (docs/DECISIONS.md T-73). 
     * Responses:
     *  - 200: A page of comments.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [CommentPage]
     */
    @GET("dormitories/{dormitoryId}/meals/{mealId}/comments")
    suspend fun listComments(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<CommentPage>

    /**
     * PATCH dormitories/{dormitoryId}/comments/{commentId}
     * Edit my comment
     * Only the author can edit, within 15 minutes of posting (&#x60;409 conflict&#x60; later); other members receive &#x60;403&#x60;. &#x60;403 feature_disabled&#x60; when comments are off. 
     * Responses:
     *  - 200: Updated comment.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param commentId 
     * @param updateCommentRequest 
     * @return [Comment]
     */
    @PATCH("dormitories/{dormitoryId}/comments/{commentId}")
    suspend fun updateComment(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("commentId") commentId: java.util.UUID, @Body updateCommentRequest: UpdateCommentRequest): Response<Comment>

}
