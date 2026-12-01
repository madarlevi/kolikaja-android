// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.PhotoVoteValue
import io.github.madarlevi.kolikaja.core.network.ApiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPhotosTest {
    private val server = "https://kolikaja.example.test"

    @Test
    fun firstTapSetsTheVote() {
        assertEquals(VoteAction.Set(PhotoVoteValue.LIKE), voteAction(null, PhotoVoteValue.LIKE))
        assertEquals(VoteAction.Set(PhotoVoteValue.DISLIKE), voteAction(null, PhotoVoteValue.DISLIKE))
    }

    @Test
    fun tappingTheActiveVoteTakesItBack() {
        assertEquals(VoteAction.Clear, voteAction(PhotoVoteValue.LIKE, PhotoVoteValue.LIKE))
        assertEquals(VoteAction.Clear, voteAction(PhotoVoteValue.DISLIKE, PhotoVoteValue.DISLIKE))
    }

    @Test
    fun tappingTheOtherButtonSwitchesTheVote() {
        assertEquals(VoteAction.Set(PhotoVoteValue.DISLIKE), voteAction(PhotoVoteValue.LIKE, PhotoVoteValue.DISLIKE))
        assertEquals(VoteAction.Set(PhotoVoteValue.LIKE), voteAction(PhotoVoteValue.DISLIKE, PhotoVoteValue.LIKE))
    }

    @Test
    fun ownPhotosCannotBeVotedOn() {
        assertFalse(canVote("0192f1a0-0000-7000-8000-000000000001", "0192f1a0-0000-7000-8000-000000000001"))
        assertFalse(canVote("0192F1A0-0000-7000-8000-000000000001", "0192f1a0-0000-7000-8000-000000000001"))
        assertTrue(canVote("0192f1a0-0000-7000-8000-000000000002", "0192f1a0-0000-7000-8000-000000000001"))
        assertTrue(canVote("0192f1a0-0000-7000-8000-000000000002", null))
    }

    @Test
    fun photoPathsResolveAgainstTheSavedServer() {
        assertEquals(
            "$server/api/v1/dormitories/d/photos/p/images/thumb",
            resolvePhotoUrl(server, "/api/v1/dormitories/d/photos/p/images/thumb")
        )
        assertEquals("$server/api/v1/x", resolvePhotoUrl(server, "$server/api/v1/x"))
    }

    @Test
    fun photoUrlsOnOtherOriginsAreRefused() {
        assertNull(resolvePhotoUrl(server, "https://evil.example.test/api/v1/x"))
        assertNull(resolvePhotoUrl(server, "http://kolikaja.example.test/api/v1/x"))
        assertNull(resolvePhotoUrl(server, "//evil.example.test/x"))
        assertNull(resolvePhotoUrl(null, "/api/v1/x"))
    }

    @Test
    fun uploadErrorCodesHaveTheirOwnMessages() {
        fun message(status: Int, code: String?) = ApiError(ApiError.Kind.HTTP, status, code).messageRes()
        assertEquals(R.string.error_feature_disabled, message(403, "feature_disabled"))
        assertEquals(R.string.error_photo_upload_blocked, message(403, "photo_upload_blocked"))
        assertEquals(R.string.error_suspended, message(403, "suspended"))
        assertEquals(R.string.error_rating_closed, message(409, "rating_closed"))
        assertEquals(R.string.error_photo_too_large, message(413, "payload_too_large"))
        assertEquals(R.string.error_photo_unsupported, message(415, "unsupported_media_type"))
        assertEquals(R.string.error_image_rejected, message(422, "image_rejected"))
        assertEquals(R.string.error_rate_limited, message(429, "rate_limited"))
        assertEquals(R.string.report_already_reported, message(409, "already_reported"))
    }

    @Test
    fun proxyRefusalsWithoutEnvelopeAreStillUnderstood() {
        assertEquals(R.string.error_photo_too_large, ApiError(ApiError.Kind.HTTP, 413).messageRes())
        assertEquals(R.string.error_photo_unsupported, ApiError(ApiError.Kind.HTTP, 415).messageRes())
        assertEquals(R.string.error_generic, ApiError(ApiError.Kind.HTTP, 502).messageRes())
    }
}
