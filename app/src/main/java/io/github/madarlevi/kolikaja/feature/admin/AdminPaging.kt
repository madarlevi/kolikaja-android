// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.ui.Loadable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One page of a cursor-paged list. */
data class Page<T>(val items: List<T>, val next: String?)

/** Loads the page after the cursor (null: the first page). */
typealias Fetcher<T> = suspend (String?) -> ApiResult<Page<T>>

data class PagedState<T>(val items: Loadable<List<T>> = Loadable.Loading, val next: String? = null, val busy: Boolean = false)

/** A cursor-paged list with "load more" and actions that change single items; the admin lists are built on it. */
open class PagedViewModel<T>(private val fetch: Fetcher<T>) : ViewModel() {
    private val mutableState = MutableStateFlow(PagedState<T>())
    val state: StateFlow<PagedState<T>> = mutableState.asStateFlow()
    private val errors = Channel<ApiError>(Channel.BUFFERED)
    val errorEvents = errors.receiveAsFlow()

    init {
        reload()
    }

    fun reload() {
        mutableState.value = PagedState()
        viewModelScope.launch {
            mutableState.value = when (val r = fetch(null)) {
                is ApiResult.Ok -> PagedState(Loadable.Ready(r.value.items), r.value.next)
                is ApiResult.Err -> PagedState(Loadable.Failed(r.error))
            }
        }
    }

    fun more() {
        val current = mutableState.value
        val items = (current.items as? Loadable.Ready)?.value ?: return
        val cursor = current.next ?: return
        if (current.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = fetch(cursor)) {
                is ApiResult.Ok -> mutableState.value = PagedState(Loadable.Ready(items + r.value.items), r.value.next)
                is ApiResult.Err -> fail(r.error)
            }
        }
    }

    /** Runs [call]; on success [transform] turns the list and the answer into the new list. */
    fun <R : Any> act(call: suspend () -> ApiResult<R>, transform: (List<T>, R) -> List<T>) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Ok -> mutableState.update { s ->
                    val list = (s.items as? Loadable.Ready)?.value ?: emptyList()
                    s.copy(items = Loadable.Ready(transform(list, r.value)), busy = false)
                }
                is ApiResult.Err -> fail(r.error)
            }
        }
    }

    private suspend fun fail(error: ApiError) {
        mutableState.update { it.copy(busy = false) }
        errors.send(error)
    }
}
