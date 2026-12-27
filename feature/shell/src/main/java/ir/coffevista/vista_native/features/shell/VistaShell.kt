package ir.coffevista.vista_native.features.shell

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import ir.coffevista.vista_native.core.designsystem.component.LocalBottomBarVisibility
import ir.coffevista.vista_native.core.designsystem.component.LocalHomeTabClick
import ir.coffevista.vista_native.core.designsystem.component.LocalMiniPlayerSlot
import ir.coffevista.vista_native.core.designsystem.component.LocalNavigateToPremium
import ir.coffevista.vista_native.core.designsystem.component.VistaMiniPlayerSlot
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.view.WindowInsetsCompat
import ir.coffevista.vista_native.core.model.navigation.VistaGameUrlHelper
import ir.coffevista.vista_native.core.designsystem.navigation.LocalVistaInternalLinkNavigator
import ir.coffevista.vista_native.core.designsystem.navigation.VistaInternalLinkNavigator
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import ir.coffevista.vista_native.core.designsystem.component.VistaAvatar
import ir.coffevista.vista_native.core.designsystem.component.VistaBadge
import ir.coffevista.vista_native.core.designsystem.component.VistaBadgedBox
import ir.coffevista.vista_native.core.designsystem.component.VistaBottomSheet
import ir.coffevista.vista_native.core.designsystem.component.VistaButton
import ir.coffevista.vista_native.core.designsystem.component.VistaButtonVariant
import ir.coffevista.vista_native.core.designsystem.component.VistaDialog
import ir.coffevista.vista_native.core.designsystem.component.VistaDivider
import ir.coffevista.vista_native.core.designsystem.component.VistaEmptyState
import ir.coffevista.vista_native.core.designsystem.component.VistaMediaCard
import ir.coffevista.vista_native.core.designsystem.component.VistaNotificationBadge
import ir.coffevista.vista_native.core.designsystem.component.VistaSurface
import ir.coffevista.vista_native.core.designsystem.component.VistaTextField
import ir.coffevista.vista_native.core.designsystem.glass.LocalVistaGlassSourceRegistrar
import ir.coffevista.vista_native.core.designsystem.glass.VISTA_GLASS_ROUTE_CHAT_ROOT
import ir.coffevista.vista_native.core.designsystem.glass.VISTA_GLASS_ROUTE_FEED_ROOT
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassSourceRegistrar
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassBlurSupported
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassHalo
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassSource
import ir.coffevista.vista_native.core.designsystem.motion.LocalVistaAnimatedVisibilityScope
import ir.coffevista.vista_native.core.designsystem.motion.LocalVistaSharedTransitionScope
import ir.coffevista.vista_native.core.designsystem.glass.StoryPublishLiquidWaveHost
import ir.coffevista.vista_native.core.designsystem.motion.VistaMotion
import ir.coffevista.vista_native.core.designsystem.tokens.VistaLayout
import ir.coffevista.vista_native.core.designsystem.tokens.VistaRadii
import ir.coffevista.vista_native.core.designsystem.tokens.VistaSpacing
import ir.coffevista.vista_native.core.model.session.AuthenticatedContext
import kotlinx.coroutines.launch

/** Saved-state key under which the video trimmer returns its output file to the Add Post entry. */
private const val TRIMMED_VIDEO_PATH_KEY = "trimmed_video_path"

@Composable
fun VistaShell(
    context: AuthenticatedContext,
    deepLinkRequest: ShellDeepLinkRequest?,
    onDeepLinkConsumed: (Long) -> Unit,
    onLogout: () -> Unit,
    onExitRequested: () -> Unit,
    content: ShellFeatureContent,
    modifier: Modifier = Modifier,
    navigationSlots: List<ShellNavigationSlotOverride> = emptyList(),
    showNavigationLabels: Boolean = false,
    updateBarState: ShellUpdateBarState? = null,
    onUpdateBarClick: () -> Unit = {},
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isInChatScreen = currentRoute == ShellRoutes.ChatDetailRoute ||
        currentRoute == ShellRoutes.ChatNewMessage ||
        currentRoute == ShellRoutes.ChatNewMessageRoute
    val showUpdateBar = updateBarState != null && !isInChatScreen
    var activeStoryOverlayUserId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeStoryOverlayIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val isStoryOverlayOpen = activeStoryOverlayUserId != null || activeStoryOverlayIndex != null
    LaunchedEffect(isStoryOverlayOpen) {
        content.onStoryOverlayActiveChanged(isStoryOverlayOpen)
    }
    DisposableEffect(Unit) {
        onDispose {
            if (isStoryOverlayOpen) {
                content.onStoryOverlayActiveChanged(false)
            }
        }
    }
    BackHandler(enabled = isStoryOverlayOpen) {
        activeStoryOverlayUserId = null
        activeStoryOverlayIndex = null
    }
    VistaShellSystemBars(
        forceDarkNavBar = showUpdateBar || isStoryOverlayOpen,
        forceDarkStatusBar = isStoryOverlayOpen,
    )
    val selectedTab = backStackEntry?.destination?.toShellTab() ?: ShellTab.Feed
    val atRoot = backStackEntry?.destination?.isTabRoot() != false
    val showBottomIsland = atRoot ||
        backStackEntry?.destination?.route in setOf(
            ShellRoutes.SearchWorkspace,
            ShellRoutes.ServicesDetailRoute,
        )
    val isBottomIslandVisibleState = rememberSaveable { mutableStateOf(true) }
    var isBottomIslandVisible by isBottomIslandVisibleState

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val androidContext = LocalContext.current

    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, _, _ ->
            runCatching {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                val imm = androidContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                val activity = androidContext as? Activity
                activity?.currentFocus?.let { view ->
                    imm?.hideSoftInputFromWindow(view.windowToken, 0)
                    view.clearFocus()
                }
                if (activity?.window != null) {
                    WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                        .hide(WindowInsetsCompat.Type.ime())
                }
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    LaunchedEffect(selectedTab, backStackEntry?.destination?.route) {
        isBottomIslandVisible = true
    }
    var lastExitRequestAt by rememberSaveable { mutableStateOf(0L) }
    var lastDeepLinkId by rememberSaveable { mutableStateOf(0L) }
    var activeChatTitle by rememberSaveable { mutableStateOf("پیام‌ها") }

    fun selectTab(tab: ShellTab) {
        runCatching {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        val startDestinationId = navController.graph.findStartDestination().id
        navController.navigate(tab.graphRoute()) {
            popUpTo(startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToGame(targetPath: String? = null, switchToServicesTab: Boolean = false) {
        val safePath = VistaGameUrlHelper.sanitizeGameTargetPath(targetPath)
        if (switchToServicesTab) {
            selectTab(ShellTab.Services)
        }
        val hasOpenWebView = runCatching {
            navController.currentBackStack.value.any { it.destination.route == ShellRoutes.ServicesWebRoute }
        }.getOrDefault(false)
        if (hasOpenWebView) {
            navController.popBackStack(ShellRoutes.ServicesWebRoute, inclusive = true)
        }
        navController.navigate(ShellRoutes.servicesGameLaunch(safePath)) {
            launchSingleTop = true
        }
    }

    val uriHandler = LocalUriHandler.current
    val internalLinkNavigator = remember(navController, context.userId) {
        VistaInternalLinkNavigator { rawUrl ->
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return@VistaInternalLinkNavigator false

            val gamePath = VistaGameUrlHelper.parseGameTargetPath(trimmed)
            if (gamePath != null) {
                navigateToGame(targetPath = gamePath, switchToServicesTab = false)
                return@VistaInternalLinkNavigator true
            }

            val parsed = runCatching { java.net.URI(trimmed) }.getOrNull()
                ?: return@VistaInternalLinkNavigator false
            val scheme = parsed.scheme?.lowercase().orEmpty()
            val host = parsed.host?.lowercase().orEmpty()
            val segments = parsed.path.orEmpty().split('/').filter(String::isNotBlank)

            when (scheme) {
                "vista" -> {
                    val target = segments.firstOrNull()
                    when (host) {
                        "post" -> if (!target.isNullOrBlank()) {
                            navController.navigate(ShellRoutes.postDetail(target))
                            true
                        } else false
                        "appeal" -> if (!target.isNullOrBlank()) {
                            navController.navigate(ShellRoutes.appeal(target))
                            true
                        } else false
                        "profile" -> if (!target.isNullOrBlank()) {
                            if (target == context.userId) selectTab(ShellTab.Profile)
                            else navController.navigate(ShellRoutes.userProfile(target))
                            true
                        } else false
                        "group", "chat" -> if (!target.isNullOrBlank()) {
                            selectTab(ShellTab.Chat)
                            navController.navigate(ShellRoutes.chatDetail(target))
                            true
                        } else false
                        else -> false
                    }
                }
                "https", "http" -> {
                    if (!VistaGameUrlHelper.isVistaWebHost(host)) return@VistaInternalLinkNavigator false
                    val head = segments.firstOrNull()?.lowercase()
                    val ref = segments.getOrNull(1)
                    when {
                        head == "post" && !ref.isNullOrBlank() -> {
                            navController.navigate(ShellRoutes.postDetail(ref))
                            true
                        }
                        (head == "profile" || head == "u") && !ref.isNullOrBlank() -> {
                            if (ref == context.userId) selectTab(ShellTab.Profile)
                            else navController.navigate(ShellRoutes.userProfile(ref))
                            true
                        }
                        (head == "group" || head == "join") && !ref.isNullOrBlank() -> {
                            selectTab(ShellTab.Chat)
                            navController.navigate(ShellRoutes.chatDetail(ref))
                            true
                        }
                        else -> {
                            navController.navigate(ShellRoutes.servicesWeb(trimmed, "ویستا"))
                            true
                        }
                    }
                }
                else -> false
            }
        }
    }

    LaunchedEffect(deepLinkRequest?.deliveryId) {
        val request = deepLinkRequest ?: return@LaunchedEffect
        if (request.deliveryId == lastDeepLinkId) return@LaunchedEffect


        when (request.kind) {
            ShellDeferredKind.POST -> {
                if (request.reference == "share") {
                    selectTab(ShellTab.Feed)
                    navController.navigate(ShellRoutes.AddPost)
                } else if (request.reference == "share_story") {
                    selectTab(ShellTab.Feed)
                    navController.navigate(ShellRoutes.storyCreate(null))
                } else if (request.secondaryReference == "appeal") {
                    selectTab(ShellTab.Feed)
                    navController.navigate(ShellRoutes.appeal(request.reference))
                } else {
                    selectTab(ShellTab.Feed)
                    navController.navigate(ShellRoutes.postDetail(request.reference))
                }
            }
            ShellDeferredKind.GROUP -> {
                selectTab(ShellTab.Chat)
                navController.navigate(ShellRoutes.chatDetail(request.reference))
            }
            ShellDeferredKind.PROFILE -> {
                if (request.reference == "payment_coins") {
                    selectTab(ShellTab.Profile)
                    navController.navigate(ShellRoutes.BadgeStore)
                } else if (request.reference == "payment_callback") {
                    selectTab(ShellTab.Profile)
                    navController.navigate(ShellRoutes.PricingPage)
                } else if (request.reference == context.userId) {
                    selectTab(ShellTab.Profile)
                } else {
                    navController.navigate(ShellRoutes.userProfile(request.reference))
                }
            }
            ShellDeferredKind.CHAT -> {
                selectTab(ShellTab.Chat)
                if (request.reference == "share") {
                    navController.navigate(ShellRoutes.chatNewMessage(groupMode = false)) {
                        launchSingleTop = true
                    }
                } else {
                    navController.navigate(ShellRoutes.chatDetail(request.reference, request.secondaryReference))
                }
            }
            ShellDeferredKind.GAME -> {
                navigateToGame(targetPath = request.reference, switchToServicesTab = true)
            }
            ShellDeferredKind.NOTIFICATIONS -> {
                selectTab(ShellTab.Feed)
                if (request.reference == "suggestions") {
                    selectTab(ShellTab.Search)
                    navController.navigate(ShellRoutes.SearchWorkspace)
                } else {
                    navController.navigate(ShellRoutes.Notifications) {
                        launchSingleTop = true
                    }
                }
            }
            ShellDeferredKind.NEARBY -> {
                selectTab(ShellTab.Services)
                if (request.reference == "likes") {
                    navController.navigate(ShellRoutes.ServicesNearbyLikes) {
                        launchSingleTop = true
                    }
                } else {
                    navController.navigate(ShellRoutes.ServicesNearby) {
                        launchSingleTop = true
                    }
                }
            }
        }

        lastDeepLinkId = request.deliveryId
        onDeepLinkConsumed(request.deliveryId)
    }

    BackHandler(enabled = atRoot) {
        when (shellBackAction(selectedTab, nested = false)) {
            ShellBackAction.SelectFeed -> selectTab(ShellTab.Feed)
            ShellBackAction.RequestExit -> {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastExitRequestAt <= 2_000L) {
                    onExitRequested()
                } else {
                    lastExitRequestAt = now
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "برای خروج دوباره بازگشت را بزنید",
                            duration = SnackbarDuration.Short,
                        )
                    }
                }
            }
            ShellBackAction.PopNested -> Unit
        }
    }

    val homeTabClickFlow = remember { kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val glassState = rememberVistaGlassState()
    val glassSourceRegistrar = remember { VistaGlassSourceRegistrar() }
    val activeChildGlassState = when (currentRoute) {
        ShellRoutes.ChatRoot -> glassSourceRegistrar.stateFor(VISTA_GLASS_ROUTE_CHAT_ROOT)
        ShellRoutes.FeedRoot -> glassSourceRegistrar.stateFor(VISTA_GLASS_ROUTE_FEED_ROOT)
        else -> null
    }
    // Keep the last active glass source while VistaBottomIsland animates out on push transitions
    // so it never flips onto an unrecorded/stale shell GraphicsLayer mid-exit (which caused a
    // libhwui RenderNode::prepareTreeImpl cycle on Android 13 when pushing from Feed/Chat).
    val routeOwnsOwnGlassSource = currentRoute == ShellRoutes.ChatRoot ||
        currentRoute == ShellRoutes.FeedRoot
    val lastBottomIslandGlassState = remember { mutableStateOf(glassState) }
    val bottomIslandGlassState = if (showBottomIsland) {
        activeChildGlassState ?: glassState
    } else {
        lastBottomIslandGlassState.value
    }
    SideEffect {
        if (showBottomIsland) {
            lastBottomIslandGlassState.value = bottomIslandGlassState
        }
    }

    CompositionLocalProvider(
        LocalBottomBarVisibility provides { isBottomIslandVisible = it },
        LocalHomeTabClick provides homeTabClickFlow,
        LocalVistaInternalLinkNavigator provides internalLinkNavigator,
        LocalNavigateToPremium provides { navController.navigate(ShellRoutes.PricingPage) },
        LocalVistaGlassSourceRegistrar provides glassSourceRegistrar,
    ) {
        val isMiniPlayerActive = content.isMiniPlayerActive?.invoke() == true
        val miniPlayerExtraHeight by animateDpAsState(
            targetValue = if (isMiniPlayerActive) 47.dp else 0.dp,
            animationSpec = tween(220),
            label = "mini-player-extra-height",
        )
        val openChatFromMiniPlayer: (String, String?) -> Unit = remember(navController) {
            { conversationId, messageId ->
                if (conversationId.isNotBlank()) {
                    selectTab(ShellTab.Chat)
                    navController.navigate(ShellRoutes.chatDetail(conversationId, messageId))
                }
            }
        }
        val openPostFromMiniPlayer: (String) -> Unit = remember(navController) {
            { postId ->
                if (postId.isNotBlank()) {
                    navController.navigate(ShellRoutes.postDetail(postId))
                }
            }
        }
        val miniPlayerSlot = VistaMiniPlayerSlot(
            extraHeight = miniPlayerExtraHeight,
        ) { slotGlassState, slotModifier, slotShape ->
            content.miniPlayerContent?.invoke(
                slotGlassState,
                slotModifier,
                slotShape,
                openChatFromMiniPlayer,
                openPostFromMiniPlayer,
            )
        }
        val useGlassBackdrop = selectedTab != ShellTab.Ai &&
            showBottomIsland &&
            isBottomIslandVisible &&
            !routeOwnsOwnGlassSource &&
            activeChildGlassState == null
        val suppressCompletedStoryWave = isInChatScreen || currentRoute == ShellRoutes.StoryPlayerRoute || isStoryOverlayOpen
        @OptIn(ExperimentalSharedTransitionApi::class)
        StoryPublishLiquidWaveHost(
            modifier = modifier.fillMaxSize(),
            suppressCompletedWave = suppressCompletedStoryWave,
        ) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalMiniPlayerSlot provides miniPlayerSlot,
            LocalVistaSharedTransitionScope provides this@SharedTransitionLayout,
        ) {
        NavHost(
            navController = navController,
            startDestination = ShellRoutes.FeedGraph,
            enterTransition = {
                if (initialState.destination.isTabRoot() && targetState.destination.isTabRoot()) {
                    fadeIn(animationSpec = tween(VistaMotion.TabCrossfadeDurationMs, easing = VistaMotion.QuintEaseOut))
                } else {
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> -fullWidth },
                        animationSpec = tween(VistaMotion.ScreenPushDurationMs, easing = VistaMotion.QuintEaseOut),
                    )
                }
            },
            exitTransition = {
                if (initialState.destination.isTabRoot() && targetState.destination.isTabRoot()) {
                    fadeOut(animationSpec = tween(110))
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() },
                        animationSpec = tween(VistaMotion.ScreenPushDurationMs, easing = VistaMotion.QuintEaseOut),
                    )
                }
            },
            popEnterTransition = {
                if (initialState.destination.isTabRoot() && targetState.destination.isTabRoot()) {
                    fadeIn(animationSpec = tween(VistaMotion.TabCrossfadeDurationMs, easing = VistaMotion.QuintEaseOut))
                } else {
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() },
                        animationSpec = tween(VistaMotion.ScreenPushDurationMs, easing = VistaMotion.QuintEaseOut),
                    )
                }
            },
            popExitTransition = {
                if (initialState.destination.isTabRoot() && targetState.destination.isTabRoot()) {
                    fadeOut(animationSpec = tween(110))
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> -fullWidth },
                        animationSpec = tween(VistaMotion.ScreenPushDurationMs, easing = VistaMotion.QuintEaseOut),
                    )
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .let { baseModifier ->
                    if (useGlassBackdrop) baseModifier.vistaGlassSource(glassState) else baseModifier
                }
                .background(MaterialTheme.colorScheme.background),
        ) {
            navigation(route = ShellRoutes.FeedGraph, startDestination = ShellRoutes.FeedRoot) {
                composable(ShellRoutes.FeedRoot) {
                    content.feedRoot(
                        ShellFeedRootActions(
                            onPostClick = { postId ->
                                navController.navigate(ShellRoutes.postDetail(postId))
                            },
                            onAuthorClick = { userId ->
                                if (userId == context.userId) {
                                    selectTab(ShellTab.Profile)
                                } else {
                                    navController.navigate(ShellRoutes.userProfile(userId))
                                }
                            },
                            onCreatePost = {
                                navController.navigate(ShellRoutes.AddPost)
                            },
                            onOpenStoryPlayer = { userIndex ->
                                activeStoryOverlayIndex = userIndex
                            },
                            onOpenStoryUser = { userId ->
                                activeStoryOverlayUserId = userId
                            },
                            onCreateStory = { uri ->
                                navController.navigate(ShellRoutes.storyCreate(uri?.toString()))
                            },
                            onNotifications = {
                                navController.navigate(ShellRoutes.Notifications)
                            },
                            onAppeal = { postId -> navController.navigate(ShellRoutes.appeal(postId)) },
                            onHashtag = { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                            onVideoClick = { postId -> navController.navigate(ShellRoutes.reels(postId)) },
                            onLocation = { loc -> navController.navigate(ShellRoutes.location(loc)) },
                        ),
                    )
                }
                composable(ShellRoutes.Notifications) {
                    content.notifications(
                        { navController.popBackStack() },
                        { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                        { userId ->
                            if (userId == context.userId) {
                                selectTab(ShellTab.Profile)
                            } else {
                                navController.navigate(ShellRoutes.userProfile(userId))
                            }
                        },
                        { conversationId, messageId ->
                            selectTab(ShellTab.Chat)
                            navController.navigate(ShellRoutes.chatDetail(conversationId, messageId))
                        },
                        {
                            selectTab(ShellTab.Search)
                            navController.navigate(ShellRoutes.SearchWorkspace)
                        },
                        { postId -> navController.navigate(ShellRoutes.appeal(postId)) },
                    )
                }
                composable(
                    route = ShellRoutes.AppealRoute,
                    arguments = listOf(navArgument("postId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    content.appeal(
                        backStackEntry.arguments?.getString("postId").orEmpty(),
                    ) { navController.popBackStack() }
                }
                composable(
                    route = ShellRoutes.HashtagRoute,
                    arguments = listOf(navArgument("tag") { type = NavType.StringType }),
                ) { backStackEntry ->
                    content.hashtagPosts(
                        java.net.URLDecoder.decode(backStackEntry.arguments?.getString("tag").orEmpty(), "UTF-8"),
                        { navController.popBackStack() },
                        { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                        { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                        { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                        { loc -> navController.navigate(ShellRoutes.location(loc)) },
                    )
                }
                composable(
                    route = ShellRoutes.StoryPlayerRoute,
                    arguments = listOf(
                        androidx.navigation.navArgument("userIndex") { type = androidx.navigation.NavType.IntType }
                    ),
                ) { backStackEntry ->
                    val userIndex = backStackEntry.arguments?.getInt("userIndex") ?: 0
                    val storyPlayer = content.storyPlayer
                    if (storyPlayer != null) {
                        storyPlayer(
                            userIndex,
                            { navController.popBackStack() },
                            { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                            { url ->
                                if (!internalLinkNavigator.openUrl(url)) {
                                    runCatching { uriHandler.openUri(url) }
                                }
                            },
                            { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                            { name, lat, lon -> navController.navigate(ShellRoutes.location(name, lat, lon)) },
                        )
                    }
                }
                composable(
                    route = ShellRoutes.StoryCreateRoute,
                    arguments = listOf(
                        navArgument("uri") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                ) { backStackEntry ->
                    val storyCreate = content.storyCreate
                    val rawUri = backStackEntry.arguments?.getString("uri")
                    val initialUri = rawUri?.takeIf { it.isNotBlank() }?.let {
                        android.net.Uri.parse(java.net.URLDecoder.decode(it, "UTF-8"))
                    }
                    if (storyCreate != null) {
                        storyCreate(
                            initialUri,
                            { navController.popBackStack() },
                            { navController.popBackStack() },
                        )
                    }
                }
                composable(ShellRoutes.AddPost) { addPostEntry ->
                    val addPost = content.addPost
                    if (addPost != null) {
                        // The trimmer hands its result back through this entry's saved state;
                        // it is forwarded to the screen explicitly because a Hilt ViewModel's
                        // SavedStateHandle is not the same object as the entry's.
                        val trimmedVideoPath by addPostEntry.savedStateHandle
                            .getStateFlow<String?>(TRIMMED_VIDEO_PATH_KEY, null)
                            .collectAsState()
                        addPost(
                            { navController.popBackStack() },
                            { uri -> navController.navigate(ShellRoutes.videoTrimmer(uri.toString())) },
                            { navController.popBackStack() },
                            trimmedVideoPath,
                            { addPostEntry.savedStateHandle[TRIMMED_VIDEO_PATH_KEY] = null },
                        )
                    }
                }
                composable(
                    route = ShellRoutes.VideoTrimmerRoute,
                    arguments = listOf(
                        androidx.navigation.navArgument("uri") { type = androidx.navigation.NavType.StringType }
                    ),
                ) { backStackEntry ->
                    val rawUri = backStackEntry.arguments?.getString("uri").orEmpty()
                    val decodedUri = runCatching { java.net.URLDecoder.decode(rawUri, "UTF-8") }.getOrDefault(rawUri)
                    val videoTrimmer = content.videoTrimmer
                    val parsedUri = runCatching { android.net.Uri.parse(decodedUri) }.getOrNull()
                    if (videoTrimmer != null && parsedUri != null && decodedUri.isNotBlank()) {
                        videoTrimmer(
                            parsedUri,
                            { navController.popBackStack() },
                            { trimmedFile ->
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set(TRIMMED_VIDEO_PATH_KEY, trimmedFile.absolutePath)
                                navController.popBackStack()
                            },
                        )
                    } else if (decodedUri.isBlank() || parsedUri == null) {
                        navController.popBackStack()
                    }
                }
            }
            navigation(route = ShellRoutes.SearchGraph, startDestination = ShellRoutes.SearchRoot) {
                composable(
                    route = ShellRoutes.SearchRoot,
                    enterTransition = { fadeIn(tween(200)) },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = { fadeOut(tween(180)) },
                ) {
                    CompositionLocalProvider(LocalVistaAnimatedVisibilityScope provides this) {
                        content.searchWorkspace(
                            { userId ->
                                navController.navigate(
                                    if (userId == context.userId) {
                                        ShellRoutes.OwnProfileOverlay
                                    } else {
                                        ShellRoutes.userProfile(userId)
                                    },
                                )
                            },
                            { postId ->
                                navController.navigate(ShellRoutes.postDetail(postId))
                            },
                            { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                            null,
                            { navController.navigate(ShellRoutes.QrScanner) },
                        )
                    }
                }
                composable(
                    route = ShellRoutes.SearchWorkspace,
                    enterTransition = { fadeIn(tween(200)) },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = { fadeOut(tween(180)) },
                ) {
                    CompositionLocalProvider(LocalVistaAnimatedVisibilityScope provides this) {
                        content.searchWorkspace(
                            { userId ->
                                navController.navigate(
                                    if (userId == context.userId) {
                                        ShellRoutes.OwnProfileOverlay
                                    } else {
                                        ShellRoutes.userProfile(userId)
                                    },
                                )
                            },
                            { postId ->
                                navController.navigate(ShellRoutes.postDetail(postId))
                            },
                            { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                            { navController.popBackStack() },
                            { navController.navigate(ShellRoutes.QrScanner) },
                        )
                    }
                }
            }
            navigation(route = ShellRoutes.AiGraph, startDestination = ShellRoutes.AiRoot) {
                composable(ShellRoutes.AiRoot) {
                    val aiRouteOverride = remember(navigationSlots) {
                        navigationSlots
                            .firstOrNull { it.key.trim().lowercase() == "ai" }
                            ?.route
                            ?.takeIf { it.isNotBlank() }
                    }
                    content.aiRoot?.invoke(aiRouteOverride) { url, title ->
                        navController.navigate(ShellRoutes.servicesWeb(url, title))
                    } ?: ControlledDetailScreen(ShellTab.Ai)
                }
            }
            navigation(route = ShellRoutes.ServicesGraph, startDestination = ShellRoutes.ServicesRoot) {
                composable(ShellRoutes.ServicesRoot) {
                    content.servicesRoot(
                        { navController.navigate(ShellRoutes.ServicesNearby) },
                        { navController.navigate(ShellRoutes.ServicesGameLaunch) },
                        { navController.navigate(ShellRoutes.ServicesTopGroups) },
                        { navController.navigate(ShellRoutes.ServicesContacts) },
                        { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                        { url, title ->
                            val gamePath = VistaGameUrlHelper.parseGameTargetPath(url)
                            if (gamePath != null) {
                                navigateToGame(targetPath = gamePath, switchToServicesTab = false)
                            } else {
                                navController.navigate(ShellRoutes.servicesWeb(url, title))
                            }
                        },
                        { route ->
                            val gamePath = VistaGameUrlHelper.parseGameTargetPath(route)
                            if (gamePath != null) {
                                navigateToGame(targetPath = gamePath, switchToServicesTab = false)
                            } else {
                                when (route.lowercase()) {
                                    "vista://nearby" -> navController.navigate(ShellRoutes.ServicesNearby)
                                    "vista://game", "vista://games" -> navController.navigate(ShellRoutes.ServicesGameLaunch)
                                    "vista://group", "vista://groups" -> navController.navigate(ShellRoutes.ServicesTopGroups)
                                    "vista://contact", "vista://contacts" -> navController.navigate(ShellRoutes.ServicesContacts)
                                    else -> navController.navigate(ShellRoutes.servicesDetail(route))
                                }
                            }
                        },
                    )
                }
                composable(ShellRoutes.ServicesNearby) {
                    content.servicesNearby(
                        { navController.popBackStack() },
                        { navController.navigate(ShellRoutes.ServicesNearbyLikes) },
                        { userId, _ ->
                            if (userId.isNotBlank()) {
                                navController.navigate(ShellRoutes.userProfile(userId))
                            }
                        },
                        { convId, otherUserId, _, _ ->
                            val targetRoute = convId.ifBlank { otherUserId }
                            if (targetRoute.isNotBlank()) {
                                selectTab(ShellTab.Chat)
                                navController.navigate(ShellRoutes.chatDetail(targetRoute))
                            }
                        },
                    )
                }
                composable(ShellRoutes.ServicesNearbyLikes) {
                    content.servicesNearbyLikes(
                        { navController.popBackStack() },
                        { convId, otherUserId, _, _ ->
                            val targetRoute = convId.ifBlank { otherUserId }
                            if (targetRoute.isNotBlank()) {
                                selectTab(ShellTab.Chat)
                                navController.navigate(ShellRoutes.chatDetail(targetRoute))
                            }
                        },
                    )
                }
                composable(ShellRoutes.ServicesContacts) {
                    content.servicesContacts(
                        { navController.popBackStack() },
                        { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                    )
                }
                composable(ShellRoutes.ServicesTopGroups) {
                    content.servicesTopGroups(
                        ShellTopGroupsActions(
                            onBack = { navController.popBackStack() },
                            onOpenGroupChat = { groupId, title ->
                                activeChatTitle = title.ifBlank { "گروه" }
                                selectTab(ShellTab.Chat)
                                navController.navigate(ShellRoutes.chatDetail(groupId))
                            },
                            onCreateGroup = {
                                selectTab(ShellTab.Chat)
                                navController.navigate(ShellRoutes.chatNewMessage(groupMode = true))
                            },
                        ),
                    )
                }
                composable(
                    route = ShellRoutes.ServicesGameLaunchRoute,
                    arguments = listOf(
                        navArgument("targetPath") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val rawTargetPath = entry.arguments?.getString("targetPath")
                    val decodedTargetPath = rawTargetPath?.takeIf { it.isNotBlank() }?.let { candidate ->
                        if (candidate.startsWith("/")) candidate
                        else runCatching { java.net.URLDecoder.decode(candidate, "UTF-8") }.getOrDefault(candidate)
                    }
                    content.servicesGameLaunch(
                        decodedTargetPath,
                        { navController.popBackStack() },
                        { url, title ->
                            navController.navigate(ShellRoutes.servicesWeb(url, title)) {
                                popUpTo(ShellRoutes.ServicesGameLaunchRoute) { inclusive = true }
                            }
                        },
                    )
                }
                composable(
                    route = ShellRoutes.ServicesWebRoute,
                    arguments = listOf(
                        navArgument("url") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val url = entry.arguments?.getString("url").orEmpty()
                    val title = entry.arguments?.getString("title").orEmpty()
                    content.servicesWeb(url, title) {
                        navController.popBackStack()
                    }
                }
                composable(ShellRoutes.ServicesDetailRoute) {
                    navController.popBackStack()
                }
            }
            navigation(route = ShellRoutes.ChatGraph, startDestination = ShellRoutes.ChatRoot) {
                composable(ShellRoutes.ChatRoot) {
                    content.chatRoot(
                            { reference, title ->
                                activeChatTitle = title.ifBlank { "پیام‌ها" }
                                navController.navigate(ShellRoutes.chatDetail(reference))
                            },
                            { navController.navigate(ShellRoutes.chatNewMessage(groupMode = false)) },
                    )
                }
                composable(
                    route = ShellRoutes.ChatNewMessageRoute,
                    arguments = listOf(
                        navArgument("group") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
                ) {
                    content.chatNewMessage(navController::popBackStack) { reference, title ->
                            activeChatTitle = title.ifBlank { "پیام‌ها" }
                            navController.navigate(ShellRoutes.chatDetail(reference)) {
                                popUpTo(ShellRoutes.ChatNewMessageRoute) { inclusive = true }
                            }
                    }
                }
                composable(
                    route = ShellRoutes.ChatDetailRoute,
                    arguments = listOf(
                        navArgument("reference") { type = NavType.StringType },
                        navArgument("messageId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    content.chatDetail(
                        entry.arguments?.getString("reference").orEmpty(),
                        entry.arguments?.getString("messageId"),
                        activeChatTitle,
                        navController::popBackStack,
                        { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                        { conversationId, title ->
                            activeChatTitle = title.ifBlank { "گفتگوی محرمانه" }
                            navController.navigate(ShellRoutes.chatDetail(conversationId))
                        },
                        { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                    )
                }
            }
            navigation(route = ShellRoutes.ProfileGraph, startDestination = ShellRoutes.ProfileRoot) {
                composable(ShellRoutes.ProfileRoot) {
                    content.ownProfile(
                        { postId ->
                            navController.navigate(ShellRoutes.postDetail(postId))
                        },
                        {
                            navController.navigate(ShellRoutes.SettingsRoot)
                        },
                        onLogout,
                        { userId, initialTab ->
                            navController.navigate(ShellRoutes.userFollow(userId, initialTab))
                        },
                        {
                            navController.navigate(ShellRoutes.QrScanner)
                        },
                        {
                            navController.navigate(ShellRoutes.EditProfile)
                        },
                        {
                            navController.navigate(ShellRoutes.StoryCreate)
                        },
                        { postId ->
                            navController.navigate(ShellRoutes.reels(postId))
                        },
                        {
                            navController.navigate(ShellRoutes.AddPost)
                        },
                        { uri ->
                            navController.navigate(ShellRoutes.storyCreate(uri.toString()))
                        },
                        {
                            navController.navigate(ShellRoutes.PricingPage)
                        },
                        { uid ->
                            navController.navigate(
                                if (uid == context.userId) ShellRoutes.OwnProfileOverlay else ShellRoutes.userProfile(uid),
                            )
                        },
                        { tag ->
                            navController.navigate(ShellRoutes.hashtag(tag))
                        },
                        { url ->
                            navController.navigate(ShellRoutes.servicesWeb(url, "پیوند"))
                        },
                        { name, lat, lon ->
                            navController.navigate(ShellRoutes.location(name, lat, lon))
                        },
                    )
                }
                composable(ShellRoutes.SettingsRoot) {
                    content.settingsRoot(
                        { navController.popBackStack() },
                        { navController.navigate(ShellRoutes.EditProfile) },
                        { navController.navigate(ShellRoutes.PricingPage) },
                        { navController.navigate(ShellRoutes.userProfile(context.userId)) },
                        { navController.navigate(ShellRoutes.PrivacySecurity) },
                        { navController.navigate(ShellRoutes.NotificationSettings) },
                        { navController.navigate(ShellRoutes.ThemeSettings) },
                        { navController.navigate(ShellRoutes.DataStorage) },
                        { navController.navigate(ShellRoutes.SavedPosts) },
                        { navController.navigate(ShellRoutes.ChangePassword) },
                        { navController.navigate(ShellRoutes.VerificationRequest) },
                        { navController.navigate(ShellRoutes.TermsConditions) },
                        { navController.navigate(ShellRoutes.AboutSettings) },
                        onLogout,
                    )
                }
                composable(ShellRoutes.EditProfile) {
                    content.editProfile { navController.popBackStack() }
                }
                composable(ShellRoutes.PricingPage) {
                    content.pricingPage { navController.popBackStack() }
                }
                composable(ShellRoutes.BadgeStore) {
                    (content.badgeStore ?: content.pricingPage) { navController.popBackStack() }
                }
                composable(ShellRoutes.PrivacySecurity) {
                    content.privacySecurity(
                        { navController.popBackStack() },
                        { navController.navigate(ShellRoutes.BlockedUsers) },
                        { navController.navigate(ShellRoutes.ActiveSessions) },
                        { navController.navigate(ShellRoutes.DeleteAccount) },
                        { navController.navigate(ShellRoutes.TwoFactorSettings) },
                    )
                }
                composable(ShellRoutes.TwoFactorSettings) {
                    content.twoFactorSettings?.invoke { navController.popBackStack() }
                }
                composable(ShellRoutes.DeleteAccount) {
                    content.deleteAccount?.invoke(
                        { navController.popBackStack() },
                        onLogout,
                    )
                }
                composable(ShellRoutes.ActiveSessions) {
                    content.activeSessions { navController.popBackStack() }
                }
                composable(ShellRoutes.BlockedUsers) {
                    content.blockedUsers { navController.popBackStack() }
                }
                composable(ShellRoutes.NotificationSettings) {
                    content.notificationSettings { navController.popBackStack() }
                }
                composable(ShellRoutes.ThemeSettings) {
                    content.themeSettings { navController.popBackStack() }
                }
                composable(ShellRoutes.DataStorage) {
                    content.dataStorage { navController.popBackStack() }
                }
                composable(ShellRoutes.SavedPosts) {
                    content.savedPosts(
                        { navController.popBackStack() },
                        { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                        { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                    )
                }
                composable(ShellRoutes.ChangePassword) {
                    content.changePassword { navController.popBackStack() }
                }
                composable(ShellRoutes.VerificationRequest) {
                    content.verificationRequest { navController.popBackStack() }
                }
                composable(ShellRoutes.TermsConditions) {
                    content.termsConditions { navController.popBackStack() }
                }
                composable(ShellRoutes.AboutSettings) {
                    content.aboutSettings(
                        { navController.popBackStack() },
                        { navController.navigate(ShellRoutes.AboutSlideshow) },
                        { navController.navigate(ShellRoutes.TermsConditions) },
                        { navController.navigate(ShellRoutes.ContactUs) },
                        { navController.navigate(ShellRoutes.PrivacyPolicy) },
                        { navController.navigate(ShellRoutes.FAQPage) },
                        { navController.navigate(ShellRoutes.TickGuide) },
                    )
                }
                composable(ShellRoutes.TickGuide) {
                    content.tickGuide?.invoke(
                        { navController.popBackStack() },
                        { navController.navigate(ShellRoutes.PricingPage) },
                    )
                }
                composable(ShellRoutes.AboutSlideshow) {
                    content.aboutSlideshow { navController.popBackStack() }
                }
                composable(ShellRoutes.ContactUs) {
                    content.contactUs(
                        { navController.popBackStack() },
                        { conversationId, title ->
                            activeChatTitle = title.ifBlank { "پشتیبانی ویستا" }
                            selectTab(ShellTab.Chat)
                            navController.navigate(ShellRoutes.chatDetail(conversationId))
                        },
                    )
                }
                composable(ShellRoutes.PrivacyPolicy) {
                    content.privacyPolicy { navController.popBackStack() }
                }
                composable(ShellRoutes.FAQPage) {
                    content.faqPage { navController.popBackStack() }
                }
            }
            composable(
                route = ShellRoutes.ReelsRoute,
                arguments = listOf(
                    navArgument("postId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId")
                val reels = content.reels
                if (reels != null) {
                    reels(
                        postId,
                        { navController.popBackStack() },
                        { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                        { pId -> navController.navigate(ShellRoutes.postDetail(pId)) },
                        { _ -> },
                        { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                    )
                } else {
                    navController.popBackStack()
                }
            }
            composable(
                route = ShellRoutes.PostDetailRoute,
                arguments = listOf(navArgument("reference") { type = NavType.StringType }),
            ) {
                content.postDetail(
                    { navController.popBackStack() },
                    { userId ->
                        navController.navigate(
                            if (userId == context.userId) {
                                ShellRoutes.OwnProfileOverlay
                            } else {
                                ShellRoutes.userProfile(userId)
                            },
                        )
                    },
                    { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                    { postId -> navController.navigate(ShellRoutes.appeal(postId)) },
                    { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                    { loc -> navController.navigate(ShellRoutes.location(loc)) },
                    { conversationId, title ->
                        activeChatTitle = title.ifBlank { "اتاق اسپرینت" }
                        navController.navigate(ShellRoutes.chatDetail(conversationId))
                    },
                )
            }
            composable(
                route = ShellRoutes.HashtagRoute,
                arguments = listOf(navArgument("tag") { type = NavType.StringType }),
            ) { backStackEntry ->
                content.hashtagPosts(
                    java.net.URLDecoder.decode(backStackEntry.arguments?.getString("tag").orEmpty(), "UTF-8"),
                    { navController.popBackStack() },
                    { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                    { userId -> navController.navigate(ShellRoutes.userProfile(userId)) },
                    { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                    { loc -> navController.navigate(ShellRoutes.location(loc)) },
                )
            }
            composable(
                route = ShellRoutes.LocationRoute,
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType },
                    navArgument("lat") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("lon") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { backStackEntry ->
                val rawName = backStackEntry.arguments?.getString("name").orEmpty()
                val decodedName = runCatching {
                    java.net.URLDecoder.decode(rawName, "UTF-8")
                }.getOrDefault(rawName)
                val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull()
                val lon = backStackEntry.arguments?.getString("lon")?.toDoubleOrNull()
                content.locationPosts(
                    ShellLocationPostsRequest(
                        locationName = decodedName,
                        latitude = lat,
                        longitude = lon,
                        onBack = { navController.popBackStack() },
                        onPostClick = { postId -> navController.navigate(ShellRoutes.postDetail(postId)) },
                        onAuthorClick = { userId ->
                            navController.navigate(
                                if (userId == context.userId) {
                                    ShellRoutes.OwnProfileOverlay
                                } else {
                                    ShellRoutes.userProfile(userId)
                                },
                            )
                        },
                        onHashtagClick = { tag -> navController.navigate(ShellRoutes.hashtag(tag)) },
                        onLocationClick = { name, targetLat, targetLon ->
                            navController.navigate(ShellRoutes.location(name, targetLat, targetLon))
                        },
                        onNavigateToStoryEditor = { uri -> navController.navigate(ShellRoutes.storyCreate(uri.toString())) },
                        onOpenLink = { url ->
                            if (!internalLinkNavigator.openUrl(url)) {
                                runCatching { uriHandler.openUri(url) }
                            }
                        },
                    ),
                )
            }
            composable(
                route = ShellRoutes.UserProfileRoute,
                arguments = listOf(navArgument("userId") { type = NavType.StringType }),
            ) { profileEntry ->
                val userId = profileEntry.arguments?.getString("userId").orEmpty()
                content.userProfile(
                    userId,
                    { navController.popBackStack() },
                    {
                        navController.navigate(ShellRoutes.OwnProfileOverlay)
                    },
                    { postId ->
                        navController.navigate(ShellRoutes.postDetail(postId))
                    },
                    { targetUserId, initialTab ->
                        navController.navigate(ShellRoutes.userFollow(targetUserId, initialTab))
                    },
                    { chatUserId ->
                        navController.navigate(ShellRoutes.chatDetail(chatUserId))
                    },
                    { postId ->
                        navController.navigate(ShellRoutes.reels(postId))
                    },
                    { uri ->
                        navController.navigate(ShellRoutes.storyCreate(uri.toString()))
                    },
                    {
                        navController.navigate(ShellRoutes.PricingPage)
                    },
                    { uid ->
                        navController.navigate(
                            if (uid == context.userId) ShellRoutes.OwnProfileOverlay else ShellRoutes.userProfile(uid),
                        )
                    },
                    { tag ->
                        navController.navigate(ShellRoutes.hashtag(tag))
                    },
                    { url ->
                        navController.navigate(ShellRoutes.servicesWeb(url, "پیوند"))
                    },
                    { name, lat, lon ->
                        navController.navigate(ShellRoutes.location(name, lat, lon))
                    },
                )
            }
            composable(ShellRoutes.OwnProfileOverlay) {
                content.ownProfile(
                    { postId ->
                        navController.navigate(ShellRoutes.postDetail(postId))
                    },
                    {
                        navController.navigate(ShellRoutes.SettingsRoot)
                    },
                    onLogout,
                    { userId, initialTab ->
                        navController.navigate(ShellRoutes.userFollow(userId, initialTab))
                    },
                    {
                        navController.navigate(ShellRoutes.QrScanner)
                    },
                    {
                        navController.navigate(ShellRoutes.EditProfile)
                    },
                    {
                        navController.navigate(ShellRoutes.StoryCreate)
                    },
                    { postId ->
                        navController.navigate(ShellRoutes.reels(postId))
                    },
                    {
                        navController.navigate(ShellRoutes.AddPost)
                    },
                    { uri ->
                        navController.navigate(ShellRoutes.storyCreate(uri.toString()))
                    },
                    {
                        navController.navigate(ShellRoutes.PricingPage)
                    },
                    { uid ->
                        navController.navigate(
                            if (uid == context.userId) ShellRoutes.OwnProfileOverlay else ShellRoutes.userProfile(uid),
                        )
                    },
                    { tag ->
                        navController.navigate(ShellRoutes.hashtag(tag))
                    },
                    { url ->
                        navController.navigate(ShellRoutes.servicesWeb(url, "پیوند"))
                    },
                    { name, lat, lon ->
                        navController.navigate(ShellRoutes.location(name, lat, lon))
                    },
                )
            }
            composable(
                route = ShellRoutes.UserFollowRoute,
                arguments = listOf(
                    navArgument("userId") { type = NavType.StringType },
                    navArgument("initialTab") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) { entry ->
                val targetUserId = entry.arguments?.getString("userId").orEmpty()
                val initialTab = entry.arguments?.getInt("initialTab") ?: 0
                content.followersFollowing(
                    targetUserId,
                    initialTab,
                    { navController.popBackStack() },
                    { clickedUserId ->
                        if (clickedUserId == context.userId) {
                            selectTab(ShellTab.Profile)
                        } else {
                            navController.navigate(ShellRoutes.userProfile(clickedUserId))
                        }
                    },
                )
            }
            composable(ShellRoutes.QrScanner) {
                content.qrScanner(
                    { navController.popBackStack() },
                    { userFound ->
                        navController.popBackStack()
                        navController.navigate(ShellRoutes.userProfile(userFound))
                    },
                )
            }
        }
        }
        val imeDensity = LocalDensity.current
        val isImeOpen = WindowInsets.ime.getBottom(imeDensity) > WindowInsets.navigationBars.getBottom(imeDensity)
        val islandVisible = showBottomIsland && isBottomIslandVisible && !isStoryOverlayOpen && !(selectedTab == ShellTab.Ai && isImeOpen)
        val hasUpdateBar = showUpdateBar
        val snackbarBottomPadding by animateDpAsState(
            targetValue = when {
                islandVisible && hasUpdateBar -> 152.dp
                islandVisible -> 126.dp
                hasUpdateBar -> 54.dp
                else -> 20.dp
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "snackbarBottomPadding",
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = snackbarBottomPadding),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            val islandGlassReady = showBottomIsland && (
                !routeOwnsOwnGlassSource || activeChildGlassState != null
                )
            AnimatedVisibility(
                visible = islandVisible,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + fadeIn(animationSpec = tween(200)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 250),
                ) + fadeOut(animationSpec = tween(150)),
            ) {
                VistaBottomIsland(
                    selectedTab = selectedTab,
                    glassState = bottomIslandGlassState,
                    chatBadgeCount = content.chatBadgeCount,
                    navigationSlots = navigationSlots,
                    showNavigationLabels = showNavigationLabels,
                    hasBottomBarBelow = hasUpdateBar,
                    useBackdropBlur = selectedTab != ShellTab.Ai && (islandGlassReady || !showBottomIsland),
                    onSelect = { tab, routeOverride, label ->
                        val customRoute = routeOverride.trim()
                        val defaultRoutes = when (tab) {
                            ShellTab.Feed -> setOf("", "vista://feed", "/feed")
                            ShellTab.Search -> setOf("", "vista://search", "vista://explore", "/explore", "/search")
                            ShellTab.Ai -> setOf("", "vista://ai", "https://ai.cafevista.ir")
                            ShellTab.Services -> setOf("", "vista://services", "/services")
                            ShellTab.Chat -> setOf("", "vista://chat", "vista://messages", "/messages")
                            ShellTab.Profile -> setOf("", "vista://profile", "/profile")
                        }
                        if (tab != ShellTab.Ai && customRoute.lowercase() !in defaultRoutes) {
                            val gamePath = VistaGameUrlHelper.parseGameTargetPath(customRoute)
                            when {
                                gamePath != null -> navigateToGame(targetPath = gamePath, switchToServicesTab = false)
                                internalLinkNavigator.openUrl(customRoute) -> Unit
                                customRoute.startsWith("https://", ignoreCase = true) || customRoute.startsWith("http://", ignoreCase = true) ->
                                    navController.navigate(ShellRoutes.servicesWeb(customRoute, label))
                                else -> selectTab(tab)
                            }
                        } else if (tab == ShellTab.Feed) {
                            isBottomIslandVisible = true
                            if (selectedTab == ShellTab.Feed && atRoot) {
                                homeTabClickFlow.tryEmit(Unit)
                            } else {
                                selectTab(tab)
                            }
                        } else {
                            selectTab(tab)
                        }
                    },
                    onOpenCustomSlot = { route, label ->
                        val trimmed = route.trim()
                        val gamePath = VistaGameUrlHelper.parseGameTargetPath(trimmed)
                        when {
                            gamePath != null -> navigateToGame(targetPath = gamePath, switchToServicesTab = false)
                            trimmed.equals("https://ai.cafevista.ir", ignoreCase = true) ||
                                trimmed.lowercase().startsWith("https://ai.cafevista.ir/") -> selectTab(ShellTab.Ai)
                            trimmed.isNotBlank() && internalLinkNavigator.openUrl(trimmed) -> Unit
                            trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true) ->
                                navController.navigate(ShellRoutes.servicesWeb(trimmed, label))
                            else -> selectTab(ShellTab.Services)
                        }
                    },
                )
            }
            AnimatedVisibility(
                visible = showUpdateBar,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 220),
                ) + fadeOut(animationSpec = tween(140)),
            ) {
                updateBarState?.let { barState ->
                    VistaUpdateBar(
                        state = barState,
                        onClick = onUpdateBarClick,
                    )
                }
            }
        }
        }
        }
        if (isStoryOverlayOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent),
            ) {
                val closeOverlay: () -> Unit = {
                    activeStoryOverlayUserId = null
                    activeStoryOverlayIndex = null
                }
                val openProfileFromOverlay: (String) -> Unit = { userId ->
                    closeOverlay()
                    if (userId == context.userId) selectTab(ShellTab.Profile)
                    else navController.navigate(ShellRoutes.userProfile(userId))
                }
                val openLinkFromOverlay: (String) -> Unit = { url ->
                    closeOverlay()
                    if (!internalLinkNavigator.openUrl(url)) {
                        runCatching { uriHandler.openUri(url) }
                    }
                }
                val openHashtagFromOverlay: (String) -> Unit = { tag ->
                    closeOverlay()
                    navController.navigate(ShellRoutes.hashtag(tag))
                }
                val openLocationFromOverlay: (String, Double?, Double?) -> Unit = { name, lat, lon ->
                    closeOverlay()
                    navController.navigate(ShellRoutes.location(name, lat, lon))
                }

                val overlayUserId = activeStoryOverlayUserId
                val overlayUserIndex = activeStoryOverlayIndex
                val overlayComposable = content.storyPlayerOverlay
                if (overlayUserId != null && overlayComposable != null) {
                    overlayComposable(
                        overlayUserId,
                        closeOverlay,
                        openProfileFromOverlay,
                        openLinkFromOverlay,
                        openHashtagFromOverlay,
                        openLocationFromOverlay,
                    )
                } else if (overlayUserIndex != null) {
                    content.storyPlayer(
                        overlayUserIndex,
                        closeOverlay,
                        openProfileFromOverlay,
                        openLinkFromOverlay,
                        openHashtagFromOverlay,
                        openLocationFromOverlay,
                    )
                }
            }
        }
    }
}
}

@Composable
private fun VistaShellSystemBars(
    forceDarkNavBar: Boolean = false,
    forceDarkStatusBar: Boolean = false,
) {
    val view = LocalView.current
    val shellBackground = MaterialTheme.colorScheme.background
    val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
                @Suppress("DEPRECATION")
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = if (forceDarkStatusBar) false else lightBars
                isAppearanceLightNavigationBars = if (forceDarkNavBar) false else lightBars
            }
        }
    }
}

@Composable
private fun VistaBottomIsland(
    selectedTab: ShellTab,
    glassState: VistaGlassState,
    chatBadgeCount: Int,
    onSelect: (tab: ShellTab, routeOverride: String, label: String) -> Unit,
    onOpenCustomSlot: (route: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
    navigationSlots: List<ShellNavigationSlotOverride> = emptyList(),
    showNavigationLabels: Boolean = false,
    hasBottomBarBelow: Boolean = false,
    useBackdropBlur: Boolean = true,
) {
    val density = LocalDensity.current
    val bottomInset = if (hasBottomBarBelow) {
        0.dp
    } else {
        with(density) {
            maxOf(
                WindowInsets.navigationBars.getBottom(density),
                WindowInsets.ime.getBottom(density),
            ).toDp()
        }
    }
    val bottomMargin = if (hasBottomBarBelow) 6.dp else 12.dp + bottomInset
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val isDark = !isLight
    val pillShape = RoundedCornerShape(VistaRadii.Pill)
    val surfaceModifier = if (useBackdropBlur) {
        Modifier
            .padding(start = 18.dp, end = 18.dp, bottom = bottomMargin)
            .fillMaxWidth()
            .height(58.dp)
            .vistaGlass(
                state = glassState,
                shape = pillShape,
                tint = if (isDark) Color(0xFF16191E) else Color.White,
                isDark = isDark,
                blurRadius = VistaGlassTokens.BarBlur,
                tintAlphaOverride = if (isDark) 0.58f else 0.60f,
                drawHighlight = true,
                rimWidth = 0.6.dp,
                shadowElevation = 5.dp,
            )
    } else {
        Modifier
            .padding(start = 18.dp, end = 18.dp, bottom = bottomMargin)
            .fillMaxWidth()
            .height(58.dp)
            .shadow(elevation = 6.dp, shape = pillShape, clip = false)
            .border(
                width = 0.6.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                shape = pillShape,
            )
    }
    val outerModifier = modifier
        .fillMaxWidth()
        .height((if (hasBottomBarBelow) 62.dp else 72.dp) + bottomInset)
        .let { baseModifier ->
            if (useBackdropBlur) {
                baseModifier.vistaGlassHalo(
                    state = glassState,
                    isDark = isDark,
                    blurRadius = 16.dp,
                    startOffsetFraction = 0.22f,
                    maxAlpha = if (isDark) 0.28f else 0.30f,
                )
            } else {
                baseModifier
            }
        }
    Box(
        modifier = outerModifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = surfaceModifier,
            shape = pillShape,
            color = if (useBackdropBlur) {
                Color.Transparent
            } else if (isDark) {
                Color(0xFF16191E).copy(alpha = 0.94f)
            } else {
                Color.White.copy(alpha = 0.94f)
            },
            shadowElevation = 0.dp,
        ) {
            val slotMap = remember(navigationSlots) {
                buildMap {
                    navigationSlots.forEach { slot ->
                        val rawKey = slot.key.trim().lowercase()
                        val normalizedKey = if (rawKey == "explore") "search" else rawKey
                        if (normalizedKey.isNotBlank() && (!containsKey(normalizedKey) || rawKey == normalizedKey)) {
                            put(normalizedKey, slot)
                        }
                    }
                }
            }
            val visibleEntries = remember(slotMap) {
                val builtinKeys = ShellTab.entries.map { it.name.lowercase() }.toSet()
                val builtins = ShellTab.entries
                    .filter { tab ->
                        tab == ShellTab.Feed || (slotMap[tab.name.lowercase()]?.visible != false)
                    }
                    .map { tab ->
                        val slot = slotMap[tab.name.lowercase()]
                        IslandSlotEntry.Builtin(
                            tab = tab,
                            slot = slot,
                            sortOrder = slot?.sortOrder ?: tab.ordinal,
                            tieBreaker = tab.ordinal,
                        )
                    }
                val custom = slotMap.entries
                    .filter { (key, slot) -> key !in builtinKeys && slot.visible && (slot.route.isNotBlank() || slot.label.isNotBlank()) }
                    .mapIndexed { idx, (_, slot) ->
                        IslandSlotEntry.Custom(
                            slot = slot,
                            sortOrder = slot.sortOrder,
                            tieBreaker = 100 + idx,
                        )
                    }
                (builtins + custom).sortedWith(compareBy({ it.sortOrder }, { it.tieBreaker }))
            }
            val selectedIndex = visibleEntries
                .indexOfFirst { it is IslandSlotEntry.Builtin && it.tab == selectedTab }
                .coerceAtLeast(0)
            val tabCount = visibleEntries.size.coerceAtLeast(1)
            val activeColor = MaterialTheme.colorScheme.primary
            val inactiveColor = if (isLight) Color(0xFF656C76) else Color(0xFF8A919C)
            val animatedIndexState = animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "nav_sliding_pill_index",
            )
            val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
            val rtlSign = if (isRtl) -1f else 1f
            val tabSpacing = 3.dp
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val slotWidth = ((maxWidth - tabSpacing * (tabCount - 1)) / tabCount).coerceAtLeast(0.dp)
                val slotStepPx = with(density) { (slotWidth + tabSpacing).toPx() }
                // Pure graphicsLayer translationX with explicit RTL sign — zero layout invalidation
                // and zero vistaGlassSource rebuild when switching tabs.
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .height(50.dp)
                        .graphicsLayer {
                            translationX = rtlSign * slotStepPx * animatedIndexState.value
                        }
                        .clip(RoundedCornerShape(VistaRadii.XXLarge))
                        .background(
                            activeColor.copy(alpha = if (isLight) 0.10f else 0.17f),
                            RoundedCornerShape(VistaRadii.XXLarge),
                        ),
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tabSpacing),
                ) {
                    val haptics = rememberVistaHaptics()
                    visibleEntries.forEach { entry ->
                        when (entry) {
                            is IslandSlotEntry.Builtin -> {
                                val tab = entry.tab
                                val slot = entry.slot
                                val tabLabel = slot?.label?.takeIf { it.isNotBlank() } ?: tab.labelFa
                                val visibleLabel = if (showNavigationLabels) {
                                    slot?.label?.trim()?.takeIf { it.isNotEmpty() }
                                } else {
                                    null
                                }
                                val slotBadgeText = slot?.badgeText?.trim().orEmpty()
                                val selected = tab == selectedTab
                                val tabInteractionSource = remember { MutableInteractionSource() }
                                val isTabPressed by tabInteractionSource.collectIsPressedAsState()
                                val tabScaleState = animateFloatAsState(
                                    targetValue = if (isTabPressed) 0.90f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                    label = "tab_press_scale_${tab.name}",
                                )
                                val tabIconColor by animateColorAsState(
                                    targetValue = if (selected) activeColor else inactiveColor,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "tab_color_${tab.name}",
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("shell-tab-${tab.name.lowercase()}")
                                        .graphicsLayer {
                                            val s = tabScaleState.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .clip(RoundedCornerShape(VistaRadii.XXLarge))
                                        .clickable(
                                            interactionSource = tabInteractionSource,
                                            indication = ripple(bounded = true),
                                            onClick = {
                                                haptics.tap()
                                                onSelect(tab, slot?.route.orEmpty(), tabLabel)
                                            },
                                        )
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = tabLabel
                                            role = Role.Tab
                                            this.selected = selected
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VistaBottomIslandTabContent(
                                        tab = tab,
                                        selected = selected,
                                        iconColor = tabIconColor,
                                        iconOverride = slot?.icon.orEmpty(),
                                        visibleLabel = visibleLabel,
                                        badgeText = slotBadgeText,
                                        chatBadgeCount = if (tab == ShellTab.Chat) chatBadgeCount else 0,
                                        chatBadgeBorderColor = if (isDark) Color(0xFF16191E) else Color.White,
                                    )
                                }
                            }
                            is IslandSlotEntry.Custom -> {
                                val slot = entry.slot
                                val customLabel = slot.label.ifBlank { slot.key }
                                val visibleLabel = if (showNavigationLabels) {
                                    slot.label.trim().takeIf { it.isNotEmpty() }
                                } else {
                                    null
                                }
                                val slotBadgeText = slot.badgeText.trim()
                                val tabInteractionSource = remember { MutableInteractionSource() }
                                val isTabPressed by tabInteractionSource.collectIsPressedAsState()
                                val tabScaleState = animateFloatAsState(
                                    targetValue = if (isTabPressed) 0.90f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                    label = "tab_press_scale_${slot.key}",
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("shell-tab-${slot.key.lowercase()}")
                                        .graphicsLayer {
                                            val s = tabScaleState.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .clip(RoundedCornerShape(VistaRadii.XXLarge))
                                        .clickable(
                                            interactionSource = tabInteractionSource,
                                            indication = ripple(bounded = true),
                                            onClick = {
                                                haptics.tap()
                                                onOpenCustomSlot(slot.route, customLabel)
                                            },
                                        )
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = customLabel
                                            role = Role.Tab
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VistaBottomIslandTabContent(
                                        tab = ShellTab.Ai,
                                        selected = false,
                                        iconColor = inactiveColor,
                                        iconOverride = slot.icon,
                                        visibleLabel = visibleLabel,
                                        badgeText = slotBadgeText,
                                        chatBadgeCount = 0,
                                        chatBadgeBorderColor = if (isDark) Color(0xFF16191E) else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun VistaBottomIslandTabContent(
    tab: ShellTab,
    selected: Boolean,
    iconColor: Color,
    iconOverride: String,
    visibleLabel: String?,
    badgeText: String,
    chatBadgeCount: Int,
    chatBadgeBorderColor: Color,
) {
    val iconSize = if (visibleLabel != null) 20.dp else 24.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 2.dp),
    ) {
        VistaBadgedBox(
            badge = {
                if (tab == ShellTab.Chat && chatBadgeCount > 0) {
                    VistaNotificationBadge(
                        count = chatBadgeCount,
                        borderColor = chatBadgeBorderColor,
                        modifier = Modifier.testTag("shell-chat-badge"),
                    )
                } else if (badgeText.isNotBlank() && !(tab == ShellTab.Ai && badgeText.equals("AI", ignoreCase = true))) {
                    Surface(
                        shape = RoundedCornerShape(VistaRadii.Small),
                        color = ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors.ViuBlueDeep,
                    ) {
                        Text(
                            text = badgeText.take(6),
                            color = Color.White,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                        )
                    }
                }
            },
        ) {
            val iconScale = remember { androidx.compose.animation.core.Animatable(1f) }
            var wasSelected by remember { mutableStateOf(selected) }
            LaunchedEffect(selected) {
                if (selected && !wasSelected) {
                    iconScale.snapTo(0.88f)
                    iconScale.animateTo(1.10f, VistaMotion.MicroBounceSpring)
                    iconScale.animateTo(1.0f, VistaMotion.PressSpring)
                }
                wasSelected = selected
            }
            VistaNavigationIcon(
                tab = tab,
                selected = selected,
                color = iconColor,
                iconOverride = iconOverride,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                    },
            )
        }
        if (!visibleLabel.isNullOrBlank()) {
            Text(
                text = visibleLabel,
                color = iconColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}


@Composable
private fun ServicesPlaceholderScreen(onDetails: () -> Unit) {
    var showInfo by rememberSaveable { mutableStateOf(false) }
    PlaceholderLayout(
        title = "زیرساخت خدمات آماده است",
        message = "هیچ سرویس محصولی در DSN-01 پیاده‌سازی نشده است.",
        onDetails = onDetails,
    ) {
        VistaButton(
            onClick = { showInfo = true },
            variant = VistaButtonVariant.Outline,
            modifier = Modifier.padding(top = VistaSpacing.Large),
        ) { Text("درباره این placeholder") }
    }
    VistaBottomSheet(
        visible = showInfo,
        title = "محدوده DSN-01",
        onDismiss = { showInfo = false },
    ) {
        Text("این تب فقط مالکیت navigation و Design System را اثبات می‌کند.")
    }
}

@Composable
private fun ChatPlaceholderScreen(onDetails: () -> Unit) {
    PlaceholderLayout(
        title = "زیرساخت گفت‌وگو آماده است",
        message = "پیام، WebSocket و repository خارج از محدوده این فاز هستند.",
        onDetails = onDetails,
    )
}

@Composable
private fun PlaceholderLayout(
    title: String,
    message: String,
    onDetails: () -> Unit,
    content: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VistaLayout.ScreenHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VistaEmptyState(title = title, message = message)
        content()
        VistaButton(
            onClick = onDetails,
            variant = VistaButtonVariant.Text,
            modifier = Modifier.padding(top = VistaSpacing.Medium),
        ) { Text("بررسی back stack کنترل‌شده") }
    }
}

@Composable
private fun ControlledDetailScreen(tab: ShellTab) {
    VistaSurface(
        modifier = Modifier
            .fillMaxSize()
            .padding(VistaLayout.ScreenHorizontal),
    ) {
        Column(
            modifier = Modifier.padding(VistaLayout.ScreenHorizontal),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${tab.labelFa}: مقصد داخلی کنترل‌شده")
            Text(
                "این مقصد فقط برای اثبات back stack مستقل است.",
                modifier = Modifier.padding(top = VistaSpacing.Small),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private sealed interface IslandSlotEntry {
    val sortOrder: Int
    val tieBreaker: Int

    data class Builtin(
        val tab: ShellTab,
        val slot: ShellNavigationSlotOverride?,
        override val sortOrder: Int,
        override val tieBreaker: Int,
    ) : IslandSlotEntry

    data class Custom(
        val slot: ShellNavigationSlotOverride,
        override val sortOrder: Int,
        override val tieBreaker: Int,
    ) : IslandSlotEntry
}

private fun NavDestination.toShellTab(): ShellTab = when {
    hierarchy.any { it.route == ShellRoutes.FeedGraph } -> ShellTab.Feed
    hierarchy.any { it.route == ShellRoutes.SearchGraph } -> ShellTab.Search
    hierarchy.any { it.route == ShellRoutes.AiGraph } -> ShellTab.Ai
    hierarchy.any { it.route == ShellRoutes.ServicesGraph } -> ShellTab.Services
    hierarchy.any { it.route == ShellRoutes.ChatGraph } -> ShellTab.Chat
    hierarchy.any { it.route == ShellRoutes.ProfileGraph } -> ShellTab.Profile
    else -> ShellTab.Feed
}

private fun NavDestination.isTabRoot(): Boolean =
    route == ShellRoutes.FeedRoot ||
        route == ShellRoutes.SearchRoot ||
        route == ShellRoutes.AiRoot ||
        route == ShellRoutes.ServicesRoot ||
        route == ShellRoutes.ChatRoot ||
        route == ShellRoutes.ProfileRoot

private fun ShellTab.graphRoute(): String = when (this) {
    ShellTab.Feed -> ShellRoutes.FeedGraph
    ShellTab.Search -> ShellRoutes.SearchGraph
    ShellTab.Ai -> ShellRoutes.AiGraph
    ShellTab.Services -> ShellRoutes.ServicesGraph
    ShellTab.Chat -> ShellRoutes.ChatGraph
    ShellTab.Profile -> ShellRoutes.ProfileGraph
}

private fun ShellTab.rootRoute(): String = when (this) {
    ShellTab.Feed -> ShellRoutes.FeedRoot
    ShellTab.Search -> ShellRoutes.SearchRoot
    ShellTab.Ai -> ShellRoutes.AiRoot
    ShellTab.Services -> ShellRoutes.ServicesRoot
    ShellTab.Chat -> ShellRoutes.ChatRoot
    ShellTab.Profile -> ShellRoutes.ProfileRoot
}
