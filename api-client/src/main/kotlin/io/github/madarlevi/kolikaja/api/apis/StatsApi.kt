package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.DormitoryStats
import io.github.madarlevi.kolikaja.api.models.Error

interface StatsApi {
    /**
     * GET dormitories/{dormitoryId}/stats
     * Community statistics
     * Aggregates over published meals served between &#x60;from&#x60; and &#x60;to&#x60; (inclusive, at most 366 days). Rankings only include meals with at least &#x60;min_ratings&#x60; ratings. No individual ratings are exposed. 
     * Responses:
     *  - 200: Statistics.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param from First date of the range (inclusive), in the dormitory time zone.
     * @param to Last date of the range (inclusive), in the dormitory time zone.
     * @param minRatings  (optional, default to 3)
     * @return [DormitoryStats]
     */
    @GET("dormitories/{dormitoryId}/stats")
    suspend fun getDormitoryStats(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("from") from: java.time.LocalDate, @Query("to") to: java.time.LocalDate, @Query("min_ratings") minRatings: kotlin.Int? = 3): Response<DormitoryStats>

}
