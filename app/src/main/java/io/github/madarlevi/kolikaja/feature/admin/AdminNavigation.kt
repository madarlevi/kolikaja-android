// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

/** Where the admin panel can go. */
data class AdminNavigation(val onSettings: () -> Unit, val onReports: () -> Unit, val onSanctions: () -> Unit, val onMembers: () -> Unit)
