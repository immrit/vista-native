package ir.coffevista.vista_native.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.coffevista.vista_native.features.stories.domain.StoryUser
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.ui.player.StoryPlayerViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.toRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ir.coffevista.vista_native.BuildConfig
import ir.coffevista.vista_native.R
import ir.coffevista.vista_native.core.common.StoreChannel
import ir.coffevista.vista_native.features.auth.AuthScreen
import ir.coffevista.vista_native.features.auth.AuthViewModel
import ir.coffevista.vista_native.features.auth.BiometricLoginScreen
import ir.coffevista.vista_native.features.chat.domain.repository.ChatRepository
import ir.coffevista.vista_native.features.chat.presentation.ConversationListRoute
import ir.coffevista.vista_native.features.chat.presentation.MessageDetailRoute
import ir.coffevista.vista_native.features.chat.presentation.newmessage.NewMessageRoute
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.features.auth.AuthenticationStateOwner
import ir.coffevista.vista_native.features.auth.AuthVisuals
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.ui.CommentsViewModel
import ir.coffevista.vista_native.features.feed.ui.FeedScreen
import ir.coffevista.vista_native.features.feed.ui.FeedViewModel
import ir.coffevista.vista_native.features.feed.ui.NotificationsScreen
import ir.coffevista.vista_native.features.feed.ui.PostAiAnalysisBottomSheet
import ir.coffevista.vista_native.features.feed.ui.PostDetailScreen
import ir.coffevista.vista_native.features.feed.ui.PostDetailViewModel
import ir.coffevista.vista_native.features.feed.ui.ProfilePostsViewModel
import ir.coffevista.vista_native.features.profile.ui.OtherUserProfileScreen
import ir.coffevista.vista_native.features.profile.ui.OwnProfileScreen
import ir.coffevista.vista_native.features.profile.ui.OwnProfileViewModel
import ir.coffevista.vista_native.features.profile.ui.OwnProfileUiState
import ir.coffevista.vista_native.features.profile.ui.ProfilePostUiModel
import ir.coffevista.vista_native.features.profile.ui.ProfilePostsPresentationState
import ir.coffevista.vista_native.features.profile.data.UserProfileRepository
import ir.coffevista.vista_native.features.profile.settings.SettingsScreen
import ir.coffevista.vista_native.features.profile.settings.editprofile.EditProfileScreen
import ir.coffevista.vista_native.features.profile.settings.pricing.PricingScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.DeleteAccountScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.ActiveSessionsScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.BlockedUsersScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.DeleteAccountScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.PrivacySecurityScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.TwoFactorSettingsScreen
import ir.coffevista.vista_native.features.profile.settings.privacy.BlockedUsersScreen
import ir.coffevista.vista_native.features.profile.settings.notifications.NotificationSettingsScreen
import ir.coffevista.vista_native.features.profile.settings.appearance.ThemeSettingsScreen
import ir.coffevista.vista_native.features.profile.settings.datastorage.DataStorageSettingsScreen
import ir.coffevista.vista_native.features.profile.settings.saved.SavedPostsScreen
import ir.coffevista.vista_native.features.profile.settings.password.ChangePasswordScreen
import ir.coffevista.vista_native.features.profile.settings.verification.VerificationRequestScreen
import ir.coffevista.vista_native.features.profile.settings.about.AboutSettingsScreen
import ir.coffevista.vista_native.features.profile.settings.about.TickGuideScreen
import ir.coffevista.vista_native.features.profile.settings.about.VistaAboutSlideshowScreen
import ir.coffevista.vista_native.features.profile.settings.about.ContactUsScreen
import ir.coffevista.vista_native.features.profile.settings.about.FAQScreen
import ir.coffevista.vista_native.features.profile.settings.about.TermsAndConditionsScreen
import ir.coffevista.vista_native.features.profile.settings.about.PrivacyPolicyScreen
import ir.coffevista.vista_native.features.search.data.SearchRepository
import ir.coffevista.vista_native.features.search.ui.SearchWorkspaceScreen
import ir.coffevista.vista_native.features.services.ui.ai.VistaAiScreen
import ir.coffevista.vista_native.features.services.ui.ai.VistaAiWebViewRegistry
import ir.coffevista.vista_native.features.shell.ShellDeepLinkRequest
import ir.coffevista.vista_native.features.shell.ShellDeferredKind
import ir.coffevista.vista_native.features.shell.ShellFeatureContent
import ir.coffevista.vista_native.features.shell.ShellFeedRootActions
import ir.coffevista.vista_native.features.shell.ShellLocationPostsRequest
import ir.coffevista.vista_native.features.shell.ShellNavigationSlotOverride
import ir.coffevista.vista_native.features.shell.VistaShell
import ir.coffevista.vista_native.features.shell.ShellRoutes
import ir.coffevista.vista_native.features.onboarding.OnboardingSlide
import ir.coffevista.vista_native.features.onboarding.OnboardingScreen
import ir.coffevista.vista_native.features.onboarding.OnboardingViewModel
import ir.coffevista.vista_native.features.startup.BannedScreen
import ir.coffevista.vista_native.features.startup.MaintenanceScreen
import ir.coffevista.vista_native.features.startup.StartupDestination
import ir.coffevista.vista_native.features.startup.StartupScreen
import ir.coffevista.vista_native.features.startup.StartupViewModel
import ir.coffevista.vista_native.ui.components.VistaBrandAsset
import ir.coffevista.vista_native.ui.components.VistaBrandMark
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.core.network.SystemGateMonitor
import ir.coffevista.vista_native.core.security.SessionStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ir.coffevista.vista_native.features.profile.settings.privacy.ActiveSessionLifecycleManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import ir.coffevista.vista_native.features.services.data.ServicesRepository
import ir.coffevista.vista_native.features.services.ui.ServicesScreen
import ir.coffevista.vista_native.features.services.ui.contacts.ContactsScreen
import ir.coffevista.vista_native.features.services.ui.game.GameLaunchScreen
import ir.coffevista.vista_native.features.services.ui.web.DuelShareBridgeRequest
import ir.coffevista.vista_native.features.services.ui.web.DuelShareBridgeResult
import ir.coffevista.vista_native.features.services.ui.web.InAppWebScreen
import ir.coffevista.vista_native.features.services.ui.topgroups.TopGroupsScreen
import ir.coffevista.vista_native.features.services.ui.web.InAppWebScreen
import ir.coffevista.vista_native.features.services.ui.nearby.NearbyScreen
import ir.coffevista.vista_native.features.services.ui.nearby.NearbyLikesScreen

@Composable
fun VistaApp(
    authenticationStateOwner: AuthenticationStateOwner,
    deepLinkCoordinator: DeepLinkCoordinator,
    sessionStore: SessionStore,
    feedRepository: FeedRepository,
    userProfileRepository: UserProfileRepository,
    searchRepository: SearchRepository,
    chatRepository: ChatRepository,
    servicesRepository: ServicesRepository,
    biometricAuthenticator: ir.coffevista.vista_native.core.security.BiometricAuthenticator? = null,
    isBiometricLocked: Boolean = false,
    routedSharedContent: ir.coffevista.vista_native.share.RoutedSharedContent? = null,
    onSharedContentConsumed: (String) -> Unit = {},
    onCheckForUpdate: (() -> Unit)? = null,
    updateBarState: ir.coffevista.vista_native.features.shell.ShellUpdateBarState? = null,
    onUpdateBarClick: () -> Unit = {},
    onBeforeClearSession: suspend () -> Unit = {},
    onExitRequested: () -> Unit,
) {
    val navController = rememberNavController()
    val authState by authenticationStateOwner.state.collectAsStateWithLifecycle()
    val deepLinkState by deepLinkCoordinator.state.collectAsStateWithLifecycle()
    val maintenanceActive by SystemGateMonitor.maintenanceActive.collectAsStateWithLifecycle()
    val isBanned by SystemGateMonitor.isBanned.collectAsStateWithLifecycle()
    val bannedReasonFa by SystemGateMonitor.bannedReasonFa.collectAsStateWithLifecycle()
    val sessionTerminated by SystemGateMonitor.sessionTerminated.collectAsStateWithLifecycle()
    var shellDeepLinkRequest by remember { mutableStateOf<ShellDeepLinkRequest?>(null) }
    var pendingPaymentCallbackQuery by remember { mutableStateOf<String?>(null) }
    val applicationScope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val sessionLifecycleManager = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .activeSessionLifecycleManager()
        }.getOrNull()
    }
    val locationPrewarmService = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .storyDynamicContextService()
        }.getOrNull()
    }
    val localDatabaseWiper = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .localDatabaseWiper()
        }.getOrNull()
    }
    val chatDatabaseWiper = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .chatDatabaseWiper()
        }.getOrNull()
    }
    // Register synchronously so wipes firing before LaunchedEffect still clear ChatDatabase.
    remember(localDatabaseWiper, chatDatabaseWiper) {
        if (localDatabaseWiper != null && chatDatabaseWiper != null) {
            localDatabaseWiper.registerAdditionalClearer(chatDatabaseWiper::clearAllTables)
        }
        true
    }
    val wipeMutex = remember { kotlinx.coroutines.sync.Mutex() }
    val storyRepository = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .storyRepository()
        }.getOrNull()
    }
    val storyUploadManager = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .storyUploadManager()
        }.getOrNull()
    }
    val postUploadManager = remember(appContext) {
        runCatching {
            EntryPointAccessors.fromApplication(appContext, ActiveSessionEntryPoint::class.java)
                .postUploadManager()
        }.getOrNull()
    }

    suspend fun performFullAccountWipe(userId: String?, runBeforeClear: Boolean) {
        wipeMutex.lock()
        try {
        if (runBeforeClear) {
            runCatching { onBeforeClearSession() }
        }
        runCatching { storyUploadManager?.cancelAllPendingUploads() }
        runCatching { postUploadManager?.clearForAccountChange() }
        runCatching {
            androidx.work.WorkManager.getInstance(appContext)
                .cancelUniqueWork(ir.coffevista.vista_native.features.feed.data.PostUploadWorker.WORK_NAME)
        }
        runCatching { storyRepository?.clearSessionCache() }
        runCatching { sessionLifecycleManager?.clearLocalSession() }
        runCatching(sessionStore::clear)
        if (!userId.isNullOrBlank()) {
            runCatching { feedRepository.clearAccount(userId) }
            runCatching { userProfileRepository.clearAccount(userId) }
            runCatching { searchRepository.clearHistory(userId) }
            runCatching { chatRepository.clearAccount(userId) }
        }
        runCatching {
            withContext(Dispatchers.IO) {
                if (localDatabaseWiper != null) {
                    localDatabaseWiper.clearAllTables(userId)
                } else {
                    chatDatabaseWiper?.clearAllTables()
                }
            }
        }
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                VistaAiWebViewRegistry.clearForUser(userId)
            }
            // F-13: Wipe persistent WebView cookies and DOM storage (localStorage / IndexedDB) on sign-out.
            runCatching {
                android.webkit.CookieManager.getInstance().apply {
                    removeAllCookies { flush() }
                }
                android.webkit.WebStorage.getInstance().deleteAllData()
            }
            authenticationStateOwner.signOut()
            shellDeepLinkRequest = null
        }
        } finally {
            wipeMutex.unlock()
        }
    }

    suspend fun mirrorStoryReply(
        story: ir.coffevista.vista_native.features.stories.domain.Story,
        owner: ir.coffevista.vista_native.features.stories.domain.StoryUser,
        message: String,
    ): Boolean {
        val ownerId = owner.id.trim().ifBlank { story.userId.trim() }
        if (ownerId.isEmpty()) return false
        val conversation = chatRepository.findConversationByPeer(ownerId, isSecret = false)
            ?: when (val created = chatRepository.createConversation(ownerId, isSecret = false)) {
                is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> created.value
                is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure -> return false
            }
        val safeThumb = StorySecurityGuard.normalizeSafeHttpUrl(story.thumbnailUrl)
            ?: StorySecurityGuard.normalizeSafeHttpUrl(story.mediaUrl)
                ?.takeIf { story.mediaType != ir.coffevista.vista_native.features.stories.domain.StoryMediaType.Video }
        val result = chatRepository.replyToStory(
            conversationId = conversation.id,
            storyId = story.id,
            storyOwnerId = ownerId,
            storyOwnerUsername = owner.username,
            storyOwnerAvatarUrl = owner.avatarUrl,
            storyThumbnailUrl = safeThumb,
            storyMediaType = if (story.mediaType == ir.coffevista.vista_native.features.stories.domain.StoryMediaType.Video) "video" else "image",
            storyCaption = story.caption,
            text = message,
            storyCreatedAt = story.createdAt,
            storyExpiresAt = story.expiresAt,
        )
        return when (result) {
            is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                runCatching { chatRepository.refreshConversations(reset = true) }
                true
            }
            is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure -> false
        }
    }

    LaunchedEffect(authState, locationPrewarmService) {
        val service = locationPrewarmService ?: return@LaunchedEffect
        if (authState is AuthenticationState.SignedIn) {
            delay(2_500L)
            while (isActive) {
                runCatching { service.prewarmLocationInBackground() }
                delay(10 * 60_000L)
            }
        }
    }

    LaunchedEffect(authState, sessionLifecycleManager) {
        val manager = sessionLifecycleManager ?: return@LaunchedEffect
        when (val state = authState) {
            is AuthenticationState.SignedIn -> {
                if (!state.context.offline) {
                    manager.ensureCurrentSessionRegistered(state.context.userId)
                    while (isActive) {
                        delay(180_000L)
                        manager.touchCurrentSession()
                    }
                }
            }
            AuthenticationState.SignedOut -> manager.clearLocalSession()
            AuthenticationState.Unknown -> Unit
        }
    }

    LaunchedEffect(sessionTerminated) {
        if (sessionTerminated) {
            val currentUserId = SystemGateMonitor.terminatedAccountId.value
                ?: (authState as? AuthenticationState.SignedIn)?.context?.userId
                ?: sessionStore.read()?.userId
            performFullAccountWipe(userId = currentUserId, runBeforeClear = false)
            // Clear terminal flag only AFTER wipe completes and only if still matching this account.
            if (SystemGateMonitor.terminatedAccountId.value == currentUserId ||
                SystemGateMonitor.terminatedAccountId.value == null
            ) {
                SystemGateMonitor.reportSessionTerminated(false)
            }
            navController.navigate(AppRoute.Authentication) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(isBanned, bannedReasonFa) {
        if (isBanned) {
            val currentUserId = SystemGateMonitor.terminatedAccountId.value
                ?: (authState as? AuthenticationState.SignedIn)?.context?.userId
                ?: sessionStore.read()?.userId
            performFullAccountWipe(userId = currentUserId, runBeforeClear = false)
            navController.navigate(AppRoute.Banned(bannedReasonFa)) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(maintenanceActive) {
        if (maintenanceActive && !isBanned) {
            navController.navigate(AppRoute.Maintenance) {
                launchSingleTop = true
            }
        }
    }
    val authVisuals = AuthVisuals(
        backIcon = painterResource(R.drawable.ic_auth_arrow_back),
        personIcon = painterResource(R.drawable.ic_person_outline),
        lockIcon = painterResource(R.drawable.ic_lock_outline),
        visibilityIcon = painterResource(R.drawable.ic_visibility),
        visibilityOffIcon = painterResource(R.drawable.ic_visibility_off),
    )
    val onboardingSlides = listOf(
        OnboardingSlide(
            kicker = "به ویستا خوش آمدی",
            title = "آدم‌ها را نزدیک‌تر ببین",
            description = "گفت‌وگو، پست و لحظه‌های واقعی؛ همه در فضایی ساخته‌شده برای ارتباط‌های معنادار.",
            accent = VistaBrandColors.ViuBlue,
            accentDeep = VistaBrandColors.ViuBlueDeep,
            image = painterResource(R.drawable.viu_connect),
            imageScale = 1.23f,
        ),
        OnboardingSlide(
            kicker = "برای هر لحظه",
            title = "لحظه‌هایت را زنده کن",
            description = "از عکس و ویدیو تا استوری و موسیقی؛ خلاقیتت را ساده و با حال‌وهوای خودت به اشتراک بگذار.",
            accent = VistaBrandColors.Coral,
            accentDeep = VistaBrandColors.CoralDeep,
            image = painterResource(R.drawable.viu_create),
            imageScale = 1.1f,
        ),
        OnboardingSlide(
            kicker = "با خیال راحت",
            title = "فضای تو، انتخاب تو",
            description = "حریم خصوصی و گفت‌وگوهای امن، با کنترل‌هایی که همیشه در دست خودت می‌مانند.",
            accent = VistaBrandColors.ViuBlue,
            accentDeep = VistaBrandColors.InkBlack,
            image = painterResource(R.drawable.viu_private),
            imageScale = 1.16f,
        ),
    )

    LaunchedEffect(deepLinkState, isBiometricLocked) {
        if (isBiometricLocked) return@LaunchedEffect
        when (val delivery = deepLinkState) {
            is DeepLinkDeliveryState.Ready -> {
                if (delivery.destination.kind.name == "PROFILE" &&
                    delivery.destination.reference == "payment_callback"
                ) {
                    pendingPaymentCallbackQuery = delivery.destination.secondaryReference
                }
                shellDeepLinkRequest = ShellDeepLinkRequest(
                    deliveryId = delivery.id,
                    kind = ShellDeferredKind.valueOf(delivery.destination.kind.name),
                    reference = delivery.destination.reference,
                    secondaryReference = delivery.destination.secondaryReference,
                )
                navController.navigate(AppRoute.AuthenticatedBoundary) {
                    launchSingleTop = true
                }
            }
            is DeepLinkDeliveryState.Failure -> {
                navController.navigate(AppRoute.DeepLinkFailure(delivery.reason)) {
                    launchSingleTop = true
                }
                deepLinkCoordinator.consume(delivery.id)
            }
            DeepLinkDeliveryState.Idle,
            is DeepLinkDeliveryState.PendingSession,
            is DeepLinkDeliveryState.PendingFailure,
            is DeepLinkDeliveryState.PendingAuthentication,
            -> Unit
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoute.Startup,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -fullWidth },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(220))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> (fullWidth * 0.25f).toInt() },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> (fullWidth * 0.25f).toInt() },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(220))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -fullWidth },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(200))
        },
    ) {
        composable<AppRoute.Startup> { startupEntry ->
            val startupViewModel: StartupViewModel = hiltViewModel()
            val state by startupViewModel.state.collectAsStateWithLifecycle()

            LaunchedEffect(state.destination) {
                val destination = state.destination
                val route: AppRoute? = when (destination) {
                    StartupDestination.Loading,
                    is StartupDestination.RecoverableError,
                    -> null
                    StartupDestination.Maintenance -> AppRoute.Maintenance
                    is StartupDestination.Banned -> AppRoute.Banned(destination.reasonFa)
                    StartupDestination.Onboarding -> AppRoute.Onboarding
                    StartupDestination.Authentication -> {
                        val staleUserId = SystemGateMonitor.terminatedAccountId.value
                            ?: (authState as? AuthenticationState.SignedIn)?.context?.userId
                            ?: sessionStore.read()?.userId
                        if (!staleUserId.isNullOrBlank() || SystemGateMonitor.sessionTerminated.value) {
                            performFullAccountWipe(userId = staleUserId, runBeforeClear = false)
                            if (SystemGateMonitor.terminatedAccountId.value == staleUserId ||
                                SystemGateMonitor.terminatedAccountId.value == null
                            ) {
                                SystemGateMonitor.reportSessionTerminated(false)
                            }
                        } else {
                            // Join any in-flight terminal wipe before exposing the login screen.
                            wipeMutex.lock()
                            wipeMutex.unlock()
                            authenticationStateOwner.signOut()
                        }
                        AppRoute.Authentication
                    }
                    is StartupDestination.Authenticated -> {
                        authenticationStateOwner.accept(destination.context)
                        if (destination.context.passwordRequired) {
                            AppRoute.Authentication
                        } else if (!destination.context.profileCompleted) {
                            AppRoute.ProfileSetup
                        } else if (sessionStore.isBiometricEnabled()) {
                            AppRoute.BiometricLogin
                        } else {
                            AppRoute.AuthenticatedBoundary
                        }
                    }
                }
                if (route != null) {
                    if (navController.currentBackStackEntry?.id != startupEntry.id) {
                        return@LaunchedEffect
                    }
                    navController.navigate(route) {
                        popUpTo<AppRoute.Startup> { inclusive = true }
                        launchSingleTop = true
                    }
                    when {
                        destination is StartupDestination.Authenticated &&
                            !destination.context.passwordRequired &&
                            !(destination.context.profileCompleted && sessionStore.isBiometricEnabled()) -> {
                            deepLinkCoordinator.onSessionResolved(authenticated = true)
                        }
                        destination == StartupDestination.Onboarding ||
                            destination == StartupDestination.Authentication ||
                            destination is StartupDestination.Banned -> {
                            deepLinkCoordinator.onSessionResolved(authenticated = false)
                        }
                    }
                }
            }

            StartupScreen(
                state = state,
                onRetry = startupViewModel::retry,
                accentColor = VistaBrandColors.ViuBlueDeep,
                brand = { modifier ->
                    VistaBrandMark(
                        modifier = modifier,
                        asset = VistaBrandAsset.SPLASH,
                    )
                },
            )
        }

        composable<AppRoute.Maintenance> {
            MaintenanceScreen(
                onRetry = {
                    SystemGateMonitor.reportMaintenance(false)
                    navController.navigate(AppRoute.Startup) {
                        popUpTo<AppRoute.Maintenance> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Banned> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.Banned>()
            BannedScreen(
                reasonFa = route.reasonFa,
                onExit = onExitRequested,
            )
        }

        composable<AppRoute.Onboarding> {
            val onboardingViewModel: OnboardingViewModel = hiltViewModel()
            val state by onboardingViewModel.state.collectAsStateWithLifecycle()
            OnboardingScreen(
                state = state,
                onAction = onboardingViewModel::onAction,
                slides = onboardingSlides,
                brand = { modifier -> VistaBrandMark(modifier) },
                onCompleted = {
                    navController.navigate(AppRoute.Authentication) {
                        popUpTo<AppRoute.Onboarding> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<AppRoute.Authentication> {
            val startInPasswordSetup =
                (authState as? AuthenticationState.SignedIn)?.context?.passwordRequired == true
            val authViewModel: AuthViewModel = hiltViewModel()
            LaunchedEffect(startInPasswordSetup) {
                if (startInPasswordSetup) {
                    authViewModel.requirePasswordSetup()
                }
            }
            val state by authViewModel.state.collectAsStateWithLifecycle()
            AuthScreen(
                state = state,
                onAction = authViewModel::onAction,
                visuals = authVisuals,
                onAuthenticated = {
                    val destination = (authState as? AuthenticationState.SignedIn)
                        ?.context
                        ?.takeIf { !it.profileCompleted }
                        ?.let { AppRoute.ProfileSetup }
                        ?: AppRoute.AuthenticatedBoundary
                    navController.navigate(destination) {
                        popUpTo<AppRoute.Authentication> { inclusive = true }
                        launchSingleTop = true
                    }
                    deepLinkCoordinator.onAuthenticationChanged(authenticated = true)
                },
            )
        }

        composable<AppRoute.ProfileSetup> {
            val signedIn = authState as? AuthenticationState.SignedIn
            if (signedIn == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Authentication) {
                        popUpTo<AppRoute.ProfileSetup> { inclusive = true }
                    }
                }
            } else {
                ir.coffevista.vista_native.features.profile.ui.setup.ProfileSetupWizardScreen(
                    onCompleted = {
                        authenticationStateOwner.accept(signedIn.context.copy(profileCompleted = true))
                        navController.navigate(AppRoute.AuthenticatedBoundary) {
                            popUpTo<AppRoute.ProfileSetup> { inclusive = true }
                            launchSingleTop = true
                        }
                        deepLinkCoordinator.onSessionResolved(authenticated = true)
                    },
                )
            }
        }

        composable<AppRoute.BiometricLogin> {
            val signedIn = authState as? AuthenticationState.SignedIn
            if (signedIn == null || !sessionStore.isBiometricEnabled()) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Authentication) {
                        popUpTo<AppRoute.BiometricLogin> { inclusive = true }
                    }
                }
            } else {
                BiometricLoginScreen(
                    onAuthenticated = {
                        navController.navigate(AppRoute.AuthenticatedBoundary) {
                            popUpTo<AppRoute.BiometricLogin> { inclusive = true }
                            launchSingleTop = true
                        }
                        deepLinkCoordinator.onSessionResolved(authenticated = true)
                    },
                    onUsePasswordOrOtp = {
                        applicationScope.launch {
                            performFullAccountWipe(userId = signedIn.context.userId, runBeforeClear = true)
                            navController.navigate(AppRoute.Authentication) {
                                popUpTo<AppRoute.BiometricLogin> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    biometricAuthenticator = biometricAuthenticator,
                )
            }
        }

        composable<AppRoute.AuthenticatedBoundary> {
            val signedIn = authState as? AuthenticationState.SignedIn
            if (signedIn == null) {
                val signedOut = authState == AuthenticationState.SignedOut
                LaunchedEffect(signedOut) {
                    val destination = if (signedOut) {
                        AppRoute.Authentication
                    } else {
                        AppRoute.Startup
                    }
                    navController.navigate(destination) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = true
                        }
                    }
                }
            } else {
                val conversations by chatRepository.observeConversations().collectAsStateWithLifecycle(initialValue = emptyList())
                val chatBadgeCount = remember(conversations) { conversations.sumOf { it.unreadCount } }
                val remoteConfig by SystemGateMonitor.remoteConfig.collectAsStateWithLifecycle()
                val shellNavSlots = remember(remoteConfig?.navigationSlots) {
                    remoteConfig?.navigationSlots.orEmpty().map { slot ->
                        ShellNavigationSlotOverride(
                            key = slot.key,
                            label = slot.label,
                            visible = slot.visible,
                            sortOrder = slot.sortOrder,
                            badgeText = slot.badgeText,
                            icon = slot.icon,
                            route = slot.route,
                        )
                    }
                }

                val storyRingAnchorRegistry = remember {
                    ir.coffevista.vista_native.features.stories.ui.tray.StoryRingAnchorRegistry()
                }
                val rootStoryPlayerViewModel = hiltViewModel<StoryPlayerViewModel>()
                val rootStoryRepo = rootStoryPlayerViewModel.repository

                CompositionLocalProvider(
                    ir.coffevista.vista_native.features.stories.ui.tray.LocalStoryRingAnchorRegistry provides storyRingAnchorRegistry,
                ) {
                VistaShell(
                    context = signedIn.context,
                    deepLinkRequest = shellDeepLinkRequest,
                    navigationSlots = shellNavSlots,
                    showNavigationLabels = remoteConfig?.navigationShowLabels ?: false,
                    updateBarState = updateBarState,
                    onUpdateBarClick = onUpdateBarClick,
                    onDeepLinkConsumed = { id ->
                        deepLinkCoordinator.consume(id)
                        shellDeepLinkRequest = null
                    },
                    onLogout = {
                        applicationScope.launch {
                            // Unregister FCM token while the authenticated JWT is still valid,
                            // then revoke the shared session and wipe all feature stores/DBs.
                            performFullAccountWipe(userId = signedIn.context.userId, runBeforeClear = true)
                        }
                    },
                    onExitRequested = onExitRequested,
                    content = ShellFeatureContent(
                        onStoryOverlayActiveChanged = { active ->
                            if (active) {
                                ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator.suspendForOverlay()
                                rootStoryRepo.setPlayerOverlayActive(true)
                            } else {
                                ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator.resumeAfterOverlay()
                                rootStoryRepo.setPlayerOverlayActive(false)
                                rootStoryRepo.commitPendingViewedReorder(signedIn.context.userId)
                            }
                        },
                        feedRoot = { actions ->
                            var directSharePost by remember { mutableStateOf<FeedPost?>(null) }
                            val feedViewModel: FeedViewModel = hiltViewModel()
                            FeedScreen(
                                viewModel = feedViewModel,
                                commentsViewModel = hiltViewModel<CommentsViewModel>(),
                                onPostClick = actions.onPostClick,
                                onVideoClick = actions.onVideoClick,
                                onAuthorClick = actions.onAuthorClick,
                                onCreatePostClick = actions.onCreatePost,
                                onOpenStoryPlayer = actions.onOpenStoryPlayer,
                                onOpenStoryUser = actions.onOpenStoryUser,
                                onCreateStory = { actions.onCreateStory(null) },
                                onNotificationClick = actions.onNotifications,
                                onAppealClick = actions.onAppeal,
                                onHashtagClick = actions.onHashtag,
                                onLocationClick = actions.onLocation,
                                onSendDirectMessage = { directSharePost = it },
                                onNavigateToStoryEditor = { uri -> actions.onCreateStory(uri) },
                            )
                            directSharePost?.let { post ->
                                PostDirectShareSheet(
                                    post = post,
                                    chatRepository = chatRepository,
                                    onDismiss = { directSharePost = null },
                                    onDelivered = { feedViewModel.trackEvent(post.id, "share") },
                                )
                            }
                        },
                        appeal = { postId, onBack ->
                            ir.coffevista.vista_native.features.feed.ui.appeal.AppealScreen(
                                postId = postId,
                                onBack = onBack,
                            )
                        },
                        hashtagPosts = { hashtag, onBack, onPostClick, onAuthorClick, onNavigateToStoryEditor, onLocation ->
                            ir.coffevista.vista_native.features.feed.ui.hashtag.HashtagPostsScreen(
                                hashtag = hashtag,
                                onBack = onBack,
                                onPostClick = onPostClick,
                                onAuthorClick = onAuthorClick,
                                onLocationClick = onLocation,
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                            )
                        },
                        locationPosts = { req ->
                            var directSharePost by remember { mutableStateOf<FeedPost?>(null) }
                            val locationViewModel: ir.coffevista.vista_native.features.feed.ui.location.LocationFeedViewModel = hiltViewModel()
                            ir.coffevista.vista_native.features.feed.ui.location.LocationFeedScreen(
                                locationName = req.locationName,
                                latitude = req.latitude,
                                longitude = req.longitude,
                                onBack = req.onBack,
                                onPostClick = req.onPostClick,
                                onAuthorClick = req.onAuthorClick,
                                onHashtagClick = req.onHashtagClick,
                                onLocationClick = req.onLocationClick,
                                onSendDirectMessage = { directSharePost = it },
                                onNavigateToStoryEditor = req.onNavigateToStoryEditor,
                                onOpenLink = req.onOpenLink,
                                viewModel = locationViewModel,
                            )
                            directSharePost?.let { post ->
                                PostDirectShareSheet(
                                    post = post,
                                    chatRepository = chatRepository,
                                    onDismiss = { directSharePost = null },
                                    onDelivered = { locationViewModel.trackShare(post.id) },
                                )
                            }
                        },
                        notifications = { onBack, onPostClick, onUserClick, onChatClick, onSuggestionsClick, onAppealClick ->
                            NotificationsScreen(
                                onBack = onBack,
                                onPostClick = onPostClick,
                                onUserClick = onUserClick,
                                onChatClick = onChatClick,
                                onSuggestionsClick = onSuggestionsClick,
                                onAppealClick = onAppealClick,
                            )
                        },
                        storyPlayer = { initialUserIndex, onClose, onOpenProfile, onOpenLink, onOpenHashtag, onOpenLocation ->
                            ir.coffevista.vista_native.features.stories.ui.player.StoryPlayerScreen(
                                initialUserIndex = initialUserIndex,
                                onClose = onClose,
                                onMirrorStoryReply = ::mirrorStoryReply,
                                onOpenProfile = { target ->
                                    if (StorySecurityGuard.isValidUuid(target)) {
                                        onOpenProfile(target)
                                    } else {
                                        applicationScope.launch {
                                            val searchResult = runCatching {
                                                searchRepository.searchUsers(target.removePrefix("@").trim(), 0)
                                            }.getOrNull()
                                            val matchedUser = searchResult?.users?.firstOrNull {
                                                it.username.equals(target.removePrefix("@").trim(), ignoreCase = true)
                                            }
                                            if (matchedUser != null) {
                                                onOpenProfile(matchedUser.id)
                                            }
                                        }
                                    }
                                },
                                onOpenLink = onOpenLink,
                                onOpenHashtag = { tag ->
                                    onClose()
                                    onOpenHashtag(tag)
                                },
                                onOpenLocation = { name, lat, lon ->
                                    onClose()
                                    onOpenLocation(name, lat, lon)
                                },
                            )
                        },
                        storyPlayerOverlay = { initialUserId, onClose, onOpenProfile, onOpenLink, onOpenHashtag, onOpenLocation ->
                            ir.coffevista.vista_native.features.stories.ui.player.StoryPlayerScreen(
                                initialUserIndex = 0,
                                initialUserId = initialUserId,
                                onClose = onClose,
                                onMirrorStoryReply = ::mirrorStoryReply,
                                onOpenProfile = { target ->
                                    if (StorySecurityGuard.isValidUuid(target)) {
                                        onOpenProfile(target)
                                    } else {
                                        applicationScope.launch {
                                            val searchResult = runCatching {
                                                searchRepository.searchUsers(target.removePrefix("@").trim(), 0)
                                            }.getOrNull()
                                            val matchedUser = searchResult?.users?.firstOrNull {
                                                it.username.equals(target.removePrefix("@").trim(), ignoreCase = true)
                                            }
                                            if (matchedUser != null) {
                                                onOpenProfile(matchedUser.id)
                                            }
                                        }
                                    }
                                },
                                onOpenLink = onOpenLink,
                                onOpenHashtag = { tag ->
                                    onClose()
                                    onOpenHashtag(tag)
                                },
                                onOpenLocation = { name, lat, lon ->
                                    onClose()
                                    onOpenLocation(name, lat, lon)
                                },
                            )
                        },
                        storyCreate = { initialUri, onClose, onStoryPublished ->
                            val shared = routedSharedContent?.takeIf {
                                it.destination == ir.coffevista.vista_native.share.SharedContentDestination.STORY
                            }
                            ir.coffevista.vista_native.features.stories.ui.editor.StoryEditorScreen(
                                initialMediaUri = shared?.content?.uris?.firstOrNull() ?: initialUri,
                                initialMediaMimeType = shared?.content?.mimeType,
                                initialSharedContentId = shared?.content?.requestId,
                                onInitialSharedContentConsumed = onSharedContentConsumed,
                                onClose = onClose,
                                onStoryPublished = onStoryPublished,
                            )
                        },
                        addPost = { onBack, onNavigateToTrimmer, onPostCreated, trimmedVideoPath, onTrimmedVideoConsumed ->
                            val shared = routedSharedContent?.takeIf {
                                it.destination == ir.coffevista.vista_native.share.SharedContentDestination.POST
                            }
                            ir.coffevista.vista_native.features.feed.ui.create.AddPostScreen(
                                onBack = onBack,
                                onNavigateToTrimmer = onNavigateToTrimmer,
                                onPostCreated = onPostCreated,
                                trimmedVideoPath = trimmedVideoPath,
                                onTrimmedVideoConsumed = onTrimmedVideoConsumed,
                                preloadedText = shared?.content?.text,
                                preloadedMediaUris = shared?.content?.uris.orEmpty(),
                                preloadedRequestId = shared?.content?.requestId,
                                onPreloadedConsumed = onSharedContentConsumed,
                            )
                        },
                        videoTrimmer = { videoUri, onBack, onTrimComplete ->
                            val addPostVm: ir.coffevista.vista_native.features.feed.ui.create.AddPostViewModel = hiltViewModel()
                            val addPostState by addPostVm.uiState.collectAsStateWithLifecycle()
                            ir.coffevista.vista_native.features.feed.ui.create.VideoTrimmerScreen(
                                videoUri = videoUri,
                                maxDurationMs = addPostState.maxVideoDurationMs,
                                onBack = onBack,
                                onTrimComplete = onTrimComplete,
                            )
                        },
                        reels = { postId, onBack, onAuthorClick, onCommentsClick, onShareClick, onNavigateToStoryEditor ->
                            ir.coffevista.vista_native.features.feed.ui.reels.ReelsViewerScreen(
                                initialPostId = postId,
                                onBack = onBack,
                                onAuthorClick = onAuthorClick,
                                onCommentsClick = onCommentsClick,
                                onShareClick = onShareClick,
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                            )
                        },
                        searchRoot = { onOpenWorkspace, onOpenQrScanner ->
                            SearchWorkspaceScreen(
                                viewModel = hiltViewModel(),
                                onUserClick = { user ->
                                    navController.navigate(ShellRoutes.userProfile(user.id))
                                },
                                onPostClick = { post ->
                                    navController.navigate(ShellRoutes.postDetail(post.id))
                                },
                                onHashtagClick = { hashtag ->
                                    navController.navigate(ShellRoutes.hashtag(hashtag))
                                },
                                onBack = null,
                                onOpenQrScanner = onOpenQrScanner,
                            )
                        },
                        searchWorkspace = { onUserClick, onPostClick, onHashtagClick, onBack, onOpenQrScanner ->
                            SearchWorkspaceScreen(
                                viewModel = hiltViewModel(),
                                onUserClick = { onUserClick(it.id) },
                                onPostClick = { onPostClick(it.id) },
                                onHashtagClick = onHashtagClick,
                                onBack = onBack,
                                onOpenQrScanner = onOpenQrScanner,
                            )
                        },
                        ownProfile = { onPostClick, onSettingsClick, logout, onOpenFollowers, onOpenQrScanner, onEditProfile, onAddStory, onReelClick, onAddPost, onNavigateToStoryEditor, onOpenPricing, onOpenUserProfile, onOpenHashtag, onOpenLink, onOpenLocation ->
                            val profileViewModel = hiltViewModel<OwnProfileViewModel>()
                            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            val ownProfileDto = (profileUiState as? OwnProfileUiState.Content)?.profile
                            val postsViewModel = hiltViewModel<ProfilePostsViewModel>()
                            val postsState by postsViewModel.uiState.collectAsStateWithLifecycle()
                            val postAiState by postsViewModel.postAiState.collectAsStateWithLifecycle()
                            val storyPlayerViewModel = hiltViewModel<StoryPlayerViewModel>()
                            val storyRepo = storyPlayerViewModel.repository
                            val activeStoryUsers by storyRepo.activeStoryUsers.collectAsStateWithLifecycle()
                            val coroutineScope = rememberCoroutineScope()
                            val context = LocalContext.current
                            var activeHighlightUser by remember { mutableStateOf<StoryUser?>(null) }
                            var userProfileStories by remember(signedIn.context.userId) {
                                mutableStateOf<List<ir.coffevista.vista_native.features.stories.domain.Story>>(emptyList())
                            }

                            LaunchedEffect(signedIn.context.userId) {
                                postsViewModel.bind(signedIn.context.userId)
                                launch {
                                    storyRepo.getUserStories(signedIn.context.userId).getOrNull()?.let {
                                        userProfileStories = it
                                    }
                                }
                                launch {
                                    storyRepo.refreshActiveStories(signedIn.context.userId)
                                }
                            }
                            val cachedOwnStoryUser = activeStoryUsers.firstOrNull {
                                it.userId.equals(signedIn.context.userId, ignoreCase = true) ||
                                    it.id.equals(signedIn.context.userId, ignoreCase = true)
                            }
                            val ownResolvedStories = cachedOwnStoryUser?.stories?.takeIf { it.isNotEmpty() } ?: userProfileStories
                            val ownHasActiveStory = ownResolvedStories.isNotEmpty()
                            val ownHasUnseenStory = ownResolvedStories.any { !it.isViewed }
                            val ownIsCloseFriendsStory = ownResolvedStories.any {
                                !it.isViewed &&
                                    it.privacyType == ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType.CloseFriends
                            }
                            OwnProfileScreen(
                                viewModel = profileViewModel,
                                onLogout = logout,
                                onSettingsClick = onSettingsClick,
                                onOpenFollowers = onOpenFollowers,
                                onOpenQrScanner = onOpenQrScanner,
                                onEditProfile = onEditProfile,
                                onAddStory = onAddStory,
                                onAddPost = onAddPost,
                                postsState = postsState.toPresentationState(),
                                onPostsRefresh = {
                                    postsViewModel.refresh()
                                    coroutineScope.launch {
                                        storyRepo.getUserStories(signedIn.context.userId).getOrNull()?.let {
                                            userProfileStories = it
                                        }
                                        storyRepo.refreshActiveStories(signedIn.context.userId)
                                    }
                                },
                                hasActiveStory = ownHasActiveStory,
                                hasUnseenStory = ownHasUnseenStory,
                                isCloseFriendsStory = ownIsCloseFriendsStory,
                                onAvatarStoryClick = if (ownHasActiveStory) {
                                    {
                                        activeHighlightUser = cachedOwnStoryUser?.copy(stories = ownResolvedStories) ?: StoryUser(
                                            id = signedIn.context.userId,
                                            username = ownProfileDto?.username ?: signedIn.context.displayName,
                                            avatarUrl = ownProfileDto?.avatarUrl,
                                            stories = ownResolvedStories,
                                        )
                                    }
                                } else {
                                    null
                                },
                                onPostsLoadMore = postsViewModel::loadMore,
                                onPostClick = onPostClick,
                                onReelClick = onReelClick,
                                onLikeClick = postsViewModel::toggleLike,
                                onSaveClick = postsViewModel::toggleSave,
                                onDeletePost = postsViewModel::deletePost,
                                onEditPost = { post, newContent, onResult ->
                                    postsViewModel.updatePostContent(post.id, newContent, onResult = onResult)
                                },
                                onReportPost = { post, reason, details, onResult ->
                                    postsViewModel.reportPost(post.id, post.userId, reason, details, onResult)
                                },
                                onVisibilityChange = { post, hideLike, hideComment ->
                                    postsViewModel.updateEngagementVisibility(post.id, hideLike, hideComment)
                                },
                                onAiAnalyzePost = { post ->
                                    postsState.posts.firstOrNull { it.id == post.id }?.let { feedPost ->
                                        postsViewModel.requestPostAnalysis(feedPost)
                                    }
                                },
                                onNavigateToPricing = onOpenPricing,
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                                onLocationClick = { loc -> onOpenLocation(loc, null, null) },
                                onHighlightClick = { highlight ->
                                    coroutineScope.launch {
                                        val hlResult = storyRepo.getUserHighlights(signedIn.context.userId)
                                        val hl = hlResult.getOrNull()?.firstOrNull { it.id == highlight.id }
                                        val stories = if (hl != null && hl.stories.isNotEmpty()) {
                                            hl.stories
                                        } else {
                                            highlight.storyIds.mapNotNull { storyId ->
                                                storyRepo.getStoryById(storyId).getOrNull()
                                            }
                                        }
                                        if (stories.isNotEmpty()) {
                                            activeHighlightUser = StoryUser(
                                                id = signedIn.context.userId,
                                                username = highlight.title,
                                                avatarUrl = highlight.coverUrl,
                                                stories = stories,
                                            )
                                        } else {
                                            android.widget.Toast.makeText(context, "این هایلایت فاقد استوری است", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            )

                            if (postAiState.post != null) {
                                PostAiAnalysisBottomSheet(
                                    state = postAiState,
                                    onSelectMode = { mode ->
                                        postAiState.post?.let { postsViewModel.requestPostAnalysis(it, mode) }
                                    },
                                    onSendQuestion = postsViewModel::askPostQuestion,
                                    onRetry = postsViewModel::retryPostAnalysis,
                                    onResetChat = postsViewModel::resetPostAiChat,
                                    onDismiss = postsViewModel::dismissPostAnalysis,
                                )
                            }

                            activeHighlightUser?.let { highlightUser ->
                                Dialog(
                                    onDismissRequest = { activeHighlightUser = null },
                                    properties = DialogProperties(
                                        usePlatformDefaultWidth = false,
                                        decorFitsSystemWindows = false,
                                    ),
                                ) {
                                    ir.coffevista.vista_native.features.stories.ui.player.StoryPlayerScreen(
                                        initialUserIndex = 0,
                                        customStoryUsers = listOf(highlightUser),
                                        onClose = {
                                            activeHighlightUser = null
                                            coroutineScope.launch {
                                                storyRepo.getUserStories(signedIn.context.userId).getOrNull()?.let {
                                                    userProfileStories = it
                                                }
                                                storyRepo.refreshActiveStories(signedIn.context.userId)
                                            }
                                        },
                                        onMirrorStoryReply = ::mirrorStoryReply,
                                        onOpenProfile = { uid ->
                                            activeHighlightUser = null
                                            if (StorySecurityGuard.isValidUuid(uid)) {
                                                onOpenUserProfile(uid)
                                            }
                                        },
                                        onOpenLink = { url ->
                                            activeHighlightUser = null
                                            onOpenLink(url)
                                        },
                                        onOpenHashtag = { tag ->
                                            activeHighlightUser = null
                                            onOpenHashtag(tag)
                                        },
                                        onOpenLocation = { name, lat, lon ->
                                            activeHighlightUser = null
                                            onOpenLocation(name, lat, lon)
                                        },
                                    )
                                }
                            }
                        },
                        settingsRoot = { onBack, onEditProfile, onPremium, onAccountDetails, onPrivacySecurity, onNotifications, onAppearance, onDataStorage, onSavedPosts, onChangePassword, onVerificationRequest, onTerms, onAbout, onLogout ->
                            val profileViewModel = hiltViewModel<OwnProfileViewModel>()
                            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            val profileDto = (profileState as? OwnProfileUiState.Content)?.profile
                            SettingsScreen(
                                profile = profileDto,
                                onBack = onBack,
                                onEditProfileClick = onEditProfile,
                                onPremiumClick = onPremium,
                                onAccountDetailsClick = onAccountDetails,
                                onPrivacySecurityClick = onPrivacySecurity,
                                onNotificationsClick = onNotifications,
                                onAppearanceClick = onAppearance,
                                onDataStorageClick = onDataStorage,
                                onSavedPostsClick = onSavedPosts,
                                onChangePasswordClick = onChangePassword,
                                onVerificationRequestClick = onVerificationRequest,
                                onTermsClick = onTerms,
                                onAboutClick = onAbout,
                                onLogout = onLogout,
                            )
                        },
                        editProfile = { onBack ->
                            val profileViewModel = hiltViewModel<OwnProfileViewModel>()
                            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            val profileDto = (profileState as? OwnProfileUiState.Content)?.profile
                            EditProfileScreen(
                                profile = profileDto,
                                onBack = onBack,
                                onSave = profileViewModel::updateProfile,
                                onAvatarSelected = profileViewModel::updateAvatar,
                                onAvatarRemoved = profileViewModel::removeAvatar,
                            )
                        },
                        pricingPage = { onBack ->
                            PricingScreen(
                                onBack = onBack,
                                initialTab = 0,
                                pendingPaymentCallbackQuery = pendingPaymentCallbackQuery,
                                onConsumePaymentCallbackQuery = { pendingPaymentCallbackQuery = null },
                            )
                        },
                        badgeStore = { onBack ->
                            PricingScreen(
                                onBack = onBack,
                                initialTab = 1,
                                pendingPaymentCallbackQuery = pendingPaymentCallbackQuery,
                                onConsumePaymentCallbackQuery = { pendingPaymentCallbackQuery = null },
                            )
                        },
                        privacySecurity = { onBack, onBlockedUsers, onActiveSessions, onDeleteAccount, onTwoFactorSettings ->
                            val profileViewModel = hiltViewModel<OwnProfileViewModel>()
                            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            val profile = (profileState as? OwnProfileUiState.Content)?.profile
                            PrivacySecurityScreen(
                                profile = profile,
                                onBack = onBack,
                                onBlockedUsersClick = onBlockedUsers,
                                onActiveSessionsClick = onActiveSessions,
                                onDeleteAccountClick = onDeleteAccount,
                                onTwoFactorClick = onTwoFactorSettings,
                            )
                        },
                        twoFactorSettings = { onBack ->
                            TwoFactorSettingsScreen(onBack = onBack)
                        },
                        deleteAccount = { onBack, onAccountDeleted ->
                            val profileViewModel = hiltViewModel<OwnProfileViewModel>()
                            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            val profile = (profileState as? OwnProfileUiState.Content)?.profile
                            DeleteAccountScreen(
                                profile = profile,
                                onBack = onBack,
                                onAccountDeleted = onAccountDeleted,
                            )
                        },
                        activeSessions = { onBack ->
                            ActiveSessionsScreen(onBack = onBack)
                        },
                        blockedUsers = { onBack ->
                            BlockedUsersScreen(onBack = onBack)
                        },
                        notificationSettings = { onBack ->
                            NotificationSettingsScreen(onBack = onBack)
                        },
                        themeSettings = { onBack ->
                            ThemeSettingsScreen(onBack = onBack)
                        },
                        dataStorage = { onBack ->
                            DataStorageSettingsScreen(onBack = onBack)
                        },
                        savedPosts = { onBack, onPostClick, onNavigateToStoryEditor ->
                            SavedPostsScreen(
                                onBack = onBack,
                                onPostClick = onPostClick,
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                            )
                        },
                        changePassword = { onBack ->
                            ChangePasswordScreen(onBack = onBack)
                        },
                        verificationRequest = { onBack ->
                            VerificationRequestScreen(onBack = onBack)
                        },
                        termsConditions = { onBack ->
                            TermsAndConditionsScreen(onBack = onBack)
                        },
                        aboutSettings = { onBack, onSlideshow, onTerms, onContactUs, onPrivacyPolicy, onFaq, onTickGuide ->
                            AboutSettingsScreen(
                                onBack = onBack,
                                onSlideshowClick = onSlideshow,
                                onTermsClick = onTerms,
                                onContactUsClick = onContactUs,
                                onPrivacyPolicyClick = onPrivacyPolicy,
                                onFaqClick = onFaq,
                                onTickGuideClick = onTickGuide,
                                onCheckForUpdate = onCheckForUpdate,
                                storeChannel = StoreChannel.fromWire(BuildConfig.STORE_CHANNEL),
                            )
                        },
                        tickGuide = { onBack, onUpgradeClick ->
                            TickGuideScreen(
                                onBack = onBack,
                                onUpgradeClick = onUpgradeClick,
                            )
                        },
                        aboutSlideshow = { onClose ->
                            VistaAboutSlideshowScreen(onClose = onClose)
                        },
                        contactUs = { onBack, onOpenSupportConversation ->
                            ContactUsScreen(
                                onBack = onBack,
                                onOpenSupportConversation = onOpenSupportConversation,
                            )
                        },
                        privacyPolicy = { onBack ->
                            PrivacyPolicyScreen(onBack = onBack)
                        },
                        faqPage = { onBack ->
                            FAQScreen(onBack = onBack)
                        },
                        postDetail = { onBack, onAuthorClick, onHashtagClick, onAppealClick, onNavigateToStoryEditor, onLocationClick, onOpenChat ->
                            val postDetailScope = rememberCoroutineScope()
                            var directSharePost by remember { mutableStateOf<FeedPost?>(null) }
                            val postDetailViewModel: PostDetailViewModel = hiltViewModel()
                            PostDetailScreen(
                                onBack = onBack,
                                onAuthorClick = onAuthorClick,
                                onHashtagClick = onHashtagClick,
                                onLocationClick = onLocationClick,
                                onAppealClick = onAppealClick,
                                viewModel = postDetailViewModel,
                                commentsViewModel = hiltViewModel<CommentsViewModel>(),
                                onSendDirectMessage = { directSharePost = it },
                                onOpenChat = { convId, title ->
                                    postDetailScope.launch { runCatching { chatRepository.refreshConversations() } }
                                    onOpenChat(convId, title)
                                },
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                            )
                            directSharePost?.let { post ->
                                PostDirectShareSheet(
                                    post = post,
                                    chatRepository = chatRepository,
                                    onDismiss = { directSharePost = null },
                                    onDelivered = postDetailViewModel::trackShare,
                                )
                            }
                        },
                        userProfile = { userId, onBack, onSelfProfile, onPostClick, onOpenFollowers, onOpenChat, onReelClick, onNavigateToStoryEditor, onOpenPricing, onOpenUserProfile, onOpenHashtag, onOpenLink, onOpenLocation ->
                            val postsViewModel = hiltViewModel<ProfilePostsViewModel>()
                            val postsState by postsViewModel.uiState.collectAsStateWithLifecycle()
                            val postAiState by postsViewModel.postAiState.collectAsStateWithLifecycle()
                            val storyPlayerViewModel = hiltViewModel<StoryPlayerViewModel>()
                            val storyRepo = storyPlayerViewModel.repository
                            val activeStoryUsers by storyRepo.activeStoryUsers.collectAsStateWithLifecycle()
                            val coroutineScope = rememberCoroutineScope()
                            val context = LocalContext.current
                            var activeHighlightUser by remember { mutableStateOf<StoryUser?>(null) }
                            var isOpeningChat by remember(userId) { mutableStateOf(false) }
                            var userProfileStories by remember(userId) {
                                mutableStateOf<List<ir.coffevista.vista_native.features.stories.domain.Story>>(emptyList())
                            }

                            LaunchedEffect(userId) {
                                if (userId.isNotBlank()) {
                                    postsViewModel.bind(userId)
                                    launch {
                                        storyRepo.getUserStories(userId).getOrNull()?.let {
                                            userProfileStories = it
                                        }
                                    }
                                    launch {
                                        storyRepo.refreshActiveStories(signedIn.context.userId)
                                    }
                                }
                            }
                            val cachedUserStoryUser = activeStoryUsers.firstOrNull {
                                userId.isNotBlank() &&
                                    (it.userId.equals(userId, ignoreCase = true) || it.id.equals(userId, ignoreCase = true))
                            }
                            val userResolvedStories = cachedUserStoryUser?.stories?.takeIf { it.isNotEmpty() } ?: userProfileStories
                            val userHasActiveStory = userResolvedStories.isNotEmpty()
                            val userHasUnseenStory = userResolvedStories.any { !it.isViewed }
                            val userIsCloseFriendsStory = userResolvedStories.any {
                                !it.isViewed &&
                                    it.privacyType == ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType.CloseFriends
                            }
                            OtherUserProfileScreen(
                                viewModel = hiltViewModel(),
                                onBack = onBack,
                                onSelfProfile = onSelfProfile,
                                onOpenFollowers = onOpenFollowers,
                                postsState = postsState.toPresentationState(),
                                onPostsRefresh = {
                                    postsViewModel.refresh()
                                    if (userId.isNotBlank()) {
                                        coroutineScope.launch {
                                            storyRepo.getUserStories(userId).getOrNull()?.let {
                                                userProfileStories = it
                                            }
                                            storyRepo.refreshActiveStories(signedIn.context.userId)
                                        }
                                    }
                                },
                                hasActiveStory = userHasActiveStory,
                                hasUnseenStory = userHasUnseenStory,
                                isCloseFriendsStory = userIsCloseFriendsStory,
                                onAvatarStoryClick = if (userHasActiveStory) {
                                    {
                                        val samplePost = postsState.posts.firstOrNull { it.userId == userId }
                                        activeHighlightUser = cachedUserStoryUser?.copy(stories = userResolvedStories) ?: StoryUser(
                                            id = userId,
                                            username = samplePost?.authorUsername ?: samplePost?.authorFullName ?: "",
                                            avatarUrl = samplePost?.authorAvatarUrl,
                                            stories = userResolvedStories,
                                        )
                                    }
                                } else {
                                    null
                                },
                                onPostsLoadMore = postsViewModel::loadMore,
                                onPostClick = onPostClick,
                                onReelClick = onReelClick,
                                onLikeClick = postsViewModel::toggleLike,
                                onSaveClick = postsViewModel::toggleSave,
                                onDeletePost = postsViewModel::deletePost,
                                onEditPost = { post, newContent, onResult ->
                                    postsViewModel.updatePostContent(post.id, newContent, onResult = onResult)
                                },
                                onReportPost = { post, reason, details, onResult ->
                                    postsViewModel.reportPost(post.id, post.userId, reason, details, onResult)
                                },
                                onVisibilityChange = { post, hideLike, hideComment ->
                                    postsViewModel.updateEngagementVisibility(post.id, hideLike, hideComment)
                                },
                                onAiAnalyzePost = { post ->
                                    postsState.posts.firstOrNull { it.id == post.id }?.let { feedPost ->
                                        postsViewModel.requestPostAnalysis(feedPost)
                                    }
                                },
                                onNavigateToPricing = onOpenPricing,
                                onNavigateToStoryEditor = onNavigateToStoryEditor,
                                onLocationClick = { loc -> onOpenLocation(loc, null, null) },
                                onHighlightClick = { highlight ->
                                    coroutineScope.launch {
                                        val hlResult = storyRepo.getUserHighlights(userId)
                                        val hl = hlResult.getOrNull()?.firstOrNull { it.id == highlight.id }
                                        val stories = if (hl != null && hl.stories.isNotEmpty()) {
                                            hl.stories
                                        } else {
                                            highlight.storyIds.mapNotNull { storyId ->
                                                storyRepo.getStoryById(storyId).getOrNull()
                                            }
                                        }
                                        if (stories.isNotEmpty()) {
                                            activeHighlightUser = StoryUser(
                                                id = userId,
                                                username = highlight.title,
                                                avatarUrl = highlight.coverUrl,
                                                stories = stories,
                                            )
                                        } else {
                                            android.widget.Toast.makeText(context, "این هایلایت فاقد استوری است", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                isMessageLoading = isOpeningChat,
                                onMessage = onOpenChat?.let { openChat ->
                                    {
                                        if (!isOpeningChat) {
                                            isOpeningChat = true
                                            coroutineScope.launch {
                                                var navigatedToChat = false
                                                try {
                                                    val existing = chatRepository.findConversationByPeer(userId, isSecret = false)
                                                        ?.takeIf {
                                                            it.requestStatus?.trim()?.lowercase() !in setOf("rejected", "cancelled", "blocked")
                                                        }
                                                    if (existing != null) {
                                                        navigatedToChat = true
                                                        openChat(existing.id)
                                                    } else {
                                                        when (val res = chatRepository.createConversation(userId, isSecret = false)) {
                                                            is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                                                                navigatedToChat = true
                                                                openChat(res.value.id)
                                                            }
                                                            is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure ->
                                                                android.widget.Toast.makeText(context, res.message, android.widget.Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                    if (navigatedToChat) {
                                                        kotlinx.coroutines.delay(450L)
                                                    }
                                                } finally {
                                                    isOpeningChat = false
                                                }
                                            }
                                        }
                                    }
                                },
                            )

                            if (postAiState.post != null) {
                                PostAiAnalysisBottomSheet(
                                    state = postAiState,
                                    onSelectMode = { mode ->
                                        postAiState.post?.let { postsViewModel.requestPostAnalysis(it, mode) }
                                    },
                                    onSendQuestion = postsViewModel::askPostQuestion,
                                    onRetry = postsViewModel::retryPostAnalysis,
                                    onResetChat = postsViewModel::resetPostAiChat,
                                    onDismiss = postsViewModel::dismissPostAnalysis,
                                )
                            }

                            activeHighlightUser?.let { highlightUser ->
                                Dialog(
                                    onDismissRequest = { activeHighlightUser = null },
                                    properties = DialogProperties(
                                        usePlatformDefaultWidth = false,
                                        decorFitsSystemWindows = false,
                                    ),
                                ) {
                                    ir.coffevista.vista_native.features.stories.ui.player.StoryPlayerScreen(
                                        initialUserIndex = 0,
                                        customStoryUsers = listOf(highlightUser),
                                        onClose = {
                                            activeHighlightUser = null
                                            if (userId.isNotBlank()) {
                                                coroutineScope.launch {
                                                    storyRepo.getUserStories(userId).getOrNull()?.let {
                                                        userProfileStories = it
                                                    }
                                                    storyRepo.refreshActiveStories(signedIn.context.userId)
                                                }
                                            }
                                        },
                                        onMirrorStoryReply = ::mirrorStoryReply,
                                        onOpenProfile = { uid ->
                                            activeHighlightUser = null
                                            if (StorySecurityGuard.isValidUuid(uid)) {
                                                onOpenUserProfile(uid)
                                            }
                                        },
                                        onOpenLink = { url ->
                                            activeHighlightUser = null
                                            onOpenLink(url)
                                        },
                                        onOpenHashtag = { tag ->
                                            activeHighlightUser = null
                                            onOpenHashtag(tag)
                                        },
                                        onOpenLocation = { name, lat, lon ->
                                            activeHighlightUser = null
                                            onOpenLocation(name, lat, lon)
                                        },
                                    )
                                }
                            }
                        },
                        followersFollowing = { targetUserId, initialTab, onBack, onOpenProfile ->
                            ir.coffevista.vista_native.features.profile.ui.follow.FollowersFollowingScreen(
                                userId = targetUserId,
                                initialTab = initialTab,
                                onBack = onBack,
                                onOpenProfile = onOpenProfile,
                            )
                        },
                        qrScanner = { onBack, onUserFound ->
                            ir.coffevista.vista_native.features.profile.ui.qr.ProfileQrScannerScreen(
                                onBack = onBack,
                                onUserFound = onUserFound,
                            )
                        },
                        servicesRoot = { onNearby, onGame, onTopGroups, onContacts, onUserProfile, onWeb, onSectionRoute ->
                            ServicesScreen(
                                onNavigateToNearby = onNearby,
                                onNavigateToGame = onGame,
                                onNavigateToTopGroups = onTopGroups,
                                onNavigateToContacts = onContacts,
                                onNavigateToUserProfile = onUserProfile,
                                onNavigateToWeb = onWeb,
                                onNavigateToSectionRoute = onSectionRoute,
                            )
                        },
                        servicesContacts = { onBack, onUserClick ->
                            ContactsScreen(
                                onBack = onBack,
                                onContactClick = onUserClick,
                            )
                        },
                        servicesTopGroups = { actions ->
                            val allConversations by chatRepository.observeConversations(includeArchived = true)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val memberGroupIds = remember(allConversations) {
                                allConversations
                                    .asSequence()
                                    .filter { it.type == ir.coffevista.vista_native.features.chat.domain.model.ConversationType.GROUP }
                                    .map { it.id }
                                    .toSet()
                            }
                            TopGroupsScreen(
                                repository = servicesRepository,
                                memberGroupIds = memberGroupIds,
                                onBack = actions.onBack,
                                onOpenGroupChat = actions.onOpenGroupChat,
                                onCreateGroup = actions.onCreateGroup,
                                onLoadMyRequestStatuses = {
                                    when (val res = chatRepository.myGroupJoinRequests()) {
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                                            res.value.associate { req ->
                                                req.conversationId to when (req.status) {
                                                    ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus.PENDING ->
                                                        ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.PENDING
                                                    ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus.REJECTED ->
                                                        ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.REJECTED
                                                    ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus.MEMBER ->
                                                        ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.MEMBER
                                                    else ->
                                                        ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.NONE
                                                }
                                            }
                                        }
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure -> emptyMap()
                                    }
                                },
                                onRequestJoinGroup = { groupId, note ->
                                    when (val res = chatRepository.requestJoinGroup(groupId, note)) {
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                                            val st = when {
                                                res.value.alreadyMember || res.value.status == ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus.MEMBER ->
                                                    ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.MEMBER
                                                res.value.status == ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus.REJECTED ->
                                                    ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.REJECTED
                                                else ->
                                                    ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus.PENDING
                                            }
                                            Result.success(st)
                                        }
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure ->
                                            Result.failure(IllegalStateException(res.message))
                                    }
                                },
                                onCancelJoinRequest = { groupId ->
                                    when (val res = chatRepository.cancelGroupJoinRequest(groupId)) {
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success ->
                                            Result.success(Unit)
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure ->
                                            Result.failure(IllegalStateException(res.message))
                                    }
                                },
                                onPreviewInvite = { code ->
                                    when (val res = chatRepository.previewGroupInvite(code)) {
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                                            val p = res.value
                                            Result.success(
                                                ir.coffevista.vista_native.features.services.data.TopGroupPreview(
                                                    id = p.id,
                                                    name = p.name,
                                                    imageUrl = p.imageUrl,
                                                    inviteEnabled = p.inviteEnabled,
                                                    memberCount = p.memberCount,
                                                    maxMembers = p.maxMembers,
                                                    isFull = p.isFull,
                                                    isMember = p.isMember,
                                                ),
                                            )
                                        }
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure ->
                                            Result.failure(IllegalStateException(res.message))
                                    }
                                },
                                onJoinByInvite = { code ->
                                    when (val res = chatRepository.joinGroup(code)) {
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Success -> {
                                            val conv = res.value
                                            Result.success(conv.id to conv.title)
                                        }
                                        is ir.coffevista.vista_native.features.chat.domain.repository.ChatResult.Failure ->
                                            Result.failure(IllegalStateException(res.message))
                                    }
                                },
                            )
                        },
                        servicesGameLaunch = { targetPath, onBack, onLaunchSuccess ->
                            GameLaunchScreen(
                                repository = servicesRepository,
                                onBack = onBack,
                                onLaunchSuccess = onLaunchSuccess,
                                targetPath = targetPath,
                            )
                        },
                        servicesNearby = { onBack, onOpenLikes, onOpenProfile, onOpenChat ->
                            NearbyScreen(
                                onBack = onBack,
                                onOpenLikes = onOpenLikes,
                                onOpenProfile = onOpenProfile,
                                onOpenChat = onOpenChat,
                            )
                        },
                        servicesNearbyLikes = { onBack, onOpenChat ->
                            NearbyLikesScreen(
                                onBack = onBack,
                                onOpenChat = onOpenChat,
                            )
                        },
                        servicesWeb = { url, title, onBack ->
                            val webScope = rememberCoroutineScope()
                            val webContext = LocalContext.current
                            var pendingDuelShare by remember {
                                mutableStateOf<Pair<DuelShareBridgeRequest, (DuelShareBridgeResult) -> Unit>?>(null)
                            }
                            val isGameSurface = remember(url) {
                                runCatching {
                                    android.net.Uri.parse(url).path
                                }.getOrNull().let { path ->
                                    path == "/game" || path?.startsWith("/game/") == true
                                }
                            }
                            InAppWebScreen(
                                url = url,
                                title = title,
                                onBack = onBack,
                                restrictHost = "cafevista.ir",
                                allowedPathPrefix = if (isGameSurface) "/game" else null,
                                miniAppMode = isGameSurface,
                                appBarColor = androidx.compose.ui.graphics.Color(0xFF0A3D6B),
                                appBarForegroundColor = androidx.compose.ui.graphics.Color.White,
                                useBackButton = true,
                                onShareDuelToChat = { req, callback ->
                                    if (!req.conversationId.isNullOrBlank() || !req.targetUserId.isNullOrBlank()) {
                                        webScope.launch {
                                            val result = dispatchDirectDuelShare(
                                                request = req,
                                                currentUserId = signedIn.context.userId,
                                                chatRepository = chatRepository,
                                                context = webContext,
                                            )
                                            if (result.status == "sent") {
                                                callback(result)
                                            } else {
                                                pendingDuelShare = req to callback
                                            }
                                        }
                                    } else {
                                        pendingDuelShare = req to callback
                                    }
                                },
                            )
                            pendingDuelShare?.let { (shareReq, callback) ->
                                GameInviteShareModal(
                                    request = shareReq,
                                    currentUserId = signedIn.context.userId,
                                    chatRepository = chatRepository,
                                    context = webContext,
                                    onDismiss = { result ->
                                        pendingDuelShare = null
                                        callback(result)
                                    },
                                )
                            }
                        },
                        aiRoot = { routeOverride, onOpenWeb ->
                            VistaAiScreen(
                                userId = signedIn.context.userId,
                                repository = servicesRepository,
                                routeOverride = routeOverride,
                                onOpenWebFallback = onOpenWeb,
                            )
                        },
                        chatRoot = { onConversationClick, onNewMessage ->
                            ConversationListRoute(
                                viewModel = hiltViewModel(),
                                onOpenConversation = { conversation ->
                                    onConversationClick(conversation.id, conversation.title)
                                },
                                onNewMessage = onNewMessage,
                            )
                        },
                        chatNewMessage = { onBack, onOpenConversation ->
                            val shared = routedSharedContent?.takeIf {
                                it.destination == ir.coffevista.vista_native.share.SharedContentDestination.CHAT
                            }
                            NewMessageRoute(
                                viewModel = hiltViewModel(),
                                onBack = onBack,
                                onOpenConversation = onOpenConversation,
                                sharedContentSummary = shared?.content?.destinationSummary,
                            )
                        },
                        chatDetail = { conversationId, messageId, title, onBack, onOpenProfile, onOpenChat, onOpenPost ->
                            val shared = routedSharedContent?.takeIf {
                                it.destination == ir.coffevista.vista_native.share.SharedContentDestination.CHAT
                            }
                            MessageDetailRoute(
                                conversationId = conversationId,
                                initialMessageId = messageId,
                                initialSharedContentId = shared?.content?.requestId,
                                initialSharedText = shared?.content?.text,
                                initialSharedUris = shared?.content?.uris.orEmpty(),
                                onInitialSharedContentConsumed = onSharedContentConsumed,
                                title = title,
                                viewModel = hiltViewModel(),
                                onBack = onBack,
                                onOpenProfile = onOpenProfile,
                                onStartSecretChat = { secretConversation ->
                                    onOpenChat(secretConversation.id, secretConversation.title)
                                },
                                onOpenPost = onOpenPost,
                            )
                        },
                        chatBadgeCount = chatBadgeCount,
                        isMiniPlayerActive = { isGlobalMiniPlayerActive() },
                        miniPlayerContent = { glassState, modifier, shape, onOpenChat, onOpenPost ->
                            GlobalMiniPlayerSlotContent(
                                glassState = glassState,
                                modifier = modifier,
                                shape = shape,
                                onOpenChat = onOpenChat,
                                onOpenPost = onOpenPost,
                            )
                        },
                    ),
                )
                }
            }
        }

        composable<AppRoute.DeepLinkFailure> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.DeepLinkFailure>()
            DeepLinkFailureScreen(
                reason = route.reason,
                onBack = navController::popBackStack,
            )
        }
    }
}

private fun ir.coffevista.vista_native.features.feed.ui.ProfilePostsUiState
    .toPresentationState() = ProfilePostsPresentationState(
    posts = posts.map(FeedPost::toProfilePostUiModel),
    isInitialLoading = isInitialLoading,
    isRefreshing = isRefreshing,
    isAppending = isAppending,
    isOffline = isOffline,
    hasMore = hasMore,
    error = error,
    appendError = appendError,
    viewerUserId = viewerUserId,
    viewerIsBlueTick = viewerIsBlueTick,
    viewerHasPremiumEdit = viewerHasPremiumEdit,
)

private fun FeedPost.toProfilePostUiModel() = ProfilePostUiModel(
    id = id,
    userId = userId,
    authorFullName = authorFullName,
    authorUsername = authorUsername,
    authorAvatarUrl = authorAvatarUrl,
    authorIsVerified = authorIsVerified,
    authorVerificationType = authorVerificationType,
    content = content,
    imageUrl = videoThumbnailUrl ?: primaryImageUrl,
    imageUrls = imageUrls,
    videoUrl = videoUrl,
    aspectRatio = aspectRatio?.let { str ->
        val parts = str.split(":")
        if (parts.size == 2) {
            val w = parts[0].trim().toFloatOrNull()
            val h = parts[1].trim().toFloatOrNull()
            if (w != null && h != null && h > 0f) w / h else null
        } else str.toFloatOrNull()
    },
    musicUrl = musicUrl,
    musicTitle = musicTitle,
    viewsCount = 0L,
    likeCount = likeCount,
    commentCount = commentCount,
    hideLikeCount = hideLikeCount,
    hideCommentCount = hideCommentCount,
    isLiked = isLiked,
    isSaved = isSaved,
    location = location,
    createdAt = createdAt,
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ActiveSessionEntryPoint {
    fun activeSessionLifecycleManager(): ActiveSessionLifecycleManager
    fun storyDynamicContextService(): ir.coffevista.vista_native.features.stories.data.StoryDynamicContextService
    fun localDatabaseWiper(): ir.coffevista.vista_native.core.database.LocalDatabaseWiper
    fun chatDatabaseWiper(): ir.coffevista.vista_native.features.chat.data.di.ChatDatabaseWiper
    fun storyRepository(): ir.coffevista.vista_native.features.stories.data.StoryRepository
    fun storyUploadManager(): ir.coffevista.vista_native.features.stories.data.StoryUploadManager
    fun postUploadManager(): ir.coffevista.vista_native.features.feed.data.PostUploadManager
}
