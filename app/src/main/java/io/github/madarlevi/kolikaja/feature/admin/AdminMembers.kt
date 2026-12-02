// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.api.models.Member
import io.github.madarlevi.kolikaja.api.models.UpdateMemberRequest
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.util.UUID

private fun membersFetcher(container: AppContainer, dormitoryId: UUID): Fetcher<Member> = { cursor ->
    when (val r = apiCall { container.api().members.listMembers(dormitoryId, null, null, cursor) }) {
        is ApiResult.Ok -> ApiResult.Ok(Page(r.value.data, r.value.nextCursor))
        is ApiResult.Err -> r
    }
}

/** The members of a dormitory; administrators change roles, moderators and administrators remove members. */
class MembersViewModel(private val container: AppContainer, private val dormitoryId: UUID) :
    PagedViewModel<Member>(membersFetcher(container, dormitoryId)) {
    fun changeRole(member: Member, role: DormitoryRole) = act(
        { apiCall { container.api().members.updateMember(dormitoryId, member.user.id, UpdateMemberRequest(role = role)) } }
    ) { list, updated -> list.map { if (it.user.id == updated.user.id) updated else it } }

    fun remove(member: Member) = act(
        { apiCallNoContent { container.api().members.removeMember(dormitoryId, member.user.id) } }
    ) { list, _ -> list.filter { it.user.id != member.user.id } }
}

@StringRes
private fun DormitoryRole.roleLabel(): Int = when (this) {
    DormitoryRole.MEMBER -> R.string.role_member
    DormitoryRole.MODERATOR -> R.string.role_moderator
    DormitoryRole.ADMIN -> R.string.role_admin
}

@Composable
fun AdminMembersScreen(dormitoryId: String, myRole: DormitoryRole?, onBack: () -> Unit) {
    val vm = appViewModel(key = "members-$dormitoryId") { MembersViewModel(it, UUID.fromString(dormitoryId)) }
    val myId = appContainer().sessionManager.state.value.session?.userId
    var removing by remember { mutableStateOf<Member?>(null) }
    PagedScreen(
        title = stringResource(R.string.admin_members),
        onBack = onBack,
        vm = vm,
        emptyText = stringResource(R.string.admin_members_empty)
    ) { member, busy ->
        val isSelf = member.user.id.toString() == myId
        val removable = canRemoveMember(myRole, member.role, isSelf)
        MemberCard(
            member = member,
            busy = busy,
            changeTo = toggledRole(member.role).takeIf { canChangeRole(myRole, member.role, isSelf) },
            onChange = { vm.changeRole(member, it) },
            onRemove = if (removable) ({ removing = member }) else null
        )
    }
    removing?.let { member ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.admin_member_remove)) },
            text = { Text(stringResource(R.string.admin_member_remove_text, member.user.displayName.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    vm.remove(member)
                }) { Text(stringResource(R.string.admin_member_remove)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun MemberCard(
    member: Member,
    busy: Boolean,
    changeTo: DormitoryRole?,
    onChange: (DormitoryRole) -> Unit,
    onRemove: (() -> Unit)?
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(member.user.displayName ?: stringResource(R.string.photo_author_deleted), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(member.role.roleLabel()), color = LocalKoliKajaColors.current.textMuted)
            if (changeTo != null || onRemove != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (changeTo != null) {
                        OutlinedButton(onClick = { onChange(changeTo) }, enabled = !busy) {
                            Text(stringResource(R.string.admin_member_make, stringResource(changeTo.roleLabel())))
                        }
                    }
                    if (onRemove != null) {
                        OutlinedButton(onClick = onRemove, enabled = !busy) { Text(stringResource(R.string.admin_member_remove)) }
                    }
                }
            }
        }
    }
}
