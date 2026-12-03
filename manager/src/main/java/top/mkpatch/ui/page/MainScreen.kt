package top.mkpatch.ui.page

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigationevent.NavigationEventInfo
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.mkpatch.BuildConfig
import top.mkpatch.R
import top.mkpatch.network.UpdateChecker
import top.mkpatch.network.UpdateInstaller
import top.mkpatch.ui.component.DialogButtonBar
import top.mkpatch.ui.component.DialogButtonBarAction
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import org.lsposed.manager.ui.compose.repository.RepositoryScreen
import top.mkpatch.ui.component.FloatingBottomBarMode
import top.mkpatch.ui.component.FloatingGlassBottomBar
import top.mkpatch.ui.component.FloatingGlassBottomBarIcon
import top.mkpatch.ui.component.FloatingGlassBottomBarItem
import top.mkpatch.ui.component.FloatingGlassBottomBarLabel
import top.mkpatch.ui.component.MKPatchScaffold
import top.mkpatch.ui.util.backgroundAwareCardColors
import top.mkpatch.ui.util.LocalFloatingBottomBarPadding
import top.mkpatch.ui.util.LocalFloatingGlassBottomBar
import top.mkpatch.ui.util.LocalFloatingGlassBottomBarBlur
import top.mkpatch.ui.util.LocalFloatingGlassAlpha
import top.mkpatch.ui.util.backgroundAwareCardColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    navigator: Navigator,
    selectedTab: Int = MainTab.Home.ordinal,
    onSelectedTabChange: (Int) -> Unit = {},
    selectedManageTab: Int = 0,
    onSelectedManageTabChange: (Int) -> Unit = {},
) {
    val tabs = MainTab.entries
    val safeSelectedTab = selectedTab.coerceIn(0, tabs.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeSelectedTab,
        pageCount = { tabs.size },
    )
    val settledPage by remember(pagerState) {
        derivedStateOf { pagerState.settledPage }
    }
    val isPagerDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var dragOriginPage by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var updateInfo by remember { mutableStateOf<UpdateChecker.Info?>(null) }
    var updateInstalling by remember { mutableStateOf(false) }
    var updatePhase by remember { mutableStateOf(UpdateInstaller.Phase.DOWNLOADING) }
    val density = LocalDensity.current
    val useFloatingGlassBottomBar = LocalFloatingGlassBottomBar.current
    val useFloatingGlassBottomBarBlur = LocalFloatingGlassBottomBarBlur.current
    val floatingGlassAlpha = LocalFloatingGlassAlpha.current
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val navBarsBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dynamicFloatingBottomBarPadding by remember(density, useFloatingGlassBottomBar, bottomBarHeightPx, navBarsBottomPadding) {
        derivedStateOf {
            if (useFloatingGlassBottomBar && bottomBarHeightPx > 0) {
                with(density) { bottomBarHeightPx.toDp() } + 12.dp + 8.dp + navBarsBottomPadding
            } else if (useFloatingGlassBottomBar) {
                64.dp + 12.dp + 8.dp + navBarsBottomPadding
            } else {
                0.dp
            }
        }
    }
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = if (useFloatingGlassBottomBarBlur) {
        rememberLayerBackdrop {
            drawRect(surfaceColor)
            drawContent()
        }
    } else {
        null
    }

    fun tabHaptic() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // Jumping across more than one page composes every page in between while the
    // pager animates. Switch instantly for those jumps, animate only neighbours.
    fun navigateToPage(index: Int) {
        scope.launch {
            if (abs(index - pagerState.currentPage) <= 1) {
                pagerState.animateScrollToPage(index)
            } else {
                pagerState.scrollToPage(index)
            }
        }
    }

    LaunchedEffect(isPagerDragged) {
        if (isPagerDragged) {
            dragOriginPage = pagerState.currentPage
        }
    }
    LaunchedEffect(settledPage) {
        if (dragOriginPage >= 0) {
            if (settledPage != dragOriginPage) tabHaptic()
            dragOriginPage = -1
        }
    }

    MainScreenBackHandler(
        navigator = navigator,
        pagerState = pagerState,
        homeIndex = MainTab.Home.ordinal,
        onBackToHome = { navigateToPage(MainTab.Home.ordinal) },
    )

    LaunchedEffect(safeSelectedTab) {
        if (!pagerState.isScrollInProgress && pagerState.targetPage != safeSelectedTab) {
            navigateToPage(safeSelectedTab)
        }
    }

    LaunchedEffect(navigator, pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect(onSelectedTabChange)
    }

    LaunchedEffect(Unit) {
        // Give the network a moment after process start, then retry: the first
        // check often runs before Wi-Fi/data is fully usable and used to fail
        // silently, so no dialog ever appeared without a manual tap.
        delay(1500)
        val prefs = context.getSharedPreferences("update_check", Context.MODE_PRIVATE)
        repeat(3) {
            val info = runCatching { UpdateChecker.check() }.getOrNull()
            if (info != null) {
                Log.d(
                    "UpdateAuto",
                    "version=${info.versionCode} newer=${info.isNewer()} " +
                        "prompted=${prefs.getLong("last_prompted", 0L)}",
                )
                if (info.isNewer() &&
                    prefs.getLong("last_prompted", 0L) < info.versionCode
                ) {
                    updateInfo = info
                }
                return@LaunchedEffect
            }
            delay(2000)
        }
        Log.w("UpdateAuto", "update check failed after retries")
    }

    CompositionLocalProvider(
        LocalFloatingBottomBarPadding provides dynamicFloatingBottomBarPadding
    ) {
        MKPatchScaffold(
            bottomBar = {
                if (useFloatingGlassBottomBar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                bottom = 12.dp + navBarsBottomPadding,
                            ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        FloatingGlassBottomBar(
                            items = tabs,
                            selectedIndex = { pagerState.currentPage },
                            onSelected = { index ->
                                tabHaptic()
                                onSelectedTabChange(index)
                                navigateToPage(index)
                            },
                            backdrop = backdrop,
                            // Sampling the page through a real-time blur while the pager
                            // moves is what makes tab switches feel sticky. Drop to the
                            // plain surface for the duration of the scroll.
                            mode = if (useFloatingGlassBottomBarBlur && backdrop != null && !pagerState.isScrollInProgress) {
                                FloatingBottomBarMode.LiquidGlass
                            } else {
                                FloatingBottomBarMode.None
                            },
                            liquidGlassAlpha = floatingGlassAlpha,
                            modifier = Modifier
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .padding(horizontal = 12.dp),
                            iconContent = { tab, index, previewSelected ->
                                val isSelected = previewSelected || settledPage == index
                                FloatingGlassBottomBarIcon(
                                    selected = isSelected,
                                    selectedIcon = tab.selectedIcon,
                                    unselectedIcon = tab.unselectedIcon,
                                )
                            },
                            labelContent = { tab, index ->
                                val isSelected = settledPage == index
                                FloatingGlassBottomBarLabel(
                                    label = stringResource(tab.labelRes),
                                    selected = isSelected,
                                )
                            },
                        )
                    }
                } else {
                    NavigationBar(color = backgroundAwareCardColors().color) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = settledPage == index
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    tabHaptic()
                                    onSelectedTabChange(index)
                                    navigateToPage(index)
                                },
                                icon = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                label = stringResource(tab.labelRes),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .then(
                        if (useFloatingGlassBottomBar &&
                            useFloatingGlassBottomBarBlur &&
                            backdrop != null
                        ) {
                            Modifier.layerBackdrop(backdrop)
                        } else {
                            Modifier
                        },
                    )
                    // Floating glass must sample page content behind itself. Applying Scaffold's
                    // bottom padding here clips the recorded backdrop above the navigation bar.
                    .then(if (useFloatingGlassBottomBar) Modifier else Modifier.padding(padding))
                    .fillMaxSize(),
            ) { page ->
                when (tabs[page]) {
                    MainTab.Home -> HomeScreen(
                        navigator = navigator,
                        onManageShortcut = { managePage ->
                            onSelectedManageTabChange(managePage)
                            onSelectedTabChange(MainTab.Manage.ordinal)
                        },
                    )

                    MainTab.Manage -> ManageScreen(
                        navigator = navigator,
                        selectedPage = selectedManageTab,
                        onSelectedPageChange = onSelectedManageTabChange,
                    )

                    MainTab.Repo -> RepositoryScreen(
                        navigator = navigator,
                        active = settledPage == page,
                    )
                    MainTab.Settings -> SettingsScreen()
                }
            }
        }

        val pendingUpdate = updateInfo
        if (pendingUpdate != null) {
            Dialog(onDismissRequest = { updateInfo = null }) {
                Card(
                    colors = backgroundAwareCardColors(),
                    insideMargin = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.update_available_title,
                                pendingUpdate.versionName,
                            ),
                            style = MiuixTheme.textStyles.headline2,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.update_available_summary,
                                    BuildConfig.VERSION_NAME,
                                    pendingUpdate.versionName,
                                    pendingUpdate.notes,
                                ),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        DialogButtonBar(
                            negative = DialogButtonBarAction(
                                text = stringResource(R.string.update_later),
                                onClick = { updateInfo = null },
                            ),
                            positive = DialogButtonBarAction(
                                text = stringResource(R.string.update_now),
                                onClick = {
                                    context.getSharedPreferences(
                                        "update_check",
                                        Context.MODE_PRIVATE,
                                    ).edit()
                                        .putLong("last_prompted", pendingUpdate.versionCode)
                                        .apply()
                                    updateInfo = null
                                    updateInstalling = true
                                    updatePhase = UpdateInstaller.Phase.DOWNLOADING
                                    scope.launch {
                                        val result = UpdateInstaller.downloadAndInstall(
                                            context = context,
                                            info = pendingUpdate,
                                            onPhase = { updatePhase = it },
                                        )
                                        updateInstalling = false
                                        val text = result.message?.takeIf { it.isNotBlank() }
                                            ?: context.getString(
                                                if (result.success) R.string.update_install_success
                                                else R.string.update_install_failed,
                                            )
                                        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                                    }
                                },
                            ),
                        )
                    }
                }
            }
        }

        if (updateInstalling) {
            Dialog(onDismissRequest = {}) {
                Card(
                    colors = backgroundAwareCardColors(),
                    insideMargin = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.width(28.dp))
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = stringResource(
                                if (updatePhase == UpdateInstaller.Phase.INSTALLING)
                                    R.string.update_installing
                                else R.string.update_downloading,
                            ),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainScreenBackHandler(
    navigator: Navigator,
    pagerState: PagerState,
    homeIndex: Int,
    onBackToHome: () -> Unit,
) {
    val isPagerBackHandlerEnabled by remember(homeIndex) {
        derivedStateOf {
            navigator.current() is Route.Main &&
                navigator.backStackSize() == 1 &&
                pagerState.currentPage != homeIndex
        }
    }
    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = onBackToHome,
    )
}
