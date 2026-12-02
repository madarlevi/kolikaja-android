// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.Comment
import io.github.madarlevi.kolikaja.api.models.CreateCommentRequest
import io.github.madarlevi.kolikaja.api.models.UpdateCommentRequest
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CommentsState(
    val comments: List<Comment> = emptyList(),
    val nextCursor: String? = null,
    val loading: Boolean = true,
    /** The dormitory turned comments off (`403 feature_disabled`): the section is not shown. */
    val disabled: Boolean = false,
    val error: ApiError? = null,
    val busy: Boolean = false
)

/** Comments of one meal: the list with "load more", add, edit, delete. */
class CommentsViewModel(private val container: AppContainer, private val dormitoryId: UUID, private val mealId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow(CommentsState())
    val state: StateFlow<CommentsState> = mutableState.asStateFlow()
    private val errors = Channel<ApiError>(Channel.BUFFERED)
    val errorEvents = errors.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = apiCall { container.api().comments.listComments(dormitoryId, mealId) }) {
                is ApiResult.Ok -> mutableState.value = CommentsState(r.value.data, r.value.nextCursor, loading = false)
                is ApiResult.Err -> {
                    mutableState.value = CommentsState(loading = false, disabled = r.error.isFeatureDisabled(), error = r.error)
                }
            }
        }
    }

    fun loadMore() {
        val cursor = mutableState.value.nextCursor ?: return
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = apiCall { container.api().comments.listComments(dormitoryId, mealId, cursor) }) {
                is ApiResult.Ok -> mutableState.update {
                    it.copy(comments = it.comments + r.value.data, nextCursor = r.value.nextCursor, busy = false)
                }
                is ApiResult.Err -> fail(r.error)
            }
        }
    }

    /** Posts a comment; [onDone] runs when it was saved (the input is cleared then). */
    fun add(body: String, onDone: () -> Unit) = execute({
        apiCall { container.api().comments.createComment(dormitoryId, mealId, CreateCommentRequest(body.trim())) }
    }) {
        mutableState.update { s -> s.copy(comments = listOf(it) + s.comments) }
        onDone()
    }

    fun edit(comment: Comment, body: String, onDone: () -> Unit) = execute({
        apiCall { container.api().comments.updateComment(dormitoryId, comment.id, UpdateCommentRequest(body.trim())) }
    }) { updated ->
        mutableState.update { s -> s.copy(comments = s.comments.map { if (it.id == updated.id) updated else it }) }
        onDone()
    }

    fun delete(comment: Comment) {
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = apiCallNoContent { container.api().comments.deleteComment(dormitoryId, comment.id) }) {
                is ApiResult.Ok -> mutableState.update { s -> s.copy(comments = s.comments.filter { it.id != comment.id }, busy = false) }
                is ApiResult.Err -> fail(r.error)
            }
        }
    }

    private fun <T> execute(call: suspend () -> ApiResult<T>, onOk: (T) -> Unit) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Ok -> {
                    mutableState.update { it.copy(busy = false) }
                    onOk(r.value)
                }
                is ApiResult.Err -> fail(r.error)
            }
        }
    }

    private suspend fun fail(error: ApiError) {
        mutableState.update { it.copy(busy = false, disabled = it.disabled || error.isFeatureDisabled()) }
        errors.send(error)
    }
}

/** `403 feature_disabled`: the dormitory turned the feature off. */
fun ApiError.isFeatureDisabled(): Boolean = status == HTTP_FORBIDDEN && code == "feature_disabled"

private const val HTTP_FORBIDDEN = 403
