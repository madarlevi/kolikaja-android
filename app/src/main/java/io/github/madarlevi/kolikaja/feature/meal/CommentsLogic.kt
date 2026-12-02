// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import java.time.Duration
import java.time.OffsetDateTime

/** Longest comment the contract accepts. */
const val COMMENT_MAX = 2000

/** The author can edit a comment for this long after posting (`409` afterwards). */
val COMMENT_EDIT_WINDOW: Duration = Duration.ofMinutes(15)

/** A comment text is valid with 1 to [COMMENT_MAX] characters after trimming. */
fun isCommentBodyValid(body: String): Boolean = body.trim().length in 1..COMMENT_MAX

/** Whether the edit button is offered: the server allows it and the 15 minutes have not passed on this clock. */
fun canEditComment(serverAllows: Boolean, createdAt: OffsetDateTime, now: OffsetDateTime): Boolean =
    serverAllows && Duration.between(createdAt, now) <= COMMENT_EDIT_WINDOW
