package top.mkpatch.ui.activity

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import coil.compose.AsyncImage
import top.mkpatch.LSPApplication
import top.mkpatch.config.Configs
import top.mkpatch.config.ThemeConfig
import top.mkpatch.config.ThemeMode
import top.mkpatch.config.ThemeSettings
import top.mkpatch.ui.page.AboutScreen
import top.mkpatch.ui.page.LocalNavigator
import top.mkpatch.ui.page.MainTab
import top.mkpatch.ui.page.MainScreen
import top.mkpatch.ui.page.Navigator
import top.mkpatch.ui.page.NewPatchScreen
import top.mkpatch.ui.page.RepositoryDetailScreen
import top.mkpatch.ui.page.manage.AppDetailScreen
import top.mkpatch.ui.page.Route
import top.mkpatch.ui.page.SelectAppsScreen
import top.mkpatch.ui.page.WelcomeScreen
import top.mkpatch.config.DEFAULT_CARD_BACKGROUND_ALPHA_PERCENT
import top.mkpatch.config.DEFAULT_CUSTOM_COLOR
import top.mkpatch.ui.theme.LSPTheme
import top.mkpatch.ui.util.LocalBackgroundImagePath
import top.mkpatch.ui.util.LocalCardBackgroundAlpha
import top.mkpatch.ui.util.LocalFloatingGlassBottomBar
import top.mkpatch.ui.util.LocalFloatingGlassBottomBarBlur
import top.mkpatch.ui.util.LocalFloatingGlassAlpha
import top.mkpatch.ui.util.LocalAnimationQuality
import top.mkpatch.ui.util.rememberAnimationQuality
import top.mkpatch.ui.util.LocalSnackbarHost
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.stringResource
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.mkpatch.ui.component.DialogButtonBar
import top.mkpatch.ui.component.DialogButtonBarAction
import top.mkpatch.ui.component.LaunchSplash
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import mkpatch.util.NeoPackageManager
import mkpatch.util.ShizukuApi
import top.mkpatch.R
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val language = LSPApplication.normalizeLanguageTag(prefs.getString("language", "") ?: "")
        super.attachBaseContext(LSPApplication.applyLocale(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { false },
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { false }
        )

        setContent {
            var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
            val systemIsDark = isSystemInDarkTheme()
            val animationQuality = rememberAnimationQuality()
            val context = LocalContext.current
            val supportsFloatingGlassBottomBarBlur = ThemeConfig.isFloatingGlassBottomBarBlurSupported()

            val themeState by ThemeConfig.getThemeFlow(context).collectAsState(
                initial = ThemeSettings(
                    backgroundImageUri = "",
                    useMonet = false,
                    customColor = DEFAULT_CUSTOM_COLOR,
                    themeMode = ThemeMode.SYSTEM,
                    useFloatingGlassBottomBar = false,
                    useFloatingGlassBottomBarBlur = supportsFloatingGlassBottomBarBlur,
                    cardBackgroundAlphaPercent = DEFAULT_CARD_BACKGROUND_ALPHA_PERCENT,
                )
            )
            val isDark = when (themeState.themeMode) {
                ThemeMode.SYSTEM -> systemIsDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }

            LSPTheme(
                isDarkTheme = isDark,
                useMonet = themeState.useMonet,
                customColor = themeState.customColor
            ) {
                CompositionLocalProvider(
                    LocalBackgroundImagePath provides themeState.backgroundImageUri,
                    LocalCardBackgroundAlpha provides (themeState.cardBackgroundAlphaPercent / 100f),
                    LocalFloatingGlassBottomBar provides themeState.useFloatingGlassBottomBar,
                    LocalFloatingGlassBottomBarBlur provides (
                        themeState.useFloatingGlassBottomBarBlur && supportsFloatingGlassBottomBarBlur
                    ),
                    LocalFloatingGlassAlpha provides themeState.floatingGlassLevel.alpha,
                    LocalAnimationQuality provides animationQuality,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Crossfade(targetState = themeState.backgroundImageUri, label = "global_background") { path ->
                            if (path.isNotEmpty()) {
                                AsyncImage(
                                    model = path,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .blur(20.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MiuixTheme.colorScheme.background)
                                )
                            }
                        }

                        var appListGranted by remember {
                            mutableStateOf(NeoPackageManager.hasRealAppListAccess(context))
                        }

                        DisposableEffect(context) {
                            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                    appListGranted = NeoPackageManager.hasRealAppListAccess(context)
                                }
                            }
                            val lifecycle = (context as? androidx.lifecycle.LifecycleOwner)?.lifecycle
                            lifecycle?.addObserver(observer)
                            onDispose {
                                lifecycle?.removeObserver(observer)
                            }
                        }

                        val snackbarHostState = remember { SnackbarHostState() }
                        val startRoute = remember {
                            if (Configs.welcomeSeen && (NeoPackageManager.hasRealAppListAccess(context) || ShizukuApi.isReady)) {
                                Route.Main()
                            } else {
                                Route.Welcome()
                            }
                        }
                        val backStack = remember { mutableStateListOf<NavKey>(startRoute) }
                        val navigator = remember { Navigator(backStack) }
                        val startMainRoute = startRoute as? Route.Main
                        var selectedMainTab by rememberSaveable {
                            mutableIntStateOf(startMainRoute?.initialTab ?: MainTab.Home.ordinal)
                        }
                        var selectedManageTab by rememberSaveable {
                            mutableIntStateOf(startMainRoute?.initialManageTab ?: 0)
                        }
                        // 側滑返回手勢（RTL 鏡像方向）。Main/Welcome 是根頁面，不給手勢。
                        val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
                            NavSwipeDirection.RightToLeft
                        } else {
                            NavSwipeDirection.LeftToRight
                        }

                        CompositionLocalProvider(
                            LocalSnackbarHost provides snackbarHostState,
                            LocalNavigator provides navigator
                        ) {
                            NavDisplay(
                                backStack = backStack,
                                onBack = { navigator.pop() },
                                effects = NavDisplayEffects(
                                    enableCornerClip = true,
                                    cornerClipRadius = rememberNavSystemCornerRadius(),
                                    dimAmount = 0.5f,
                                ),
                            ) {
                                entry<Route.Main> {
                                    MainScreen(
                                        navigator = navigator,
                                        selectedTab = selectedMainTab,
                                        selectedManageTab = selectedManageTab,
                                        onSelectedTabChange = { selectedMainTab = it },
                                        onSelectedManageTabChange = { selectedManageTab = it }
                                    )
                                }

                                entry<Route.About>(swipeDismiss = swipeBackDirection) {
                                    AboutScreen(onBack = { navigator.pop() })
                                }

                                entry<Route.Welcome>(swipeDismiss = swipeBackDirection) { route ->
                                    WelcomeScreen(
                                        reviewMode = route.reviewMode,
                                        onFinish = {
                                            backStack.clear()
                                            backStack.add(Route.Main())
                                        },
                                        onReturn = { navigator.pop() }
                                    )
                                }

                                entry<Route.NewPatch>(swipeDismiss = swipeBackDirection) { route ->
                                    NewPatchScreen(id = route.id, data = route.data)
                                }

                                entry<Route.SelectApps>(swipeDismiss = swipeBackDirection) { route ->
                                    SelectAppsScreen(
                                        multiSelect = route.multiSelect,
                                        initialSelected = route.initialSelected,
                                        userId = route.userId
                                    )
                                }

                                entry<Route.AppDetail>(swipeDismiss = swipeBackDirection) { route ->
                                    AppDetailScreen(
                                        packageName = route.packageName,
                                        navigator = navigator,
                                        onBack = { navigator.pop() }
                                    )
                                }

                                entry<Route.RepositoryDetail>(swipeDismiss = swipeBackDirection) { route ->
                                    RepositoryDetailScreen(
                                        packageName = route.packageName,
                                        onBack = { navigator.pop() },
                                    )
                                }
                            }
                        }

                        if (Configs.welcomeSeen && !appListGranted && !ShizukuApi.isReady) {
                            OverlayDialog(
                                title = stringResource(R.string.permission_applist_required_title),
                                summary = stringResource(R.string.permission_applist_required_summary),
                                show = true,
                                onDismissRequest = {},
                            ) {
                                DialogButtonBar(
                                    negative = DialogButtonBarAction(
                                        text = stringResource(R.string.dialog_exit_app),
                                        onClick = {
                                            finishAffinity()
                                            Process.killProcess(Process.myPid())
                                            exitProcess(0)
                                        },
                                    ),
                                    positive = DialogButtonBarAction(
                                        text = stringResource(R.string.dialog_open_settings),
                                        onClick = {
                                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:$packageName")
                                            }
                                            startActivity(intent)
                                        },
                                    ),
                                )
                            }
                        }
                        if (showLaunchSplash) {
                            LaunchSplash(onFinished = { showLaunchSplash = false })
                        }
                    }
                }
            }
        }
    }
}
