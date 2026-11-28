package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.ApiKeyCreated
import io.github.madarlevi.kolikaja.api.models.ApiKeyList
import io.github.madarlevi.kolikaja.api.models.CreateApiKeyRequest
import io.github.madarlevi.kolikaja.api.models.Error

interface ApiKeysApi {
    /**
     * POST dormitories/{dormitoryId}/api-keys
     * Create an API key for the dormitory
     * The full key is returned only in this response; only its SHA-256 hash is stored. The key acts only on this dormitory and only within its scopes. Allowed scopes: &#x60;menus:read&#x60;, &#x60;menus:write&#x60;, &#x60;stats:read&#x60;, &#x60;announcements:write&#x60;, &#x60;dormitories:read&#x60;. 
     * Responses:
     *  - 201: API key created; `key` is shown once.
     *  - 400: Malformed request: invalid JSON, unknown fields, wrong parameter format, unsupported content type (`bad_request`), or more than one kind of credential (`ambiguous_credentials`). 
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 422: Well-formed request that breaks validation rules (`validation_failed`, or `image_rejected` for uploads).
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param createApiKeyRequest 
     * @return [ApiKeyCreated]
     */
    @POST("dormitories/{dormitoryId}/api-keys")
    suspend fun createDormitoryApiKey(@Path("dormitoryId") dormitoryId: java.util.UUID, @Body createApiKeyRequest: CreateApiKeyRequest): Response<ApiKeyCreated>

    /**
     * GET dormitories/{dormitoryId}/api-keys
     * List API keys of the dormitory
     * 
     * Responses:
     *  - 200: API keys (secrets are never returned).
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @return [ApiKeyList]
     */
    @GET("dormitories/{dormitoryId}/api-keys")
    suspend fun listDormitoryApiKeys(@Path("dormitoryId") dormitoryId: java.util.UUID): Response<ApiKeyList>

    /**
     * DELETE dormitories/{dormitoryId}/api-keys/{apiKeyId}
     * Revoke an API key
     * 
     * Responses:
     *  - 204: API key revoked.
     *  - 401: Missing, invalid or expired credentials (`unauthenticated`), wrong login data (`invalid_credentials`), unknown or used one-time token (`invalid_token`), or revoked session (`session_revoked`). Clients try one refresh, then send the user to the login screen. 
     *  - 403: Authenticated but not allowed: missing role or scope (`forbidden`), missing or invalid CSRF token or disallowed `Origin` (`csrf_failed`), read-only because of a suspension (`suspended`), banned from the dormitory (`banned`), banned account (`account_banned`), feature turned off by the dormitory (`feature_disabled`), or invitation needed (`invitation_required`). 
     *  - 404: The resource does not exist or the caller may not know that it exists (for example a resource of a dormitory the caller is not a member of). Invalid invitation codes return `invitation_invalid`. 
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @param dormitoryId 
     * @param apiKeyId 
     * @return [Unit]
     */
    @DELETE("dormitories/{dormitoryId}/api-keys/{apiKeyId}")
    suspend fun revokeDormitoryApiKey(@Path("dormitoryId") dormitoryId: java.util.UUID, @Path("apiKeyId") apiKeyId: java.util.UUID): Response<Unit>

}
