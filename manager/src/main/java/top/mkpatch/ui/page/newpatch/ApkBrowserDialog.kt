package top.mkpatch.ui.page.newpatch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import top.mkpatch.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内 APK 浏览器。需要“所有文件访问”权限，和系统的文件选择器相比可以按目录浏览、
 * 一次勾选多个 APK/分包/压缩包，选中后直接交给现有的解析流程。
 */
@Composable
fun ApkBrowserDialog(
    onDismiss: () -> Unit,
    onSelected: (List<File>) -> Unit,
) {
    val context = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var currentDir by remember { mutableStateOf(root) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    val selected = remember { mutableStateListOf<File>() }
    var hasPermission by remember { mutableStateOf(hasAllFilesAccess()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        hasPermission = hasAllFilesAccess()
    }

    fun refresh() {
        entries = if (!hasPermission) {
            emptyList()
        } else {
            currentDir.listFiles()
                ?.asSequence()
                ?.filter { !it.name.startsWith(".") }
                ?.filter { it.isDirectory || isSupportedApk(it.name) }
                ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase(Locale.getDefault()) }))
                ?.toList()
                .orEmpty()
        }
    }

    LaunchedEffect(currentDir, hasPermission) { refresh() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .systemBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    text = stringResource(R.string.apk_browser_back),
                    onClick = {
                        val parent = currentDir.parentFile
                        if (parent != null && currentDir != root) {
                            currentDir = parent
                        } else {
                            onDismiss()
                        }
                    },
                )
                Text(
                    text = stringResource(R.string.apk_browser_title),
                    style = MiuixTheme.textStyles.title3,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(
                    text = stringResource(R.string.apk_browser_cancel),
                    onClick = onDismiss,
                )
            }
            Text(
                text = currentDir.absolutePath,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            if (!hasPermission) {
                PermissionPanel(
                    onGrant = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        )
                        permissionLauncher.launch(intent)
                    },
                )
            } else if (entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.apk_browser_empty),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (currentDir != root) {
                        item(key = "..") {
                            BrowserRow(
                                icon = { Icon(Icons.Outlined.ArrowBack, null, Modifier.size(24.dp)) },
                                title = "..",
                                subtitle = null,
                                selected = false,
                                onClick = { currentDir = currentDir.parentFile ?: root },
                            )
                        }
                    }
                    items(entries, key = { it.absolutePath }) { file ->
                        if (file.isDirectory) {
                            BrowserRow(
                                icon = { Icon(Icons.Outlined.Folder, null, Modifier.size(24.dp)) },
                                title = file.name,
                                subtitle = null,
                                selected = false,
                                onClick = { currentDir = file },
                            )
                        } else {
                            val isSelected = selected.any { it.absolutePath == file.absolutePath }
                            BrowserRow(
                                icon = { Icon(Icons.Outlined.Android, null, Modifier.size(24.dp)) },
                                title = file.name,
                                subtitle = buildString {
                                    append(Formatter.formatFileSize(context, file.length()))
                                    val modified = file.lastModified()
                                    if (modified > 0) {
                                        append(" · ")
                                        append(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(modified)))
                                    }
                                },
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        selected.removeAll { it.absolutePath == file.absolutePath }
                                    } else {
                                        selected.add(file)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.apk_browser_selected, selected.size),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(R.string.apk_browser_select),
                    onClick = { onSelected(selected.toList()) },
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PermissionPanel(onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Warning,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.apk_browser_permission_summary),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(16.dp))
        TextButton(
            text = stringResource(R.string.apk_browser_permission),
            onClick = onGrant,
        )
    }
}

@Composable
private fun BrowserRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

private fun hasAllFilesAccess(): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
}

private fun isSupportedApk(name: String): Boolean {
    val lower = name.lowercase(Locale.US)
    return lower.endsWith(".apk") || lower.endsWith(".apks") ||
        lower.endsWith(".xapk") || lower.endsWith(".apkm")
}
