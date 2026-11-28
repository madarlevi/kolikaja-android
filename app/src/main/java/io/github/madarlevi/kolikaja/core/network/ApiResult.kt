// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response
import java.io.IOException

/** A field error from a 422 response. */
data class FieldError(val field: String, val reason: String)

/** A failed API call, mapped from the error envelope of the KoliKaja API. */
data class ApiError(
    val kind: Kind,
    val status: Int = 0,
    val code: String? = null,
    val requestId: String? = null,
    val fields: List<FieldError> = emptyList()
) {
    enum class Kind { NETWORK, HTTP, UNEXPECTED }

    fun reasonFor(field: String): String? = fields.firstOrNull { it.field == field }?.reason

    companion object {
        val network = ApiError(Kind.NETWORK)
        val unexpected = ApiError(Kind.UNEXPECTED)
    }
}

/** Result of an API call. */
sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>

    data class Err(val error: ApiError) : ApiResult<Nothing>
}

private val errorJson = Json { ignoreUnknownKeys = true }

/** Parses `{"error":{"code","message","details":[{"field","reason"}],"request_id"}}`. */
fun parseApiError(status: Int, body: String?): ApiError {
    val root = body?.let { runCatching { errorJson.parseToJsonElement(it).jsonObject }.getOrNull() }
    val error = root?.get("error") as? JsonObject ?: return ApiError(ApiError.Kind.HTTP, status)
    val fields = runCatching {
        error["details"]?.jsonArray?.mapNotNull { element ->
            val detail = element.jsonObject
            val field = detail["field"]?.jsonPrimitive?.contentOrNull
            val reason = detail["reason"]?.jsonPrimitive?.contentOrNull
            if (field != null && reason != null) FieldError(field, reason) else null
        }
    }.getOrNull().orEmpty()
    return ApiError(
        kind = ApiError.Kind.HTTP,
        status = status,
        code = error["code"]?.jsonPrimitive?.contentOrNull,
        requestId = error["request_id"]?.jsonPrimitive?.contentOrNull,
        fields = fields
    )
}

/** Runs a Retrofit call and maps the outcome. [onBody] converts the successful body. */
suspend fun <B, T> apiCall(block: suspend () -> Response<B>, onBody: (B?) -> T?): ApiResult<T> = try {
    val response = block()
    if (response.isSuccessful) {
        onBody(response.body())?.let { ApiResult.Ok(it) } ?: ApiResult.Err(ApiError.unexpected)
    } else {
        ApiResult.Err(parseApiError(response.code(), response.errorBody()?.string()))
    }
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Err(ApiError.network)
} catch (e: SerializationException) {
    ApiResult.Err(ApiError.unexpected)
} catch (e: IllegalArgumentException) {
    ApiResult.Err(ApiError.unexpected)
}

/** A call whose successful body is required. */
suspend fun <T : Any> apiCall(block: suspend () -> Response<T>): ApiResult<T> = apiCall(block) { it }

/** A call without a response body (204). */
suspend fun apiCallNoContent(block: suspend () -> Response<Unit>): ApiResult<Unit> = apiCall(block) { }
