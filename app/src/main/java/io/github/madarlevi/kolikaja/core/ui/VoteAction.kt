// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.api.models.PhotoVoteValue

/** What tapping 👍 or 👎 does. */
sealed interface VoteAction {
    data class Set(val value: PhotoVoteValue) : VoteAction

    /** Tapping the active vote again takes it back. */
    data object Clear : VoteAction
}

fun voteAction(current: PhotoVoteValue?, tapped: PhotoVoteValue): VoteAction =
    if (current == tapped) VoteAction.Clear else VoteAction.Set(tapped)

/** A user's own photos cannot be voted on (the server answers 403); the buttons are hidden. */
fun canVote(authorId: String, currentUserId: String?): Boolean =
    currentUserId == null || !authorId.equals(currentUserId, ignoreCase = true)
