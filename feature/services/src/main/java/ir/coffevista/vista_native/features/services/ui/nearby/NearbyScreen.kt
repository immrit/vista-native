package ir.coffevista.vista_native.features.services.ui.nearby

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest
import ir.coffevista.vista_native.core.common.StoreChannel
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR
import ir.coffevista.vista_native.core.designsystem.billing.MyketActivityParseResult
import ir.coffevista.vista_native.core.designsystem.billing.MyketBillingClient
import ir.coffevista.vista_native.core.designsystem.billing.MyketBuyLaunchResult
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.services.R
import ir.coffevista.vista_native.features.services.data.nearby.ActiveNearbyIntent
import ir.coffevista.vista_native.features.services.data.nearby.NearbyCandidate
import ir.coffevista.vista_native.features.services.data.nearby.NearbyIntentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val NEARBY_BAZAAR_RSA_PUBLIC_KEY =
    "MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDFm5WUUaqhq2Ha3Al1b8OmGNnBCsPNNjbp04bDJUCFo/QTF6P9JPpqAwVeo0MqR84WEo3KKZBwIYA+aJZuVPYjZ5J6S9tJ1McWKY0v4+6s4PR07Z5N55TMCFz0ofi0GsnpQHVp94zLvhYBQqQatLBq0XsmOiPWTHt2UgP7d0ib2anR2LtRE/1J1WPe2/lji4u8b1+CLRgfT3hzdfqv2RkrpAn69GYqEfUuohQyQK8CAwEAAQ=="

private const val NEARBY_PREFS_NAME = "vista_nearby_prefs"
private const val KEY_SAFETY_PLEDGE_V1 = "safety_pledge_accepted_v1"

private tailrec fun Context.findNearbyComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findNearbyComponentActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen(
    onBack: () -> Unit,
    onOpenLikes: () -> Unit,
    onOpenProfile: (userId: String, username: String) -> Unit,
    onOpenChat: (conversationId: String, otherUserId: String, username: String, avatarUrl: String) -> Unit,
    viewModel: NearbyViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val activeLocationListener = remember { mutableStateOf<LocationListener?>(null) }
    var reportingCandidate by remember { mutableStateOf<NearbyCandidate?>(null) }

    val prefs = remember(context) {
        context.getSharedPreferences(NEARBY_PREFS_NAME, Context.MODE_PRIVATE)
    }
    var pledgeAccepted by rememberSaveable {
        mutableStateOf(prefs.getBoolean(KEY_SAFETY_PLEDGE_V1, false))
    }

    val isDark = isSystemInDarkTheme()
    val canvasBg = if (isDark) Color(0xFF0F1218) else Color(0xFFF6F7F9)

    val payment = remember(context, state.storeChannel) {
        if (state.storeChannel == StoreChannel.Bazaar) {
            Payment(
                context = context.applicationContext,
                config = PaymentConfiguration(
                    localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = NEARBY_BAZAAR_RSA_PUBLIC_KEY),
                ),
            )
        } else {
            null
        }
    }
    var bazaarConnection by remember { mutableStateOf<Connection?>(null) }

    DisposableEffect(payment) {
        val connection = payment?.let { paymentClient ->
            runCatching {
                paymentClient.connect {
                    connectionSucceed {}
                    connectionFailed {}
                    disconnected {}
                }
            }.getOrNull()
        }
        bazaarConnection = connection
        onDispose {
            runCatching { bazaarConnection?.disconnect() }
            bazaarConnection = null
        }
    }

    val myketClient = remember(context, state.storeChannel) {
        if (state.storeChannel == StoreChannel.Myket) {
            MyketBillingClient(
                context = context.applicationContext,
                publicKeyBase64 = viewModel.storeBillingConfig.myketPublicKey,
            )
        } else {
            null
        }
    }
    var pendingMyketSku by rememberSaveable { mutableStateOf("") }
    var pendingMyketPayload by rememberSaveable { mutableStateOf("vista_coins") }
    fun handleMyketActivityResult(resultCode: Int, data: Intent?) {
        val client = myketClient
        if (client == null) {
            viewModel.onBazaarCoinPurchaseFailed("سرویس پرداخت مایکت آماده نیست.")
            return
        }
        when (val parsed = client.parseActivityResult(resultCode, data, pendingMyketSku, pendingMyketPayload)) {
            is MyketActivityParseResult.Success -> {
                viewModel.verifyMyketCoinPurchase(
                    productId = parsed.purchase.productId,
                    purchaseToken = parsed.purchase.purchaseToken,
                    packageName = parsed.purchase.packageName,
                )
            }
            MyketActivityParseResult.Canceled -> viewModel.onBazaarCoinPurchaseCanceled()
            is MyketActivityParseResult.Error -> viewModel.onBazaarCoinPurchaseFailed(parsed.message)
        }
    }
    val myketActivityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        handleMyketActivityResult(result.resultCode, result.data)
    }
    val myketV2ActivityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        handleMyketActivityResult(result.resultCode, result.data)
    }
    DisposableEffect(myketClient) {
        onDispose { myketClient?.disconnect() }
    }

    fun launchMyketCoinPurchase(packageId: String) {
        val client = myketClient
        if (client == null) {
            viewModel.onBazaarCoinPurchaseFailed("امکان باز کردن درگاه پرداخت مایکت وجود ندارد.")
            return
        }
        viewModel.onBazaarCoinPurchaseStarted(packageId)
        val devPayload = "vista_coins"
        pendingMyketSku = packageId
        pendingMyketPayload = devPayload
        coroutineScope.launch {
            when (val launchResult = client.startPurchase(sku = packageId, developerPayload = devPayload)) {
                is MyketBuyLaunchResult.LaunchIntent -> {
                    runCatching { myketV2ActivityLauncher.launch(launchResult.intent) }
                        .onFailure { err ->
                            viewModel.onBazaarCoinPurchaseFailed(err.message ?: "باز کردن صفحه پرداخت مایکت ناموفق بود.")
                        }
                }
                is MyketBuyLaunchResult.LaunchIntentSender -> {
                    runCatching {
                        myketActivityLauncher.launch(launchResult.request)
                    }.onFailure { err ->
                        viewModel.onBazaarCoinPurchaseFailed(err.message ?: "اجرای درگاه پرداخت مایکت ناموفق بود.")
                    }
                }
                is MyketBuyLaunchResult.RecoveredOwnedPurchase -> {
                    viewModel.verifyMyketCoinPurchase(
                        productId = launchResult.purchase.productId,
                        purchaseToken = launchResult.purchase.purchaseToken,
                        packageName = launchResult.purchase.packageName,
                    )
                }
                is MyketBuyLaunchResult.Error -> {
                    viewModel.onBazaarCoinPurchaseFailed(launchResult.message)
                }
            }
        }
    }

    fun launchBazaarCoinPurchase(packageId: String) {
        val paymentClient = payment
        val activity = context.findNearbyComponentActivity()
        if (paymentClient == null || activity == null) {
            viewModel.onBazaarCoinPurchaseFailed("امکان باز کردن درگاه پرداخت کافه‌بازار وجود ندارد.")
            return
        }
        viewModel.onBazaarCoinPurchaseStarted(packageId)
        val executePurchase = {
            runCatching {
                paymentClient.purchaseProduct(
                    registry = activity.activityResultRegistry,
                    request = PurchaseRequest(
                        productId = packageId,
                        payload = "vista_coins",
                    ),
                ) {
                    purchaseSucceed { info ->
                        viewModel.verifyBazaarCoinPurchase(
                            productId = packageId,
                            purchaseToken = info.purchaseToken,
                            packageName = info.packageName.ifBlank { context.packageName },
                        )
                    }
                    purchaseCanceled { viewModel.onBazaarCoinPurchaseCanceled() }
                    purchaseFailed { throwable -> viewModel.onBazaarCoinPurchaseFailed(throwable.message) }
                    failedToBeginFlow { throwable ->
                        viewModel.onBazaarCoinPurchaseFailed(
                            throwable.message
                                ?: "برنامه کافه‌بازار روی دستگاه یافت نشد یا به‌روز نیست. لطفاً بازار را بررسی کنید.",
                        )
                    }
                }
            }.onFailure { throwable ->
                viewModel.onBazaarCoinPurchaseFailed(throwable.message)
            }
        }
        if (bazaarConnection?.getState() == ConnectionState.Connected) {
            executePurchase()
        } else {
            runCatching {
                bazaarConnection?.disconnect()
                bazaarConnection = paymentClient.connect {
                    connectionSucceed { executePurchase() }
                    connectionFailed { throwable ->
                        viewModel.onBazaarCoinPurchaseFailed(
                            throwable.message ?: "اتصال به درگاه کافه‌بازار برقرار نشد.",
                        )
                    }
                    disconnected {}
                }
            }.onFailure { throwable ->
                viewModel.onBazaarCoinPurchaseFailed(throwable.message)
            }
        }
    }

    fun launchStoreCoinPurchase(packageId: String) {
        when (state.storeChannel) {
            StoreChannel.Myket -> launchMyketCoinPurchase(packageId)
            StoreChannel.Bazaar -> launchBazaarCoinPurchase(packageId)
            StoreChannel.Direct -> viewModel.onBazaarCoinPurchaseFailed("خرید سکه فقط در نسخه فروشگاه در دسترس است.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.setLocationError(null)
            checkAndAcquireLocation(context, viewModel, coroutineScope, activeLocationListener)
        } else {
            val activity = context as? Activity
            val showRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION)
            } ?: true
            viewModel.setLocationError(if (!showRationale) "permission_forever" else "permission")
        }
    }

    LaunchedEffect(pledgeAccepted) {
        if (!pledgeAccepted) return@LaunchedEffect
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) {
            viewModel.setLocationError("permission")
        } else {
            checkAndAcquireLocation(context, viewModel, coroutineScope, activeLocationListener)
        }
    }

    LaunchedEffect(state.zoneTransition) {
        if (state.zoneTransition != null) {
            kotlinx.coroutines.delay(2500L)
            viewModel.clearZoneTransition()
        }
    }

    LaunchedEffect(state.errorMessage, state.infoMessage) {
        val message = state.errorMessage ?: state.infoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        if (state.errorMessage != null) viewModel.clearErrorMessage()
        if (state.infoMessage != null) viewModel.clearInfoMessage()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pledgeAccepted) {
                viewModel.refreshWallet()
                val err = viewModel.uiState.value.locationError
                if (err == "service_off" || err == "permission_forever" || err == "permission") {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    val gpsOn = isAnyLocationProviderEnabled(lm)
                    if ((fine || coarse) && gpsOn) {
                        viewModel.setLocationError(null)
                        checkAndAcquireLocation(context, viewModel, coroutineScope, activeLocationListener)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            activeLocationListener.value?.let { listener ->
                runCatching { lm?.removeUpdates(listener) }
            }
            activeLocationListener.value = null
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = canvasBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (isDark) Color(0xFF1F2430) else Color(0xFF1E293B),
                        contentColor = Color.White,
                    )
                }
            },
            topBar = {
                NearbyTopBar(
                    cityLabel = state.locationCity?.takeIf { it.isNotBlank() } ?: "محیط پاک و محترمانه",
                    inboxBadgeCount = state.totalInboxBadge,
                    onBack = onBack,
                    onOpenLikes = onOpenLikes,
                    onOpenFilters = { viewModel.setPreferencesSheetVisible(true) },
                )
            },
        ) { innerPadding ->
            val radarAccentColor by animateColorAsState(
                targetValue = Color(
                    (state.selectedIntentFilter ?: state.myIntent?.intentType)?.accentColorArgb ?: 0xFF009CE6,
                ),
                animationSpec = tween(300),
                label = "nearby_radar_accent",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (!pledgeAccepted) {
                    NearbySafetyPledgeView(
                        onAccept = {
                            prefs.edit().putBoolean(KEY_SAFETY_PLEDGE_V1, true).apply()
                            pledgeAccepted = true
                        },
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!state.isDisabled && state.locationError == null) {
                            NearbyControlStrip(
                                viewMode = state.viewMode,
                                onToggleViewMode = { mode -> viewModel.setViewMode(mode) },
                                selectedZone = state.zoneFilter,
                                onSelectZone = { zone -> viewModel.selectZoneFilter(zone) },
                                myIntent = state.myIntent,
                                onOpenIntentSheet = { viewModel.setIntentSheetVisible(true) },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            when {
                                state.isDisabled -> {
                                    DisabledDiscoveryView(
                                        onEnable = {
                                            checkAndAcquireLocation(context, viewModel, coroutineScope, activeLocationListener)
                                        },
                                    )
                                }
                                state.locationError != null -> {
                                    LocationErrorView(
                                        error = state.locationError!!,
                                        onRequestPermission = {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                ),
                                            )
                                        },
                                        onOpenGpsSettings = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                            }
                                        },
                                        onOpenAppSettings = {
                                            runCatching {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                                context.startActivity(intent)
                                            }
                                        },
                                        onBrowseAllIran = {
                                            viewModel.setLocationError(null)
                                            viewModel.selectZoneFilter(NearbyZoneFilter.RANDOM_ONLINE)
                                        },
                                    )
                                }
                                state.isLocating || (state.isLoading && state.cards.isEmpty()) -> {
                                    NearbyRadarScanningView(accentColor = radarAccentColor)
                                }
                                state.cards.isEmpty() -> {
                                    NearbyEmptyRadarView(
                                        onShowNationwide = {
                                            viewModel.selectZoneFilter(NearbyZoneFilter.RANDOM_ONLINE)
                                        },
                                        onOpenPreferences = { viewModel.setPreferencesSheetVisible(true) },
                                        onRefresh = {
                                            if (state.zoneFilter == NearbyZoneFilter.RANDOM_ONLINE) {
                                                viewModel.loadCards(reset = true, setRandomOnline = true)
                                            } else {
                                                checkAndAcquireLocation(context, viewModel, coroutineScope, activeLocationListener)
                                            }
                                        },
                                    )
                                }
                                state.viewMode == NearbyViewMode.GRID -> {
                                    NearbyGridView(
                                        candidates = state.cards,
                                        onCandidateClick = { card -> viewModel.openPreview(card) },
                                        onLikeClick = { card -> viewModel.likeCandidate(card, action = "like") },
                                        onChatRequestClick = { card -> viewModel.openChatRequestComposer(card) },
                                        onLoadMore = { viewModel.loadCards(reset = false) },
                                    )
                                }
                                else -> {
                                    NearbyDeck(
                                        cards = state.cards,
                                        currentIndex = state.currentIndex,
                                        canUndo = state.canUndo,
                                        onSwipeBrowse = { viewModel.advance(forward = true, wrap = true) },
                                        onLike = { viewModel.likeCurrent() },
                                        onPass = { viewModel.passCurrent() },
                                        onUndo = { viewModel.undoLastSwipe() },
                                        onChatRequest = { card -> viewModel.openChatRequestComposer(card) },
                                        onOpenProfile = { card -> viewModel.openPreview(card) },
                                        onReport = { card -> reportingCandidate = card },
                                        zoneTransition = state.zoneTransition,
                                    )
                                }
                            }
                        }
                    }

                    state.matchedResult?.let { matchResult ->
                        NearbyMatchDialog(
                            matchResult = matchResult,
                            candidate = state.matchedCandidate,
                            onDismiss = { viewModel.clearMatchDialog() },
                            onStartChat = { matchId, otherUserId, username, avatarUrl ->
                                viewModel.clearMatchDialog()
                                viewModel.openMatchChat(matchId, otherUserId) { conversationId ->
                                    onOpenChat(conversationId, otherUserId, username, avatarUrl)
                                }
                            },
                        )
                    }

                    state.previewCandidate?.let { candidate ->
                        NearbyProfilePreviewSheet(
                            candidate = candidate,
                            superlikeCoinCost = state.wallet.superlikeCoinCost,
                            onDismiss = { viewModel.dismissPreview() },
                            onOpenFullProfile = {
                                viewModel.dismissPreview()
                                onOpenProfile(candidate.userId, candidate.username)
                            },
                            onSendChatRequest = {
                                viewModel.dismissPreview()
                                viewModel.openChatRequestComposer(candidate)
                            },
                            onLike = {
                                viewModel.dismissPreview()
                                viewModel.likeCandidate(candidate, action = "like")
                            },
                            onSuperlike = {
                                viewModel.dismissPreview()
                                viewModel.likeCandidate(candidate, action = "superlike")
                            },
                            onReport = {
                                viewModel.dismissPreview()
                                reportingCandidate = candidate
                            },
                        )
                    }

                    state.chatRequestTarget?.let { target ->
                        NearbyChatRequestDialog(
                            target = target,
                            wallet = state.wallet,
                            isSending = state.isSendingChatRequest,
                            onDismiss = { viewModel.dismissChatRequestComposer() },
                            onSend = { intro -> viewModel.sendChatRequest(target.userId, intro) },
                            onOpenShop = {
                                viewModel.dismissChatRequestComposer()
                                viewModel.openShop()
                            },
                        )
                    }

                    if (state.isShopVisible) {
                        NearbyShopSheet(
                            wallet = state.wallet,
                            packs = state.shopPacks,
                            coinPackages = state.coinPackages,
                            sampleRateLabel = state.sampleRateLabel,
                            isLoading = state.isShopLoading,
                            purchasingId = state.shopPurchasingId,
                            hasPendingVerification = state.pendingBazaarVerification != null,
                            shopMessage = state.shopMessage,
                            onDismiss = { viewModel.closeShop() },
                            onBuyRequestPack = { packId -> viewModel.buyChatRequestPack(packId) },
                            onBuyCoinPackage = { packageId -> launchStoreCoinPurchase(packageId) },
                            onVerifyPendingPayment = { viewModel.retryPendingBazaarVerification() },
                            onClearMessage = { viewModel.clearShopMessage() },
                            storeChannel = state.storeChannel,
                        )
                    }

                    if (state.isPreferencesSheetVisible) {
                        NearbyPreferencesSheet(
                            preferences = state.preferences,
                            coins = state.wallet.coins,
                            requestsAvailable = state.wallet.totalAvailableRequests,
                            onOpenShop = { viewModel.openShop() },
                            onDismiss = { viewModel.setPreferencesSheetVisible(false) },
                            onSave = { viewModel.updatePreferences(it) },
                            onToggleEnable = { enabled ->
                                if (!enabled) viewModel.disableDiscovery() else viewModel.initBootstrap()
                            },
                        )
                    }

                    if (state.isIntentSheetVisible) {
                        SetNearbyIntentSheet(
                            currentIntent = state.myIntent,
                            onSave = { iType, iNote, iVenue, iTtl ->
                                viewModel.setMyIntent(iType, iNote, iVenue, iTtl)
                            },
                            onClear = { viewModel.clearMyIntent() },
                            onDismiss = { viewModel.setIntentSheetVisible(false) },
                        )
                    }

                    reportingCandidate?.let { candidate ->
                        ReportModalSheet(
                            candidate = candidate,
                            onDismiss = { reportingCandidate = null },
                            onReport = { reason ->
                                viewModel.reportUser(candidate.userId, reason)
                                reportingCandidate = null
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyTopBar(
    cityLabel: String,
    inboxBadgeCount: Int,
    onBack: () -> Unit,
    onOpenLikes: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val barBg = if (isDark) Color(0xFF14171F) else Color.White
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val pillBg = if (isDark) Color(0xFF1F2430) else Color(0xFFF1F5F9)

    Surface(
        color = barBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = pillBg,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "بازگشت",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اطراف من",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = cityLabel,
                        fontFamily = VistaFontFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Clear labeled "پیام‌ها" (Likes / Matches / Requests)
                Surface(
                    onClick = onOpenLikes,
                    shape = RoundedCornerShape(999.dp),
                    color = if (inboxBadgeCount > 0) Color(0xFFF43F5E).copy(alpha = 0.14f) else pillBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = NearbyIcons.LikeHeartFilled,
                            contentDescription = "پیام‌ها و پسندها",
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (inboxBadgeCount > 0) {
                                "پیام‌ها (${inboxBadgeCount.toString().toPersianDigits()})"
                            } else {
                                "پیام‌ها"
                            },
                            fontFamily = VistaFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (inboxBadgeCount > 0) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Clear labeled "فیلتر"
                Surface(
                    onClick = onOpenFilters,
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = NearbyIcons.FilterSliders,
                            contentDescription = "تنظیمات و فیلترها",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "فیلتر",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = hairline)
        }
    }
}

@Composable
private fun NearbyControlStrip(
    viewMode: NearbyViewMode,
    onToggleViewMode: (NearbyViewMode) -> Unit,
    selectedZone: NearbyZoneFilter,
    onSelectZone: (NearbyZoneFilter) -> Unit,
    myIntent: ActiveNearbyIntent?,
    onOpenIntentSheet: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val pillBg = if (isDark) Color(0xFF1A1E29) else Color.White
    val borderCol = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val intentAccent = myIntent?.let { Color(it.intentType.accentColorArgb) } ?: VistaBrandColors.ViuBlueDeep

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Accessible Segmented View Switcher: کارتی / فهرست
        item {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                border = BorderStroke(0.8.dp, borderCol),
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    SegmentedViewPill(
                        label = "پیشنهادها",
                        icon = NearbyIcons.DeckCards,
                        selected = viewMode == NearbyViewMode.DECK,
                        onClick = { onToggleViewMode(NearbyViewMode.DECK) },
                    )
                    SegmentedViewPill(
                        label = "فهرست",
                        icon = NearbyIcons.PhotoGrid,
                        selected = viewMode == NearbyViewMode.GRID,
                        onClick = { onToggleViewMode(NearbyViewMode.GRID) },
                    )
                }
            }
        }

        // Clean Active Intent CTA (Zero raw emojis)
        item {
            Surface(
                onClick = onOpenIntentSheet,
                shape = RoundedCornerShape(999.dp),
                color = intentAccent.copy(alpha = if (myIntent != null) 0.16f else 0.10f),
                border = BorderStroke(1.dp, intentAccent.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = myIntent?.intentType?.vectorIcon() ?: NearbyIcons.CoffeeCup,
                        contentDescription = null,
                        tint = intentAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (myIntent != null) "پایه ${myIntent.intentType.titleFa}" else "الان پایه چی هستی؟",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = intentAccent,
                    )
                }
            }
        }

        // Zone Filter Chips
        items(NearbyZoneFilter.entries) { zone ->
            val selected = zone == selectedZone
            Surface(
                onClick = { onSelectZone(zone) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) VistaBrandColors.ViuBlueDeep else pillBg,
                border = if (selected) null else BorderStroke(0.8.dp, borderCol),
            ) {
                Text(
                    text = zone.label,
                    fontFamily = VistaFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SegmentedViewPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) VistaBrandColors.ViuBlueDeep else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                fontFamily = VistaFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NearbySafetyPledgeView(
    onAccept: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color(0xFF171B24) else Color.White
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.viu_nearby_safety),
            contentDescription = "محیط پاک اطراف من",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(152.dp),
        )

        Spacer(Modifier.height(14.dp))

        Text(
            text = "محیط پاک و محترمانه اطراف من",
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "برای آشنایی سالم و محترمانه با هم‌شهری‌ها، رعایت این ۳ اصل برای همه کاربران الزامی است:",
            fontFamily = VistaFontFamily,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(0.8.dp, hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SafetyRuleRow(
                    icon = NearbyIcons.ShieldHeart,
                    tint = Color(0xFF10B981),
                    title = "ادب و احترام کامل",
                    subtitle = "هرگونه توهین، مزاحمت یا پیشنهاد نامتعارف فوراً مسدود می‌شود.",
                )
                HorizontalDivider(thickness = 0.5.dp, color = hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SafetyRuleRow(
                    icon = NearbyIcons.PassClose,
                    tint = VistaBrandColors.ViuBlueDeep,
                    title = "بدون شماره تماس و تبلیغات",
                    subtitle = "نوشتن شماره تلفن، آیدی تلگرام/اینستا و تبلیغ سرویس مجاز نیست.",
                )
                HorizontalDivider(thickness = 0.5.dp, color = hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SafetyRuleRow(
                    icon = NearbyIcons.ReportShield,
                    tint = Color(0xFFF59E0B),
                    title = "گزارش سریع و حذف خودکار",
                    subtitle = "با زدن دکمه گزارش روی هر کارت، فرد متخلف فوراً حذف و بررسی می‌شود.",
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onAccept,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VistaBrandColors.ViuBlueDeep,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text(
                text = "قبول دارم و وارد می‌شوم",
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
            )
        }
    }
}

@Composable
private fun SafetyRuleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = VistaFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NearbyDeck(
    cards: List<NearbyCandidate>,
    currentIndex: Int,
    canUndo: Boolean,
    onSwipeBrowse: () -> Unit,
    onLike: () -> Unit,
    onPass: () -> Unit,
    onUndo: () -> Unit,
    onChatRequest: (NearbyCandidate) -> Unit,
    onOpenProfile: (NearbyCandidate) -> Unit,
    onReport: (NearbyCandidate) -> Unit,
    zoneTransition: String?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberVistaHaptics()
    val safeIndex = currentIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0))
    val currentCard = cards.getOrNull(safeIndex)
    val nextCard = if (cards.size > 1) cards.getOrNull((safeIndex + 1) % cards.size) else null

    val dragOffset = remember(safeIndex) { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (nextCard != null) {
                val dragProgress = (kotlin.math.abs(dragOffset.value.x) / 220f).coerceIn(0f, 1f)
                val scale = 0.94f + dragProgress * 0.06f
                NearbyCard(
                    candidate = nextCard,
                    onTap = { onOpenProfile(nextCard) },
                    onReport = { onReport(nextCard) },
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(scale),
                )
            }

            if (currentCard != null) {
                val rotationAngle = (dragOffset.value.x / 400f).coerceIn(-12f, 12f)
                val likeAlpha = ((dragOffset.value.x - 40f) / 140f).coerceIn(0f, 1f)
                val passAlpha = ((-dragOffset.value.x - 40f) / 140f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = dragOffset.value.x
                            translationY = dragOffset.value.y * 0.35f
                            rotationZ = rotationAngle
                        }
                        .pointerInput(safeIndex) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch { dragOffset.snapTo(dragOffset.value + dragAmount) }
                                },
                                onDragEnd = {
                                    scope.launch {
                                        val totalX = dragOffset.value.x
                                        when {
                                            totalX > 220f -> {
                                                haptics.confirm()
                                                dragOffset.animateTo(Offset(1100f, dragOffset.value.y), tween(200))
                                                onLike()
                                            }
                                            totalX < -220f -> {
                                                haptics.tap()
                                                dragOffset.animateTo(Offset(-1100f, dragOffset.value.y), tween(200))
                                                onPass()
                                            }
                                            else -> {
                                                dragOffset.animateTo(Offset.Zero, tween(220))
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragOffset.animateTo(Offset.Zero, tween(200)) }
                                },
                            )
                        },
                ) {
                    NearbyCard(
                        candidate = currentCard,
                        onTap = { onOpenProfile(currentCard) },
                        onReport = { onReport(currentCard) },
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (likeAlpha > 0.05f) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.90f * likeAlpha),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 66.dp, start = 20.dp),
                        ) {
                            Text(
                                text = "پسندیدم",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    if (passAlpha > 0.05f) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF475569).copy(alpha = 0.90f * passAlpha),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 66.dp, end = 20.dp),
                        ) {
                            Text(
                                text = "نفر بعدی",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            if (zoneTransition != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.80f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Text(
                        text = zoneTransition,
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Dedicated Accessible Action Dock Below Card (with plain Persian captions)
        if (currentCard != null) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canUndo) {
                    DeckActionButton(
                        icon = NearbyIcons.UndoArrow,
                        label = "برگشت",
                        size = 48.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            haptics.tap()
                            onUndo()
                        },
                    )
                }

                DeckActionButton(
                    icon = NearbyIcons.PassClose,
                    label = "بعدی",
                    size = 56.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = Color(0xFF64748B),
                    onClick = {
                        haptics.tap()
                        onPass()
                    },
                )

                DeckActionButton(
                    icon = NearbyIcons.WaveChat,
                    label = if (currentCard.hasPendingChatRequest) "ارسال شد" else "گفتگو",
                    size = 60.dp,
                    containerColor = VistaBrandColors.ViuBlueDeep,
                    contentColor = Color.White,
                    onClick = {
                        haptics.tap()
                        onChatRequest(currentCard)
                    },
                )

                DeckActionButton(
                    icon = NearbyIcons.LikeHeartFilled,
                    label = "پسندیدن",
                    size = 62.dp,
                    containerColor = Color(0xFFF43F5E),
                    contentColor = Color.White,
                    onClick = {
                        haptics.confirm()
                        onLike()
                    },
                )
            }
        }
    }
}

@Composable
private fun DeckActionButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .vistaPressScale()
            .clickable(onClick = onClick),
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(0.8.dp, hairline),
            shadowElevation = 4.dp,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.44f),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun DisabledDiscoveryView(
    onEnable: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = DesignSystemR.drawable.viu_state_empty_chat),
            contentDescription = null,
            modifier = Modifier.size(144.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "نمایش شما در اطراف من خاموش است",
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 19.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "هر زمان بخواهید می‌توانید دوباره روشن کنید تا هم‌شهری‌های نزدیکتان را ببینید.",
            fontFamily = VistaFontFamily,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onEnable,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VistaBrandColors.ViuBlueDeep),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = "روشن کردن دوباره",
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun LocationErrorView(
    error: String,
    onRequestPermission: () -> Unit,
    onOpenGpsSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onBrowseAllIran: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color(0xFF171B24) else Color.White
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val (title, subtitle, btnLabel, onPrimary) = when (error) {
        "permission_forever" -> Quad(
            "نیاز به دسترسی موقعیت مکانی",
            "برای نمایش هم‌شهری‌های نزدیکتان، دسترسی مکان را در تنظیمات گوشی روشن کنید. آدرس دقیق شما هرگز نشان داده نمی‌شود.",
            "باز کردن تنظیمات گوشی",
            onOpenAppSettings,
        )
        "service_off" -> Quad(
            "مکان‌یاب (GPS) گوشی خاموش است",
            "لطفاً مکان‌یاب گوشی را روشن کنید یا افراد آنلاین سراسر ایران را ببینید.",
            "روشن کردن مکان‌یاب",
            onOpenGpsSettings,
        )
        "location_required" -> Quad(
            "انتخاب موقعیت برای نمایش نزدیک‌ها",
            "با یک لمس موقعیت حدودی شهر شما ثبت می‌شود تا فقط افراد همان محدوده نمایش داده شوند.",
            "پیدا کردن شهر من",
            onRequestPermission,
        )
        else -> Quad(
            "نمایش افراد هم‌شهری و نزدیک",
            "برای پیدا کردن کاربران نزدیکتان اجازه دسترسی به مکان گوشی را بدهید. آدرس دقیق خانه شما هرگز دیده نمی‌شود.",
            "روشن کردن مکان‌یاب",
            onRequestPermission,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.viu_nearby_safety),
            contentDescription = null,
            modifier = Modifier.size(142.dp),
        )
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(0.8.dp, hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    fontFamily = VistaFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VistaBrandColors.ViuBlueDeep,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = btnLabel,
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onBrowseAllIran,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = "مشاهده افراد آنلاین سراسر ایران",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: () -> Unit)

@Composable
private fun NearbyRadarScanningView(
    accentColor: Color = VistaBrandColors.ViuBlueDeep,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_sweep",
    )
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_scale",
    )
    val waveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_alpha",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(230.dp)) {
                val centerOffset = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.width / 2f

                drawCircle(color = accentColor.copy(alpha = 0.12f), radius = maxRadius, style = Stroke(1.4.dp.toPx()))
                drawCircle(color = accentColor.copy(alpha = 0.18f), radius = maxRadius * 0.66f, style = Stroke(1.4.dp.toPx()))
                drawCircle(color = accentColor.copy(alpha = waveAlpha * 0.45f), radius = maxRadius * waveScale, style = Stroke(2.dp.toPx()))

                rotate(sweepAngle, pivot = centerOffset) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, accentColor.copy(alpha = 0.28f)),
                            center = centerOffset,
                        ),
                        startAngle = 0f,
                        sweepAngle = 55f,
                        useCenter = true,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .shadow(8.dp, CircleShape)
                    .size(60.dp)
                    .background(accentColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "در حال پیدا کردن افراد نزدیک شما...",
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "تنها چند لحظه صبر کنید",
            fontFamily = VistaFontFamily,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NearbyEmptyRadarView(
    onShowNationwide: () -> Unit,
    onOpenPreferences: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = DesignSystemR.drawable.viu_state_search_empty),
            contentDescription = null,
            modifier = Modifier.size(144.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "الان فرد جدیدی در این محدوده نیست",
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.5.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "می‌توانید افراد آنلاین در سراسر ایران را ببینید یا محدوده فاصله را در فیلترها بیشتر کنید.",
            fontFamily = VistaFontFamily,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        Button(
            onClick = onShowNationwide,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VistaBrandColors.ViuBlueDeep,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = "نمایش افراد آنلاین سراسر ایران",
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onOpenPreferences,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(NearbyIcons.FilterSliders, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("تنظیمات فیلتر", fontFamily = VistaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("تلاش مجدد", fontFamily = VistaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportModalSheet(
    candidate: NearbyCandidate,
    onDismiss: () -> Unit,
    onReport: (String) -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val sheetBg = if (isDark) Color(0xFF14171E) else Color(0xFFF6F7F9)
    val rowBg = if (isDark) Color(0xFF1C212C) else Color.White
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val reasons = listOf(
        "پیشنهاد نامتعارف یا غیراخلاقی",
        "گذاشتن شماره تماس یا آیدی شبکه‌ها",
        "توهین، فحاشی یا بی‌احترامی",
        "پروفایل جعلی یا غیرواقعی",
        "تبلیغات یا مزاحمت",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .padding(bottom = 18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = NearbyIcons.ReportShield,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "گزارش تخلف ${candidate.fullName}",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "پس از ثبت گزارش، این کاربر فوراً از صفحه شما حذف می‌شود",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = rowBg,
                    border = BorderStroke(0.6.dp, hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        reasons.forEachIndexed { idx, reason ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = 0.5.dp, color = hairline)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onReport(reason) }
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = reason,
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isAnyLocationProviderEnabled(locationManager: LocationManager?): Boolean {
    if (locationManager == null) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        if (runCatching { locationManager.isLocationEnabled }.getOrDefault(false)) return true
    }
    val fused = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
    } else {
        false
    }
    val gps = runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
    val network = runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
    return fused || gps || network
}

private suspend fun resolveCityAndProvinceOffMain(
    context: Context,
    lat: Double,
    lng: Double,
): Pair<String?, String?> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    withTimeoutOrNull(3_500L) {
        fun extract(locale: java.util.Locale): Pair<String?, String?>? {
            return runCatching {
                @Suppress("DEPRECATION")
                val addresses = android.location.Geocoder(appCtx, locale).getFromLocation(lat, lng, 3)
                val addr = addresses?.firstOrNull { !it.locality.isNullOrBlank() || !it.subAdminArea.isNullOrBlank() }
                    ?: addresses?.firstOrNull()
                    ?: return@runCatching null
                val rawCity = addr.locality?.takeIf { it.isNotBlank() }
                    ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                val cleanCity = rawCity?.trim()
                    ?.removePrefix("شهرستان ")
                    ?.removePrefix("شهر ")
                    ?.trim()
                val cleanProvince = addr.adminArea?.trim()?.removePrefix("استان ")?.trim()
                if (cleanCity.isNullOrBlank() && cleanProvince.isNullOrBlank()) null else cleanCity to cleanProvince
            }.getOrNull()
        }

        val fa = extract(java.util.Locale.forLanguageTag("fa-IR"))
        if (fa != null && !fa.first.isNullOrBlank()) fa
        else extract(java.util.Locale.ENGLISH) ?: (fa ?: (null to null))
    } ?: (null to null)
}

private fun checkAndAcquireLocation(
    context: Context,
    viewModel: NearbyViewModel,
    scope: CoroutineScope,
    activeListenerHolder: androidx.compose.runtime.MutableState<LocationListener?>,
) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (!isAnyLocationProviderEnabled(locationManager)) {
        viewModel.setLocationError("service_off")
        return
    }
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) {
        viewModel.setLocationError("permission")
        return
    }
    try {
        val prewarmed = viewModel.locationSnapshotCache?.latest(15 * 60_000L)
        if (prewarmed != null) {
            if (!prewarmed.city.isNullOrBlank()) {
                viewModel.onLocationAcquired(
                    lat = prewarmed.latitude,
                    lng = prewarmed.longitude,
                    cityName = prewarmed.city,
                    provinceName = prewarmed.province,
                )
            } else {
                scope.launch {
                    val (city, province) = resolveCityAndProvinceOffMain(
                        context,
                        prewarmed.latitude,
                        prewarmed.longitude,
                    )
                    viewModel.onLocationAcquired(prewarmed.latitude, prewarmed.longitude, city, province)
                }
            }
            return
        }

        val candidates = listOfNotNull(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { locationManager?.getLastKnownLocation(LocationManager.FUSED_PROVIDER) }.getOrNull()
            } else null,
            if (fineGranted) runCatching { locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull() else null,
            runCatching { locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
            if (fineGranted) runCatching { locationManager?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull() else null,
        )
        val freshest = candidates.maxByOrNull { it.time }
        val isRecent = freshest != null && (System.currentTimeMillis() - freshest.time) <= 15 * 60 * 1000L

        if (freshest != null && isRecent) {
            scope.launch {
                val (city, province) = resolveCityAndProvinceOffMain(context, freshest.latitude, freshest.longitude)
                viewModel.onLocationAcquired(freshest.latitude, freshest.longitude, city, province)
            }
        } else {
            if (freshest != null) {
                scope.launch {
                    val (city, province) = resolveCityAndProvinceOffMain(context, freshest.latitude, freshest.longitude)
                    viewModel.onLocationAcquired(freshest.latitude, freshest.longitude, city, province)
                }
            }
            val activeProvider = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    runCatching { locationManager?.isProviderEnabled(LocationManager.FUSED_PROVIDER) == true }.getOrDefault(false) ->
                    LocationManager.FUSED_PROVIDER
                runCatching { locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                fineGranted && runCatching { locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                else -> null
            }
            if (activeProvider != null && locationManager != null) {
                activeListenerHolder.value?.let { oldListener ->
                    runCatching { locationManager.removeUpdates(oldListener) }
                }
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        activeListenerHolder.value = null
                        runCatching { locationManager.removeUpdates(this) }
                        scope.launch {
                            val (city, province) = resolveCityAndProvinceOffMain(context, location.latitude, location.longitude)
                            viewModel.onLocationAcquired(location.latitude, location.longitude, city, province)
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {
                        viewModel.setLocationError("service_off")
                    }
                }
                activeListenerHolder.value = listener
                @Suppress("DEPRECATION")
                locationManager.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
            } else if (freshest == null) {
                viewModel.setLocationError("failed")
            }
        }
    } catch (_: SecurityException) {
        viewModel.setLocationError("permission")
    } catch (_: Exception) {
        viewModel.setLocationError("failed")
    }
}
