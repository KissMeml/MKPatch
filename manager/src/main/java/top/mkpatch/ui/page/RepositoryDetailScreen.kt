package top.mkpatch.ui.page

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInstaller
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import top.mkpatch.R
import top.mkpatch.install.ApkInstallSet
import top.mkpatch.install.SystemInstallResult
import top.mkpatch.install.SystemPackageInstaller
import top.mkpatch.network.NetworkDns
import top.mkpatch.repo.Release
import top.mkpatch.repo.ReleaseAsset
import top.mkpatch.ui.component.MKPatchScaffold
import top.mkpatch.ui.component.MKPatchTopAppBar
import top.mkpatch.ui.util.LocalFloatingBottomBarPadding
import top.mkpatch.ui.util.backgroundAwareCardColors
import top.mkpatch.ui.viewmodel.RepositoryDetailViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.net.URL

@Composable
fun RepositoryDetailScreen(
    packageName: String,
    onBack: () -> Unit,
) {
    val vm: RepositoryDetailViewModel = viewModel(key = "repo-$packageName")
    val module by vm.LoadedModule.collectAsStateWithLifecycle()
    val releases by vm.releases.collectAsStateWithLifecycle()
    val installedState by vm.installedState.collectAsStateWithLifecycle()
    val isUpdateAvailable by vm.isUpdateAvailable.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()
    val hazeState = rememberHazeState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busyAsset by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(packageName) {
        vm.loadModule(packageName)
    }

    val title = module?.summary?.takeIf { it.isNotBlank() }
        ?: module?.description?.takeIf { it.isNotBlank() }
        ?: packageName

    MKPatchScaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            val detailTitle = stringResource(R.string.repo_module_detail)
            MKPatchTopAppBar(
                title = detailTitle,
                largeTitle = detailTitle,
                subtitle = "",
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Regular.Back,
                            contentDescription = stringResource(R.string.nav_back),
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = 24.dp + LocalFloatingBottomBarPadding.current,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ModuleHeader(
                    title = title,
                    packageName = packageName,
                    author = module?.collaborators?.firstOrNull()?.name
                        ?: module?.collaborators?.firstOrNull()?.login
                        ?: stringResource(R.string.unknown_author),
                    installedVersion = installedState?.versionName,
                    isUpgradable = isUpdateAvailable,
                    onHomepage = module?.homepageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        { uriHandler.openUri(url) }
                    },
                )
            }

            val readme = module?.readmeHTML?.takeIf { it.isNotBlank() } ?: module?.readme
            if (!readme.isNullOrBlank()) {
                item {
                    Card(
                        colors = backgroundAwareCardColors(),
                        insideMargin = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ReadmeWebView(html = renderReadme(readme))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.module_releases),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (releases.isEmpty()) {
                item {
                    Text(
                        text = if (isRefreshing) stringResource(R.string.repo_loading_mirror)
                        else stringResource(R.string.list_empty),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                }
            } else {
                items(releases, key = { it.tagName ?: it.name ?: it.hashCode().toString() }) { release ->
                    ReleaseCard(
                        release = release,
                        busyAsset = busyAsset,
                        onDownload = { asset ->
                            val url = asset.downloadUrl ?: return@ReleaseCard
                            busyAsset = url
                            scope.launch {
                                try {
                                    val file = downloadApk(context, url, asset.name ?: "module.apk")
                                    val installSet = withContext(Dispatchers.IO) {
                                        ApkInstallSet.fromFiles(context, listOf(file))
                                    }
                                    when (val result = SystemPackageInstaller.install(context, installSet)) {
                                        is SystemInstallResult.Completed -> {
                                            val ok = result.status == PackageInstaller.STATUS_SUCCESS
                                            Toast.makeText(
                                                context,
                                                context.getString(
                                                    if (ok) R.string.patch_install_successfully
                                                    else R.string.patch_install_failed,
                                                ),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            if (ok) vm.triggerLocalRefresh()
                                        }

                                        SystemInstallResult.PermissionRequired -> Unit
                                    }
                                } catch (e: Throwable) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.patch_install_failed) + ": " + (e.message ?: ""),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                } finally {
                                    busyAsset = null
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleHeader(
    title: String,
    packageName: String,
    author: String,
    installedVersion: String?,
    isUpgradable: Boolean,
    onHomepage: (() -> Unit)?,
) {
    Card(
        colors = backgroundAwareCardColors(),
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = packageName,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.author) + ": " + author,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (installedVersion != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.installed) + ": " + installedVersion +
                        if (isUpgradable) " · " + stringResource(R.string.need_update) else "",
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (isUpgradable) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            if (onHomepage != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.module_information_homepage),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onHomepage),
                )
            }
        }
    }
}

@Composable
private fun ReleaseCard(
    release: Release,
    busyAsset: String?,
    onDownload: (ReleaseAsset) -> Unit,
) {
    Card(
        colors = backgroundAwareCardColors(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = release.name ?: release.tagName ?: stringResource(R.string.unknown_version),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    release.publishedAt?.substringBefore('T')?.takeIf { it.isNotBlank() }?.let { date ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = date,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            if (release.releaseAssets.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                release.releaseAssets.forEach { asset ->
                    val busy = busyAsset == asset.downloadUrl
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .clickable(enabled = !busy && asset.downloadUrl != null) { onDownload(asset) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = asset.name ?: stringResource(R.string.unknown_asset),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(12.dp))
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.download_asset),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ReadmeWebView(html: String) {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val foreground = if (dark) "#E6E6E6" else "#111111"
    val background = if (dark) "#242424" else "#FFFFFF"
    val link = if (dark) "#6EB5FF" else "#3482FF"
    val styled = """
        <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
        body { margin: 0; padding: 16px; background: $background; color: $foreground;
               font-family: -apple-system, sans-serif; font-size: 15px; line-height: 1.55;
               word-break: break-word; }
        a { color: $link; }
        img, video { max-width: 100%; height: auto; }
        pre, code { white-space: pre-wrap; word-break: break-word; background: rgba(127,127,127,0.14); }
        pre { padding: 10px; border-radius: 8px; overflow: auto; }
        table { border-collapse: collapse; width: 100%; }
        th, td { border: 1px solid rgba(127,127,127,0.35); padding: 6px; }
        </style></head><body>$html</body></html>
    """.trimIndent()

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                isVerticalScrollBarEnabled = true
                loadDataWithBaseURL(null, styled, "text/html", "utf-8", null)
            }
        },
        update = { it.loadDataWithBaseURL(null, styled, "text/html", "utf-8", null) },
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp),
    )
}

/**
 * 后端返回的 readme_html 里经常还残留 Markdown 标题、图片和加粗语法，
 * 这里把常见语法补成 HTML，再交给 WebView 渲染。
 */
private fun renderReadme(raw: String): String {
    var html = raw
    html = Regex("(?m)^######\\s+(.+)$").replace(html) { "<h6>${it.groupValues[1]}</h6>" }
    html = Regex("(?m)^#####\\s+(.+)$").replace(html) { "<h5>${it.groupValues[1]}</h5>" }
    html = Regex("(?m)^####\\s+(.+)$").replace(html) { "<h4>${it.groupValues[1]}</h4>" }
    html = Regex("(?m)^###\\s+(.+)$").replace(html) { "<h3>${it.groupValues[1]}</h3>" }
    html = Regex("(?m)^##\\s+(.+)$").replace(html) { "<h2>${it.groupValues[1]}</h2>" }
    html = Regex("(?m)^#\\s+(.+)$").replace(html) { "<h1>${it.groupValues[1]}</h1>" }
    html = Regex("!\\[([^\\]]*)]\\(([^)]+)\\)").replace(html) {
        "<img alt=\"${it.groupValues[1]}\" src=\"${it.groupValues[2]}\" />"
    }
    html = Regex("\\[([^\\]]+)]\\(([^)]+)\\)").replace(html) {
        "<a href=\"${it.groupValues[2]}\">${it.groupValues[1]}</a>"
    }
    html = Regex("\\*\\*([^*\\n]+)\\*\\*").replace(html) { "<strong>${it.groupValues[1]}</strong>" }
    html = Regex("`([^`\\n]+)`").replace(html) { "<code>${it.groupValues[1]}</code>" }
    return html
}

private suspend fun downloadApk(context: Context, url: String, rawName: String): File = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "repo_downloads").apply { mkdirs() }
    val safeName = URL(url).path.substringAfterLast('/').ifBlank { rawName }
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
    val output = File(dir, "${System.currentTimeMillis()}_$safeName")
    val request = Request.Builder().url(url).build()
    NetworkDns.client().newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
        response.body.byteStream().use { input ->
            output.outputStream().use { out -> input.copyTo(out) }
        }
    }
    output
}
