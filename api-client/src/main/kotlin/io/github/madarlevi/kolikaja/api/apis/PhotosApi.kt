package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CurrentUser
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.Photo
import io.github.madarlevi.kolikaja.api.models.PhotoPage
import io.github.madarlevi.kolikaja.api.models.PhotoUploadTicket
import io.github.madarlevi.kolikaja.api.models.UploadRequest
import io.github.madarlevi.kolikaja.api.models.UploadTicket

interface PhotosApi {
    /**
     * POST me/avatar/uploads/{uploadId}/complete
     * Finish a profile picture upload
     * Validates the uploaded file (magic bytes, size, dimensions), re-encodes it without metadata and makes it the current profile picture. A rejected image returns &#x60;422 image_rejected&#x60;. 
     * Responses:
     *  - 200: Profile picture updated.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param uploadId The &#x60;upload_id&#x60; returned by &#x60;createAvatarUpload&#x60;.
     * @return [CurrentUser]
     */
    @POST("me/avatar/uploads/{uploadId}/complete")
    suspend fun completeAvatarUpload(@Path("uploadId") uploadId: java.util.UUID): Response<CurrentUser>

    /**
     * POST dormitories/{dormitoryId}/photos/{photoId}/complete
     * Finish a meal photo upload
     * Validates the uploaded object (magic bytes, size, pixel dimensions), re-encodes it without any metadata (EXIF, GPS) and creates the &#x60;thumb&#x60;, &#x60;medium&#x60; and &#x60;large&#x60; variants. Only the uploader can complete. A missing upload returns &#x60;409 upload_missing&#x60;; a rejected image &#x60;422 image_rejected&#x60;. 
     * Responses:
     *  - 200: Photo ready.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param photoId 
     * @return [Photo]
     */
    @POST("dormitories/{dormitoryId}/photos/{photoId}/complete")
    suspend fun completePhotoUpload(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("photoId") photoId: java.util.UUID): Response<Photo>

    /**
     * POST me/avatar/uploads
     * Start a profile picture upload
     * Returns a presigned POST policy for direct upload to object storage. The client sends a &#x60;multipart/form-data&#x60; POST to &#x60;upload.url&#x60; with every entry of &#x60;upload.fields&#x60; followed by the file in the field named &#x60;file&#x60;. Then it calls the complete operation. 
     * Responses:
     *  - 201: Upload ticket.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param uploadRequest 
     * @return [UploadTicket]
     */
    @POST("me/avatar/uploads")
    suspend fun createAvatarUpload(@Body uploadRequest: UploadRequest): Response<UploadTicket>

    /**
     * POST dormitories/{dormitoryId}/meals/{mealId}/photos
     * Start a meal photo upload
     * Returns a presigned POST policy for direct upload to object storage, limited to the declared content type and size and valid for a few minutes. Same availability rules as ratings (&#x60;409 rating_closed&#x60;); &#x60;403 feature_disabled&#x60; when photos are turned off. 
     * Responses:
     *  - 201: Upload ticket.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @param uploadRequest 
     * @return [PhotoUploadTicket]
     */
    @POST("dormitories/{dormitoryId}/meals/{mealId}/photos")
    suspend fun createPhotoUpload(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Body uploadRequest: UploadRequest): Response<PhotoUploadTicket>

    /**
     * DELETE me/avatar
     * Remove my profile picture
     * 
     * Responses:
     *  - 204: Profile picture removed.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [Unit]
     */
    @DELETE("me/avatar")
    suspend fun deleteMyAvatar(): Response<Unit>

    /**
     * DELETE dormitories/{dormitoryId}/photos/{photoId}
     * Delete a photo
     * The uploader can delete their own photo; moderators can remove any photo (audit-logged, the uploader is notified). Stored image objects are deleted. 
     * Responses:
     *  - 204: Photo deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param photoId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/photos/{photoId}")
    suspend fun deletePhoto(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("photoId") photoId: java.util.UUID): Response<Unit>


    /**
    * enum for parameter variant
    */
    @Serializable
    enum class VariantGetAvatarImage(val value: kotlin.String) {
        @SerialName(value = "small") SMALL("small"),
        @SerialName(value = "medium") MEDIUM("medium")
    }

    /**
     * GET avatars/{avatarId}/images/{variant}
     * Download a profile picture
     * Visible to the owner and to users who share at least one active dormitory membership with the owner; everyone else receives &#x60;404&#x60;. The content of an avatar ID never changes, so the response is cacheable as immutable private content. 
     * Responses:
     *  - 200: JPEG image re-encoded by the server without metadata.
     *  - 304: Not modified (matching `If-None-Match`).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param avatarId 
     * @param variant &#x60;small&#x60; (128 px square) or &#x60;medium&#x60; (512 px square).
     * @return [kotlin.String]
     */
    @GET("avatars/{avatarId}/images/{variant}")
    suspend fun getAvatarImage(@Path("avatarId") avatarId: java.util.UUID, @Path("variant") variant: kotlin.String): Response<kotlin.String>

    /**
     * GET dormitories/{dormitoryId}/photos/{photoId}
     * Get photo metadata
     * 
     * Responses:
     *  - 200: The photo.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param photoId 
     * @return [Photo]
     */
    @GET("dormitories/{dormitoryId}/photos/{photoId}")
    suspend fun getPhoto(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("photoId") photoId: java.util.UUID): Response<Photo>


    /**
    * enum for parameter variant
    */
    @Serializable
    enum class VariantGetPhotoImage(val value: kotlin.String) {
        @SerialName(value = "thumb") THUMB("thumb"),
        @SerialName(value = "medium") MEDIUM("medium"),
        @SerialName(value = "large") LARGE("large")
    }

    /**
     * GET dormitories/{dormitoryId}/photos/{photoId}/images/{variant}
     * Download a meal photo
     * Served by the API after the membership check; storage credentials and URLs are never exposed.
     * Responses:
     *  - 200: JPEG image re-encoded by the server without metadata.
     *  - 304: Not modified (matching `If-None-Match`).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param photoId 
     * @param variant &#x60;thumb&#x60; (longest edge 320 px), &#x60;medium&#x60; (1024 px) or &#x60;large&#x60; (2048 px).
     * @return [kotlin.String]
     */
    @GET("dormitories/{dormitoryId}/photos/{photoId}/images/{variant}")
    suspend fun getPhotoImage(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("photoId") photoId: java.util.UUID, @Path("variant") variant: kotlin.String): Response<kotlin.String>

    /**
     * GET dormitories/{dormitoryId}/photos
     * Photo gallery of the dormitory
     * 
     * Responses:
     *  - 200: A page of photos (newest first).
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [PhotoPage]
     */
    @GET("dormitories/{dormitoryId}/photos")
    suspend fun listDormitoryPhotos(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<PhotoPage>

    /**
     * GET dormitories/{dormitoryId}/meals/{mealId}/photos
     * List photos of a meal
     * 
     * Responses:
     *  - 200: A page of photos (newest first).
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @param cursor Opaque cursor from &#x60;next_cursor&#x60; of the previous page. (optional)
     * @param limit Page size. (optional, default to 20)
     * @return [PhotoPage]
     */
    @GET("dormitories/{dormitoryId}/meals/{mealId}/photos")
    suspend fun listMealPhotos(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Query("cursor") cursor: kotlin.String? = null, @Query("limit") limit: kotlin.Int? = 20): Response<PhotoPage>

}
