package org.lsposed.manager.ui.compose.repository

import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.rememberHazeState
import top.mkpatch.R
import top.mkpatch.ui.component.MKPatchScaffold
import top.mkpatch.ui.component.MKPatchTopAppBar
import top.mkpatch.ui.component.SearchBar
import top.mkpatch.ui.component.SearchStatus
import top.mkpatch.ui.page.Navigator
import top.mkpatch.ui.page.Route
import top.mkpatch.ui.util.LocalFloatingBottomBarPadding
import top.mkpatch.ui.util.backgroundAwareCardColors
import top.mkpatch.ui.viewmodel.RepoUiModel
import top.mkpatch.ui.viewmodel.RepositoryViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun RepositoryScreen(navigator: Navigator, active: Boolean = true) {
    val vm: RepositoryViewModel = viewModel()
    val modules by vm.uiModels.collectAsStateWithLifecycle()
    val isInitialLoading by vm.isInitialLoading.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()
    val hazeState = rememberHazeState()
    val searchLabel = stringResource(R.string.manage_search)
    val searchStatus = remember(searchLabel) { SearchStatus(searchLabel) }

    LaunchedEffect(searchStatus.searchText) {
        vm.onSearchQueryChanged(searchStatus.searchText)
    }
    LaunchedEffect(active) {
        // Only hit the 12 MB module index once, and only after this tab is
        // actually selected. Pre-composition by the pager must stay cheap.
        if (active && modules.isEmpty()) {
            vm.refresh()
        }
    }

    MKPatchScaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            MKPatchTopAppBar(
                title = stringResource(R.string.screen_repo),
                largeTitle = stringResource(R.string.module_repo),
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(
                            imageVector = MiuixIcons.Regular.Refresh,
                            contentDescription = stringResource(R.string.refresh_refresh),
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(if (isRefreshing) 180f else 0f),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SearchBar(searchStatus = searchStatus, label = searchLabel)
            when {
                isInitialLoading && modules.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        InfiniteProgressIndicator()
                    }
                }

                modules.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (searchStatus.searchText.isBlank()) R.string.list_empty
                                else R.string.manage_no_search_results,
                            ),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .overScrollVertical(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 24.dp + LocalFloatingBottomBarPadding.current,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = modules,
                            key = { it.LoadedModule.name ?: it.LoadedModule.hashCode().toString() },
                        ) { module ->
                            RepoItem(
                                module = module,
                                onClick = {
                                    module.LoadedModule.name?.let {
                                        navigator.push(Route.RepositoryDetail(it))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoItem(module: RepoUiModel, onClick: () -> Unit) {
    val online = module.LoadedModule
    val title = plainRepoText(
        online.summary?.takeIf { it.isNotBlank() }
            ?: online.description?.takeIf { it.isNotBlank() }
            ?: online.name.orEmpty()
    )
    val author = online.collaborators.firstOrNull()?.name
        ?: online.collaborators.firstOrNull()?.login
        ?: stringResource(R.string.unknown_author)
    val updated = online.updatedAt?.substringBefore('T') ?: online.latestReleaseTime?.substringBefore('T')

    Card(
        onClick = onClick,
        colors = backgroundAwareCardColors(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = online.name.orEmpty(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(author)
                        if (!updated.isNullOrBlank()) {
                            append(" · ")
                            append(updated)
                        }
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            when {
                module.isUpgradable -> RepoBadge(
                    text = stringResource(R.string.need_update),
                    color = MiuixTheme.colorScheme.error,
                )

                module.isInstalled -> RepoBadge(
                    text = stringResource(R.string.installed),
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            Icon(
                imageVector = MiuixIcons.Regular.Back,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(20.dp)
                    .rotate(180f),
            )
        }
    }
}

private fun plainRepoText(raw: String): String {
    return raw
        .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
        .replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

@Composable
private fun RepoBadge(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = color,
            maxLines = 1,
        )
    }
}
