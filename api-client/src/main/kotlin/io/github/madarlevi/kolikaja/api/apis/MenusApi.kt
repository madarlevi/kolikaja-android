package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.CreateMealCategoryRequest
import io.github.madarlevi.kolikaja.api.models.CreateMenuRequest
import io.github.madarlevi.kolikaja.api.models.DayMenus
import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.MealCategory
import io.github.madarlevi.kolikaja.api.models.MealCategoryList
import io.github.madarlevi.kolikaja.api.models.Menu
import io.github.madarlevi.kolikaja.api.models.MenuImportRequest
import io.github.madarlevi.kolikaja.api.models.MenuImportResult
import io.github.madarlevi.kolikaja.api.models.MenuList
import io.github.madarlevi.kolikaja.api.models.SetStockPhotoRequest
import io.github.madarlevi.kolikaja.api.models.StockPhotoEntry
import io.github.madarlevi.kolikaja.api.models.StockPhotoSearchResult
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import io.github.madarlevi.kolikaja.api.models.UpdateMealCategoryRequest
import io.github.madarlevi.kolikaja.api.models.UpdateMenuRequest
import io.github.madarlevi.kolikaja.api.models.WeekMenus

interface MenusApi {
    /**
     * POST dormitories/{dormitoryId}/meal-categories
     * Create a meal category
     * 
     * Responses:
     *  - 201: Category created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createMealCategoryRequest 
     * @return [MealCategory]
     */
    @POST("dormitories/{dormitoryId}/meal-categories")
    suspend fun createMealCategory(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createMealCategoryRequest: CreateMealCategoryRequest): Response<MealCategory>

    /**
     * POST dormitories/{dormitoryId}/menus
     * Create a menu
     * Creates a daily menu, optionally with its meals. There can be one menu per date and meal period (&#x60;409 conflict&#x60; otherwise). New menus are drafts unless &#x60;status&#x60; is &#x60;published&#x60;. 
     * Responses:
     *  - 201: Menu created.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createMenuRequest 
     * @return [Menu]
     */
    @POST("dormitories/{dormitoryId}/menus")
    suspend fun createMenu(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createMenuRequest: CreateMenuRequest): Response<Menu>

    /**
     * DELETE dormitories/{dormitoryId}/meal-categories/{categoryId}
     * Delete a meal category
     * Meals that used the category are shown without a category afterwards.
     * Responses:
     *  - 204: Category deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param categoryId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/meal-categories/{categoryId}")
    suspend fun deleteMealCategory(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("categoryId") categoryId: java.util.UUID): Response<Unit>

    /**
     * DELETE dormitories/{dormitoryId}/menus/{menuId}
     * Delete a menu
     * Soft-deletes the menu and its meals. Ratings, comments and photos become unreachable.
     * Responses:
     *  - 204: Menu deleted.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param menuId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/menus/{menuId}")
    suspend fun deleteMenu(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("menuId") menuId: java.util.UUID): Response<Unit>

    /**
     * GET dormitories/{dormitoryId}/menus/{menuId}
     * Get a menu
     * Draft menus return &#x60;404&#x60; to members without the moderator role.
     * Responses:
     *  - 200: The menu with its meals.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param menuId 
     * @return [Menu]
     */
    @GET("dormitories/{dormitoryId}/menus/{menuId}")
    suspend fun getMenu(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("menuId") menuId: java.util.UUID): Response<Menu>


    /**
    * enum for parameter variant
    */
    @Serializable
    enum class VariantGetStockImage(val value: kotlin.String) {
        @SerialName(value = "thumb") THUMB("thumb"),
        @SerialName(value = "medium") MEDIUM("medium")
    }

    /**
     * GET dormitories/{dormitoryId}/stock-images/{imageId}/{variant}
     * Download a cached internet photo
     * Internet photos from sources other than Unsplash are downloaded once by the server and served from here after the membership check, so viewers&#39; IP addresses never reach those sources (docs/DECISIONS.md T-74). &#x60;StockPhoto.image_url&#x60; and &#x60;thumb_url&#x60; point here as same-origin relative paths. 
     * Responses:
     *  - 200: JPEG image re-encoded by the server without metadata.
     *  - 304: Not modified (matching `If-None-Match`).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param imageId 
     * @param variant &#x60;thumb&#x60; (longest edge 400 px) or &#x60;medium&#x60; (1080 px), JPEG without metadata.
     * @return [kotlin.String]
     */
    @GET("dormitories/{dormitoryId}/stock-images/{imageId}/{variant}")
    suspend fun getStockImage(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("imageId") imageId: java.util.UUID, @Path("variant") variant: kotlin.String): Response<kotlin.String>

    /**
     * GET dormitories/{dormitoryId}/stock-photos/preview
     * Preview of a search result
     * Serves the preview of a &#x60;searchStockPhotos&#x60; candidate from a source other than Unsplash: the server fetches the source&#39;s thumbnail (only from the source&#39;s own image hosts), re-encodes it without metadata and returns it, so the moderator&#39;s browser never contacts the source and the page needs no extra image hosts. The parameters come from &#x60;StockPhotoCandidate.thumb_url&#x60; and are signed by the server (&#x60;404&#x60; when the signature is wrong or older than an hour). Previews are cached by the server for an hour; downloads count against the source&#39;s request budget (&#x60;429&#x60; when used up). The signing key lives in memory: a restart invalidates links. 
     * Responses:
     *  - 200: JPEG image re-encoded by the server without metadata.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *  - 503: An external service the operation needs (for example Unsplash) cannot be reached (`service_unavailable`).
     *
     * @param dormitoryId 
     * @param u 
     * @param e 
     * @param sig 
     * @return [kotlin.String]
     */
    @GET("dormitories/{dormitoryId}/stock-photos/preview")
    suspend fun getStockPhotoPreview(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("u") u: kotlin.String, @Query("e") e: kotlin.Int, @Query("sig") sig: kotlin.String): Response<kotlin.String>

    /**
     * GET dormitories/{dormitoryId}/menus/today
     * Get today&#39;s menus
     * Published menus for the current date in the dormitory&#39;s time zone.
     * Responses:
     *  - 200: Today's menus (possibly empty).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [DayMenus]
     */
    @GET("dormitories/{dormitoryId}/menus/today")
    suspend fun getTodayMenus(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<DayMenus>

    /**
     * GET dormitories/{dormitoryId}/menus/week
     * Get the menus of a week
     * Published menus of the ISO week (Monday to Sunday) that contains &#x60;date&#x60;; default is the current week in the dormitory&#39;s time zone.
     * Responses:
     *  - 200: The week's menus, one entry per day.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param date Any date within the requested week. (optional)
     * @return [WeekMenus]
     */
    @GET("dormitories/{dormitoryId}/menus/week")
    suspend fun getWeekMenus(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("date") date: java.time.LocalDate? = null): Response<WeekMenus>

    /**
     * POST dormitories/{dormitoryId}/menus/import
     * Import menus (menu integration)
     * The main way to deliver menus: an external menu application sends the menus of one or more days (typically a week) in one request, authenticated with a dormitory API key that has the &#x60;menus:write&#x60; scope (&#x60;X-API-Key&#x60;). Moderators and administrators may call it too. The integration guide is &#x60;docs/integration/menu-api.md&#x60;.  The operation is idempotent per date and meal period: a menu that does not exist is created; an existing one gets the new title, note and status, and its meals are synchronised by name (case-insensitive): meals with the same name are updated (ratings stay attached), new names are added, meals missing from the request are removed. Categories are given by name and created when they do not exist yet. Menus of other dates are not touched. The whole request is applied in one transaction; any validation error rejects all of it (&#x60;422&#x60;, field paths such as &#x60;menus[2].meals[0].name&#x60;). Imported menus are published unless &#x60;status&#x60; is &#x60;draft&#x60;. 
     * Responses:
     *  - 200: Import applied; one result per imported menu, in request order.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param menuImportRequest 
     * @return [MenuImportResult]
     */
    @POST("dormitories/{dormitoryId}/menus/import")
    suspend fun importMenus(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body menuImportRequest: MenuImportRequest): Response<MenuImportResult>

    /**
     * GET dormitories/{dormitoryId}/meal-categories
     * List meal categories
     * 
     * Responses:
     *  - 200: Categories sorted by position.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [MealCategoryList]
     */
    @GET("dormitories/{dormitoryId}/meal-categories")
    suspend fun listMealCategories(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<MealCategoryList>

    /**
     * GET dormitories/{dormitoryId}/menus
     * List menus in a date range
     * Menus between &#x60;from&#x60; and &#x60;to&#x60; (inclusive, at most 31 days), ordered by date and meal period. Members see published menus only. &#x60;include_drafts&#x3D;true&#x60; requires the moderator role or the &#x60;menus:write&#x60; scope, otherwise &#x60;403&#x60;. 
     * Responses:
     *  - 200: Menus in the range.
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
     * @param includeDrafts Include draft menus (moderators and &#x60;menus:write&#x60; keys only). (optional, default to false)
     * @return [MenuList]
     */
    @GET("dormitories/{dormitoryId}/menus")
    suspend fun listMenus(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("from") from: java.time.LocalDate, @Query("to") to: java.time.LocalDate, @Query("include_drafts") includeDrafts: kotlin.Boolean? = false): Response<MenuList>

    /**
     * GET dormitories/{dormitoryId}/stock-photos/search
     * Search internet photo sources for a dish photo
     * Searches one internet photo source through the server (keys never reach clients) for photos a moderator can choose with &#x60;setStockPhoto&#x60;. &#x60;source&#x60; defaults to the first source enabled in the dormitory. Only photos with an accepted licence are returned (docs/DECISIONS.md T-74). Counts against the source&#39;s request budget (&#x60;429&#x60; when it is used up). &#x60;403 feature_disabled&#x60; when the source is not available or not enabled, or the dormitory turned internet photos off. 
     * Responses:
     *  - 200: Up to 30 candidates, best first.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *  - 503: An external service the operation needs (for example Unsplash) cannot be reached (`service_unavailable`).
     *
     * @param dormitoryId 
     * @param q 
     * @param source  (optional)
     * @return [StockPhotoSearchResult]
     */
    @GET("dormitories/{dormitoryId}/stock-photos/search")
    suspend fun searchStockPhotos(@Path("dormitoryId") dormitoryId: java.util.UUID, @Query("q") q: kotlin.String, @Query("source") source: StockPhotoSource? = null): Response<StockPhotoSearchResult>

    /**
     * PUT dormitories/{dormitoryId}/stock-photos
     * Choose the internet photo for a dish name
     * Sets which internet photo is shown for a dish name of this dormitory when the dish has no user photo: &#x60;mode: photo&#x60; with &#x60;source&#x60; and &#x60;source_id&#x60; from &#x60;searchStockPhotos&#x60; (&#x60;mode: unsplash&#x60; with &#x60;unsplash_id&#x60; is kept for older clients), turns internet photos off for that name (&#x60;none&#x60;) or lets the server choose again (&#x60;auto&#x60;, optionally with &#x60;search_words&#x60; that replace the automatic search words for this dish; &#x60;null&#x60; clears them). The server checks that the photo exists, has an accepted licence and loads before saving it; photos of sources other than Unsplash are downloaded once, re-encoded without metadata and served by &#x60;getStockImage&#x60; (docs/DECISIONS.md T-74). The dish name must belong to a dish on this dormitory&#39;s menus (&#x60;422&#x60;, field &#x60;dish_name&#x60;, &#x60;invalid_value&#x60;). &#x60;403 feature_disabled&#x60; when the source is not available on the instance or not enabled in the dormitory, or internet photos are off; &#x60;429&#x60; when the source&#39;s request budget is used up; &#x60;503 service_unavailable&#x60; when the source cannot be reached. 
     * Responses:
     *  - 200: The entry for the dish name.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *  - 503: An external service the operation needs (for example Unsplash) cannot be reached (`service_unavailable`).
     *
     * @param dormitoryId 
     * @param setStockPhotoRequest 
     * @return [StockPhotoEntry]
     */
    @PUT("dormitories/{dormitoryId}/stock-photos")
    suspend fun setStockPhoto(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body setStockPhotoRequest: SetStockPhotoRequest): Response<StockPhotoEntry>

    /**
     * PATCH dormitories/{dormitoryId}/meal-categories/{categoryId}
     * Update a meal category
     * 
     * Responses:
     *  - 200: Updated category.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param categoryId 
     * @param updateMealCategoryRequest 
     * @return [MealCategory]
     */
    @PATCH("dormitories/{dormitoryId}/meal-categories/{categoryId}")
    suspend fun updateMealCategory(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("categoryId") categoryId: java.util.UUID, @Body updateMealCategoryRequest: UpdateMealCategoryRequest): Response<MealCategory>

    /**
     * PATCH dormitories/{dormitoryId}/menus/{menuId}
     * Update or publish a menu
     * Setting &#x60;status&#x60; to &#x60;published&#x60; publishes the menu; &#x60;draft&#x60; unpublishes it.
     * Responses:
     *  - 200: Updated menu.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 409: The request conflicts with the current state: `already_exists`, `already_member`, `already_reported`, `last_admin`, `rating_closed`, `upload_missing` or `conflict`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param menuId 
     * @param updateMenuRequest 
     * @return [Menu]
     */
    @PATCH("dormitories/{dormitoryId}/menus/{menuId}")
    suspend fun updateMenu(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("menuId") menuId: java.util.UUID, @Body updateMenuRequest: UpdateMenuRequest): Response<Menu>

}
