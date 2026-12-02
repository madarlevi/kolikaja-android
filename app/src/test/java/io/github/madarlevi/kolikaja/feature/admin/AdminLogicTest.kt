// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource.OPENVERSE
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource.PEXELS
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource.PIXABAY
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource.UNSPLASH
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource.WIKIMEDIA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminLogicTest {
    @Test
    fun moveUpSwapsWithThePreviousSource() {
        assertEquals(listOf(PEXELS, UNSPLASH, WIKIMEDIA), moveSource(listOf(UNSPLASH, PEXELS, WIKIMEDIA), PEXELS, -1))
    }

    @Test
    fun moveDownSwapsWithTheNextSource() {
        assertEquals(listOf(PEXELS, UNSPLASH, WIKIMEDIA), moveSource(listOf(UNSPLASH, PEXELS, WIKIMEDIA), UNSPLASH, 1))
    }

    @Test
    fun movingPastTheEndsOrAnUnknownSourceChangesNothing() {
        val order = listOf(UNSPLASH, PEXELS)
        assertEquals(order, moveSource(order, UNSPLASH, -1))
        assertEquals(order, moveSource(order, PEXELS, 1))
        assertEquals(order, moveSource(order, PIXABAY, 1))
    }

    @Test
    fun checkingAppendsAndUncheckingRemoves() {
        assertEquals(listOf(UNSPLASH, PEXELS), toggleSource(listOf(UNSPLASH), PEXELS, checked = true))
        assertEquals(listOf(PEXELS), toggleSource(listOf(UNSPLASH, PEXELS), UNSPLASH, checked = false))
        assertEquals(listOf(PEXELS, UNSPLASH), toggleSource(listOf(UNSPLASH, PEXELS), UNSPLASH, checked = true))
        assertEquals(emptyList<Nothing>(), toggleSource(listOf(UNSPLASH), UNSPLASH, checked = false))
    }

    @Test
    fun rowsListUsedSourcesInOrderThenTheOtherAvailableOnes() {
        val rows = sourceRows(listOf(PEXELS, UNSPLASH), listOf(UNSPLASH, WIKIMEDIA, PEXELS))
        assertEquals(listOf(SourceRow(PEXELS, true), SourceRow(UNSPLASH, true), SourceRow(WIKIMEDIA, false)), rows)
    }

    @Test
    fun rowsNeverOfferSourcesTheInstanceDoesNotHave() {
        val rows = sourceRows(listOf(OPENVERSE, UNSPLASH), listOf(UNSPLASH))
        assertEquals(listOf(SourceRow(UNSPLASH, true)), rows)
    }

    @Test
    fun onlyModeratorsAndAdministratorsAreStaff() {
        assertTrue(DormitoryRole.ADMIN.isStaff())
        assertTrue(DormitoryRole.MODERATOR.isStaff())
        assertFalse(DormitoryRole.MEMBER.isStaff())
        assertFalse((null as DormitoryRole?).isStaff())
    }

    @Test
    fun onlyAdministratorsChangeRolesOfOthers() {
        assertTrue(canChangeRole(DormitoryRole.ADMIN, DormitoryRole.MEMBER, isSelf = false))
        assertTrue(canChangeRole(DormitoryRole.ADMIN, DormitoryRole.MODERATOR, isSelf = false))
        assertFalse(canChangeRole(DormitoryRole.ADMIN, DormitoryRole.ADMIN, isSelf = false))
        assertFalse(canChangeRole(DormitoryRole.ADMIN, DormitoryRole.MEMBER, isSelf = true))
        assertFalse(canChangeRole(DormitoryRole.MODERATOR, DormitoryRole.MEMBER, isSelf = false))
        assertEquals(DormitoryRole.MODERATOR, toggledRole(DormitoryRole.MEMBER))
        assertEquals(DormitoryRole.MEMBER, toggledRole(DormitoryRole.MODERATOR))
    }

    @Test
    fun removalFollowsTheRoleHierarchy() {
        assertTrue(canRemoveMember(DormitoryRole.MODERATOR, DormitoryRole.MEMBER, isSelf = false))
        assertFalse(canRemoveMember(DormitoryRole.MODERATOR, DormitoryRole.MODERATOR, isSelf = false))
        assertFalse(canRemoveMember(DormitoryRole.MODERATOR, DormitoryRole.ADMIN, isSelf = false))
        assertTrue(canRemoveMember(DormitoryRole.ADMIN, DormitoryRole.MODERATOR, isSelf = false))
        assertFalse(canRemoveMember(DormitoryRole.ADMIN, DormitoryRole.ADMIN, isSelf = false))
        assertFalse(canRemoveMember(DormitoryRole.ADMIN, DormitoryRole.MEMBER, isSelf = true))
        assertFalse(canRemoveMember(DormitoryRole.MEMBER, DormitoryRole.MEMBER, isSelf = false))
        assertFalse(canRemoveMember(null, DormitoryRole.MEMBER, isSelf = false))
    }
}
