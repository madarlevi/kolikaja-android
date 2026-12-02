// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall

/** What the app needs to know about the selected dormitory: the user's role there and its time zone. */
data class DormitoryInfo(val role: DormitoryRole? = null, val timezone: String? = null)

suspend fun loadDormitoryInfo(container: AppContainer, dormitoryId: String): DormitoryInfo {
    val id = runCatching { java.util.UUID.fromString(dormitoryId) }.getOrNull() ?: return DormitoryInfo()
    return when (val r = apiCall { container.api().dormitories.getDormitory(id) }) {
        is ApiResult.Ok -> DormitoryInfo(r.value.myMembership?.role, r.value.timezone)
        is ApiResult.Err -> DormitoryInfo()
    }
}
