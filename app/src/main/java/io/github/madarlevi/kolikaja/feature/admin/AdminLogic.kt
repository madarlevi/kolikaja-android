// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource

/** Moderators and administrators of the dormitory see the admin panel. */
fun DormitoryRole?.isStaff(): Boolean = this == DormitoryRole.MODERATOR || this == DormitoryRole.ADMIN

/** Only administrators change roles (the server answers 403 to moderators). */
fun canChangeRole(actor: DormitoryRole?, target: DormitoryRole, isSelf: Boolean): Boolean =
    actor == DormitoryRole.ADMIN && !isSelf && target != DormitoryRole.ADMIN

/** Members become moderators and moderators become members; administrators are not changed here. */
fun toggledRole(role: DormitoryRole): DormitoryRole =
    if (role == DormitoryRole.MEMBER) DormitoryRole.MODERATOR else DormitoryRole.MEMBER

/** Nobody can remove themselves or a user with an equal or higher role; moderators remove members only. */
fun canRemoveMember(actor: DormitoryRole?, target: DormitoryRole, isSelf: Boolean): Boolean = when {
    isSelf -> false
    actor == DormitoryRole.ADMIN -> target != DormitoryRole.ADMIN
    actor == DormitoryRole.MODERATOR -> target == DormitoryRole.MEMBER
    else -> false
}

/** One line of the source list: a source and whether the dormitory uses it. */
data class SourceRow(val source: StockPhotoSource, val enabled: Boolean)

/**
 * The rows of the source editor: the dormitory's sources in its order (only those the instance offers), then the
 * remaining available sources, unchecked.
 */
fun sourceRows(enabled: List<StockPhotoSource>, available: Collection<StockPhotoSource>): List<SourceRow> {
    val used = enabled.filter { it in available }.distinct()
    return used.map { SourceRow(it, true) } + available.filter { it !in used }.map { SourceRow(it, false) }
}

/** The enabled sources with [source] moved [delta] places (-1 up, +1 down); unchanged at the ends or when not enabled. */
fun moveSource(order: List<StockPhotoSource>, source: StockPhotoSource, delta: Int): List<StockPhotoSource> {
    val from = order.indexOf(source)
    val to = from + delta
    if (from < 0 || to !in order.indices) return order
    return order.toMutableList().apply {
        removeAt(from)
        add(to, source)
    }
}

/** A newly checked source goes to the end of the order; an unchecked one leaves it. */
fun toggleSource(order: List<StockPhotoSource>, source: StockPhotoSource, checked: Boolean): List<StockPhotoSource> =
    if (checked) (order - source) + source else order - source
