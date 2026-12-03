package top.mkpatch.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.mkpatch.R
import top.mkpatch.manager.UserDirectory
import top.mkpatch.manager.UserInfo
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val FLAG_PROFILE = 0x1000
private const val FLAG_DOUBLE_APP = 0x20000000

/**
 * Compact Android-user dropdown used by the module scope editor.
 *
 * The list is filled from `cmd user list` through Shizuku. Without Shizuku only the
 * current user is offered, and the manager keeps working exactly as before.
 */
@Composable
fun UserSelector(
    selectedUserId: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    var users by remember { mutableStateOf(UserDirectory.cachedUsers()) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        users = UserDirectory.users()
    }
    LaunchedEffect(expanded) {
        if (expanded) {
            users = UserDirectory.users(forceRefresh = true)
        }
    }

    val selected = users.firstOrNull { it.id == selectedUserId }
        ?: UserInfo(selectedUserId, "", 0)
    val currentLabel = stringResource(R.string.manage_user_current)
    val primaryLabel = stringResource(R.string.manage_user_primary)
    val profileLabel = stringResource(R.string.manage_user_profile)
    val doubleAppLabel = stringResource(R.string.manage_user_double_app)

    fun summaryOf(user: UserInfo): String {
        val parts = mutableListOf("ID ${user.id}")
        if (user.id == 0) parts += primaryLabel
        if (user.isCurrent) parts += currentLabel
        if (user.flags and FLAG_PROFILE != 0) parts += profileLabel
        if (user.flags and FLAG_DOUBLE_APP != 0) parts += doubleAppLabel
        return parts.joinToString(" · ")
    }

    Box(modifier) {
        Surface(
            modifier = Modifier.clickable { expanded = true },
            shape = RoundedCornerShape(50),
            color = MiuixTheme.colorScheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.manage_user_selector_value, selected.label, selected.id),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        OverlayListPopup(
            show = expanded,
            alignment = PopupPositionProvider.Align.End,
            onDismissRequest = { expanded = false },
        ) {
            ListPopupColumn {
                users.forEach { user ->
                    AccessibleMenuItem(
                        text = user.label,
                        summary = summaryOf(user),
                        selected = user.id == selectedUserId,
                        onClick = {
                            expanded = false
                            onSelect(user.id)
                        },
                    )
                }
            }
        }
    }
}
