// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.server

import org.junit.Assert.assertEquals
import org.junit.Test

class ServerMetaTest {
    @Test
    fun setupRequiredMetaNeedsSetup() {
        assertEquals(MetaCheck.NEEDS_SETUP, classifyMeta(apiV1 = true, setupRequired = true))
    }

    @Test
    fun configuredServerIsReady() {
        assertEquals(MetaCheck.READY, classifyMeta(apiV1 = true, setupRequired = false))
    }

    @Test
    fun otherApiVersionIsNotKolikaja() {
        assertEquals(MetaCheck.NOT_KOLIKAJA, classifyMeta(apiV1 = false, setupRequired = true))
    }
}
