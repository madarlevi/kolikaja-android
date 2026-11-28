package io.github.madarlevi.kolikaja.api.apis

import io.github.madarlevi.kolikaja.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.madarlevi.kolikaja.api.models.Error
import io.github.madarlevi.kolikaja.api.models.Health
import io.github.madarlevi.kolikaja.api.models.InstanceMeta

interface MetaApi {
    /**
     * GET meta
     * Get instance information
     * Public information about this KoliKaja instance. Clients show &#x60;source_code_url&#x60; in their About / Legal screen. Operators who run a modified version must set it to the source of that version (see the AGPL-3.0 notes in docs/ARCHITECTURE.md). 
     * Responses:
     *  - 200: Instance information.
     *  - 429: Rate limit exceeded (`rate_limited`).
     *
     * @return [InstanceMeta]
     */
    @GET("meta")
    suspend fun getInstanceMeta(): Response<InstanceMeta>

    /**
     * GET healthz
     * Liveness probe
     * Returns 200 while the process is running. Does not check dependencies.
     * Responses:
     *  - 200: The process is running.
     *
     * @return [Health]
     */
    @GET("healthz")
    suspend fun getLiveness(): Response<Health>

    /**
     * GET readyz
     * Readiness probe
     * Returns 200 when the database and object storage are reachable, otherwise 503.
     * Responses:
     *  - 200: Ready to serve traffic.
     *  - 503: A dependency is unavailable.
     *
     * @return [Health]
     */
    @GET("readyz")
    suspend fun getReadiness(): Response<Health>

}
