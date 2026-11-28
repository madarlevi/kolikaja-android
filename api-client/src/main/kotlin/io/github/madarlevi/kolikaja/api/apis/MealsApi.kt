package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CreateMealRequest
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.MealStats
import io.github.madarlevi.kolikaja.api.models.RatingRequest
import io.github.madarlevi.kolikaja.api.models.RatingResult
import io.github.madarlevi.kolikaja.api.models.RecommendationRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationResult
import io.github.madarlevi.kolikaja.api.models.UpdateMealRequest

interface MealsApi {
    /**
     * POST dormitories/{dormitoryId}/menus/{menuId}/meals
     * Add a meal to a menu
     * 
     * Responses:
     *  - 201: Meal created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param menuId 
     * @param createMealRequest 
     * @return [MealDetail]
     */
    @POST("dormitories/{dormitoryId}/menus/{menuId}/meals")
    suspend fun createMeal(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("menuId") menuId: java.util.UUID, @Body createMealRequest: CreateMealRequest): Response<MealDetail>

    /**
     * DELETE dormitories/{dormitoryId}/meals/{mealId}
     * Delete a meal
     * 
     * Responses:
     *  - 204: Meal deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/meals/{mealId}")
    suspend fun deleteMeal(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID): Response<Unit>

    /**
     * DELETE dormitories/{dormitoryId}/meals/{mealId}/my-rating
     * Delete my rating
     * 
     * Responses:
     *  - 204: Rating deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/meals/{mealId}/my-rating")
    suspend fun deleteMyRating(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID): Response<Unit>

    /**
     * DELETE dormitories/{dormitoryId}/meals/{mealId}/my-recommendation
     * Withdraw my recommendation
     * 
     * Responses:
     *  - 204: Recommendation withdrawn.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/meals/{mealId}/my-recommendation")
    suspend fun deleteMyRecommendation(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}/meals/{mealId}
     * Get meal details
     * Includes full statistics and the caller&#39;s own rating and recommendation.
     * Responses:
     *  - 200: The meal.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @return [MealDetail]
     */
    @GET("dormitories/{dormitoryId}/meals/{mealId}")
    suspend fun getMeal(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID): Response<MealDetail>

    /**
     * GET dormitories/{dormitoryId}/meals/{mealId}/stats
     * Get meal statistics
     * Average, count and distribution of ratings, trusted reviewer average and recommendation counts.
     * Responses:
     *  - 200: Meal statistics.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @return [MealStats]
     */
    @GET("dormitories/{dormitoryId}/meals/{mealId}/stats")
    suspend fun getMealStats(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID): Response<MealStats>

    /**
     * PUT dormitories/{dormitoryId}/meals/{mealId}/my-rating
     * Rate a meal or change my rating
     * Creates the caller&#39;s rating (201) or replaces its value (200). One active rating per user and meal is enforced by the database. Rating is possible only for published meals from the menu date on and within the dormitory&#39;s rating window (&#x60;409 rating_closed&#x60; otherwise). Suspended users receive &#x60;403 suspended&#x60;. 
     * Responses:
     *  - 200: Rating updated.
     *  - 201: Rating created.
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
     * @param ratingRequest 
     * @return [RatingResult]
     */
    @PUT("dormitories/{dormitoryId}/meals/{mealId}/my-rating")
    suspend fun putMyRating(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Body ratingRequest: RatingRequest): Response<RatingResult>

    /**
     * PUT dormitories/{dormitoryId}/meals/{mealId}/my-recommendation
     * Recommend or warn about a meal
     * Sets the caller&#39;s recommendation, independent of the numeric rating. Same availability rules as ratings (&#x60;409 rating_closed&#x60;). 
     * Responses:
     *  - 200: Recommendation updated.
     *  - 201: Recommendation created.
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
     * @param recommendationRequest 
     * @return [RecommendationResult]
     */
    @PUT("dormitories/{dormitoryId}/meals/{mealId}/my-recommendation")
    suspend fun putMyRecommendation(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Body recommendationRequest: RecommendationRequest): Response<RecommendationResult>

    /**
     * PATCH dormitories/{dormitoryId}/meals/{mealId}
     * Update a meal
     * 
     * Responses:
     *  - 200: Updated meal.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param mealId 
     * @param updateMealRequest 
     * @return [MealDetail]
     */
    @PATCH("dormitories/{dormitoryId}/meals/{mealId}")
    suspend fun updateMeal(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("mealId") mealId: java.util.UUID, @Body updateMealRequest: UpdateMealRequest): Response<MealDetail>

}
