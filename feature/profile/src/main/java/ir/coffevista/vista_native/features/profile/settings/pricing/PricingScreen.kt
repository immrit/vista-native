package ir.coffevista.vista_native.features.profile.settings.pricing

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest
import ir.coffevista.vista_native.core.designsystem.billing.MyketActivityParseResult
import ir.coffevista.vista_native.core.designsystem.billing.MyketBillingClient
import ir.coffevista.vista_native.core.designsystem.billing.MyketBuyLaunchResult
import ir.coffevista.vista_native.core.designsystem.component.VistaCoinIcon
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsDivider
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGroup
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsSection
import kotlinx.coroutines.launch

private const val BAZAAR_RSA_PUBLIC_KEY =
    "MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDFm5WUUaqhq2Ha3Al1b8OmGNnBCsPNNjbp04bDJUCFo/QTF6P9JPpqAwVeo0MqR84WEo3KKZBwIYA+aJZuVPYjZ5J6S9tJ1McWKY0v4+6s4PR07Z5N55TMCFz0ofi0GsnpQHVp94zLvhYBQqQatLBq0XsmOiPWTHt2UgP7d0ib2anR2LtRE/1J1WPe2/lji4u8b1+CLRgfT3hzdfqv2RkrpAn69GYqEfUuohQyQK8CAwEAAQ=="

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

data class PricingPlanUiModel(
    val id: String,
    val title: String,
    val price: String,
    val description: String,
    val badge: String? = null,
    val originalPrice: String? = null,
    val recommended: Boolean = false,
)

data class PremiumFeatureUiModel(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PricingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
    pendingPaymentCallbackQuery: String? = null,
    onConsumePaymentCallbackQuery: () -> Unit = {},
    viewModel: PricingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val plans = uiState.plans
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storeChannel = uiState.storeChannel
    val activeGateway = uiState.activeGateway
    val screenColors = rememberVistaScreenColors()
    val isDark = screenColors.isDark
    val haptics = rememberVistaHaptics()

    val features = listOf(
        PremiumFeatureUiModel(
            VistaIcons.VistaAi,
            "دسترسی به هوش مصنوعی Vista AI",
            "سهمیه اشتراک برنزی در ai.cafevista.ir و اولویت در مدل‌های Vista-1 Flash و Vista-1 Social.",
        ),
        PremiumFeatureUiModel(
            VistaIcons.VistaAi,
            "تحلیل هوشمند پست، نظرات و پروفایل",
            "خلاصه‌سازی نظرات، راستی‌آزمایی پست‌ها، سنجش تفاهم پروفایل و منشن \u2066@vista\u2069.",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.Verified,
            "نشان تأیید طلایی ویستا",
            "تیک طلایی کنار نام شما در پروفایل، پست‌ها، کامنت‌ها و چت نمایش داده می‌شود.",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.Timelapse,
            "استوری بیش از ۲۴ ساعت (۴۸ ساعته)",
            "استوری‌های شما تا ۴۸ ساعت فعال می‌مانند (کاربران عادی: حداکثر ۲۴ ساعت).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.EditNote,
            "ویرایش پست و کامنت پس از انتشار",
            "متن پست‌ها و کامنت‌های خود را پس از انتشار ویرایش کنید (برای کاربران عادی قفل است).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.TextSnippet,
            "پست‌های طولانی‌تر تا ۱٬۰۰۰ کاراکتر",
            "انتشار متن و کپشن تا ۱٬۰۰۰ کاراکتر (کاربران عادی: تا ۳۰۰ کاراکتر).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.UploadFile,
            "ارسال فایل و کلیپ تا ۵۰ مگابایت",
            "ارسال ویدیو، تصویر و فایل در پست و چت شخصی تا ۵۰ مگابایت (کاربران عادی: تا ۱۰ مگابایت).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.Videocam,
            "انتشار ویدیو تا ۲ دقیقه",
            "آپلود و انتشار ویدیوهای تا ۲ دقیقه در پست‌ها (کاربران عادی: ۱ دقیقه).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.MusicNote,
            "انتشار موسیقی در پست‌ها",
            "امکان افزودن موسیقی روی پست‌ها (برای کاربران عادی غیرفعال است).",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.VisibilityOff,
            "کنترل نمایش لایک و کامنت",
            "امکان باز یا بسته کردن نمایش تعداد لایک و کامنت برای هر پست.",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.TrendingUp,
            "اولویت در نتایج جستجو (رتبه سوم)",
            "نمایش بالاتر پروفایل شما نسبت به کاربران عادی در نتایج جستجو.",
        ),
        PremiumFeatureUiModel(
            Icons.Outlined.Block,
            "حذف کامل تبلیغات",
            "استفاده از تمام بخش‌های ویستا بدون نمایش هیچ‌گونه تبلیغ.",
        ),
    )

    val displayedFeatures = remember(uiState.remotePremiumFeatures, features) {
        if (uiState.remotePremiumFeatures.isNotEmpty()) {
            uiState.remotePremiumFeatures.map { label ->
                PremiumFeatureUiModel(
                    icon = Icons.Outlined.Verified,
                    title = label,
                    subtitle = "",
                )
            }
        } else {
            features
        }
    }

    var selectedPlanIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(plans) {
        val recommendedIndex = plans.indexOfFirst { it.recommended }
        if (recommendedIndex >= 0) {
            selectedPlanIndex = recommendedIndex
        }
    }
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var showPaymentConfirmation by remember { mutableStateOf(false) }
    val selectedPlan = plans.getOrNull(selectedPlanIndex.coerceAtLeast(0)) ?: plans.firstOrNull()
    val snackbarHostState = remember { SnackbarHostState() }

    // CafeBazaar billing (only initialized in Bazaar store flavor)
    val bazaarPayment = remember(context, storeChannel) {
        if (storeChannel == StoreChannel.Bazaar) {
            Payment(
                context = context.applicationContext,
                config = PaymentConfiguration(
                    localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = BAZAAR_RSA_PUBLIC_KEY),
                ),
            )
        } else {
            null
        }
    }
    var bazaarConnection by remember { mutableStateOf<Connection?>(null) }

    DisposableEffect(bazaarPayment) {
        val connection = bazaarPayment?.let { paymentClient ->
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

    // Myket billing (only initialized in Myket store flavor)
    val myketClient = remember(context, storeChannel) {
        if (storeChannel == StoreChannel.Myket) {
            MyketBillingClient(
                context = context.applicationContext,
                publicKeyBase64 = viewModel.storeBillingConfig.myketPublicKey,
            )
        } else {
            null
        }
    }
    var pendingMyketSku by rememberSaveable { mutableStateOf("") }
    var pendingMyketPayload by rememberSaveable { mutableStateOf("") }
    fun handleMyketActivityResult(resultCode: Int, data: Intent?) {
        val client = myketClient
        if (client == null) {
            viewModel.onBazaarPurchaseFailed("سرویس پرداخت مایکت آماده نیست.")
            return
        }
        when (val parsed = client.parseActivityResult(resultCode, data, pendingMyketSku, pendingMyketPayload)) {
            is MyketActivityParseResult.Success -> {
                viewModel.verifyMyketPurchase(
                    productId = parsed.purchase.productId,
                    purchaseToken = parsed.purchase.purchaseToken,
                    packageName = parsed.purchase.packageName,
                )
            }
            MyketActivityParseResult.Canceled -> viewModel.onBazaarPurchaseCanceled()
            is MyketActivityParseResult.Error -> viewModel.onBazaarPurchaseFailed(parsed.message)
        }
    }
    val myketActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        handleMyketActivityResult(result.resultCode, result.data)
    }
    val myketV2ActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        handleMyketActivityResult(result.resultCode, result.data)
    }

    DisposableEffect(myketClient) {
        onDispose {
            myketClient?.disconnect()
        }
    }

    fun launchBazaarProduct(productId: String, isSubscription: Boolean) {
        val paymentClient = bazaarPayment
        val activity = context.findComponentActivity()
        if (paymentClient == null || activity == null) {
            viewModel.onBazaarPurchaseFailed("امکان باز کردن درگاه پرداخت کافه‌بازار وجود ندارد.")
            return
        }
        viewModel.onBazaarPurchaseStarted()
        val executePurchase = {
            runCatching {
                if (isSubscription) {
                    paymentClient.subscribeProduct(
                        registry = activity.activityResultRegistry,
                        request = PurchaseRequest(
                            productId = productId,
                            payload = viewModel.resolveBazaarPayload(),
                        ),
                    ) {
                        purchaseSucceed { info ->
                            viewModel.verifyBazaarPurchase(
                                productId = productId,
                                purchaseToken = info.purchaseToken,
                                packageName = info.packageName.ifBlank { context.packageName },
                            )
                        }
                        purchaseCanceled { viewModel.onBazaarPurchaseCanceled() }
                        purchaseFailed { throwable -> viewModel.onBazaarPurchaseFailed(throwable.message) }
                        failedToBeginFlow { throwable ->
                            viewModel.onBazaarPurchaseFailed(
                                throwable.message ?: "برنامه کافه‌بازار روی دستگاه یافت نشد یا به‌روز نیست. لطفاً برنامه بازار را نصب یا به‌روزرسانی کنید.",
                            )
                        }
                    }
                } else {
                    paymentClient.purchaseProduct(
                        registry = activity.activityResultRegistry,
                        request = PurchaseRequest(
                            productId = productId,
                            payload = viewModel.resolveBazaarPayload(),
                        ),
                    ) {
                        purchaseSucceed { info ->
                            viewModel.verifyBazaarPurchase(
                                productId = productId,
                                purchaseToken = info.purchaseToken,
                                packageName = info.packageName.ifBlank { context.packageName },
                            )
                        }
                        purchaseCanceled { viewModel.onBazaarPurchaseCanceled() }
                        purchaseFailed { throwable -> viewModel.onBazaarPurchaseFailed(throwable.message) }
                        failedToBeginFlow { throwable ->
                            viewModel.onBazaarPurchaseFailed(
                                throwable.message ?: "برنامه کافه‌بازار روی دستگاه یافت نشد یا به‌روز نیست. لطفاً برنامه بازار را نصب یا به‌روزرسانی کنید.",
                            )
                        }
                    }
                }
            }.onFailure { throwable ->
                viewModel.onBazaarPurchaseFailed(throwable.message)
            }
        }
        if (bazaarConnection?.getState() == ConnectionState.Connected) {
            executePurchase()
        } else {
            runCatching {
                bazaarConnection = paymentClient.connect {
                    connectionSucceed { executePurchase() }
                    connectionFailed { throwable ->
                        viewModel.onBazaarPurchaseFailed(
                            throwable.message ?: "اتصال به درگاه کافه‌بازار برقرار نشد. از نصب و ورود به برنامه بازار اطمینان حاصل کنید.",
                        )
                    }
                    disconnected {}
                }
            }.onFailure { throwable ->
                viewModel.onBazaarPurchaseFailed(throwable.message)
            }
        }
    }

    fun launchMyketProduct(productId: String) {
        val client = myketClient
        if (client == null) {
            viewModel.onBazaarPurchaseFailed("امکان باز کردن درگاه پرداخت مایکت وجود ندارد.")
            return
        }
        viewModel.onStorePurchaseStarted()
        val devPayload = viewModel.resolveBazaarPayload()
        pendingMyketSku = productId
        pendingMyketPayload = devPayload
        scope.launch {
            when (val launchResult = client.startPurchase(sku = productId, developerPayload = devPayload)) {
                is MyketBuyLaunchResult.LaunchIntent -> {
                    runCatching {
                        myketV2ActivityLauncher.launch(launchResult.intent)
                    }.onFailure { err ->
                        viewModel.onBazaarPurchaseFailed(err.message ?: "باز کردن صفحه پرداخت مایکت ناموفق بود.")
                    }
                }
                is MyketBuyLaunchResult.LaunchIntentSender -> {
                    runCatching {
                        myketActivityLauncher.launch(launchResult.request)
                    }.onFailure { err ->
                        viewModel.onBazaarPurchaseFailed(err.message ?: "باز کردن صفحه پرداخت مایکت ناموفق بود.")
                    }
                }
                is MyketBuyLaunchResult.RecoveredOwnedPurchase -> {
                    viewModel.verifyMyketPurchase(
                        productId = launchResult.purchase.productId,
                        purchaseToken = launchResult.purchase.purchaseToken,
                        packageName = launchResult.purchase.packageName,
                    )
                }
                is MyketBuyLaunchResult.Error -> {
                    viewModel.onBazaarPurchaseFailed(launchResult.message)
                }
            }
        }
    }

    fun launchCheckout(productId: String, isSubscription: Boolean) {
        when (activeGateway) {
            "zibal" -> viewModel.startZibalPurchase(productId)
            "myket" -> launchMyketProduct(productId)
            else -> launchBazaarProduct(productId, isSubscription)
        }
    }

    LaunchedEffect(pendingPaymentCallbackQuery) {
        val q = pendingPaymentCallbackQuery
        if (!q.isNullOrBlank()) {
            viewModel.handlePaymentCallbackQuery(q)
            onConsumePaymentCallbackQuery()
        }
    }

    uiState.pendingZibalCheckoutUrl?.let { checkoutUrl ->
        LaunchedEffect(checkoutUrl) {
            viewModel.consumeZibalCheckoutUrl()
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure {
                viewModel.onBazaarPurchaseFailed("مرورگر برای ادامه پرداخت باز نشد.")
            }
        }
    }

    uiState.errorMessage?.let { message ->
        LaunchedEffect(message) { snackbarHostState.showSnackbar(message) }
    }
    uiState.successMessage?.let { message ->
        LaunchedEffect(message) { snackbarHostState.showSnackbar(message) }
    }
    uiState.pendingConsumeToken?.let { token ->
        val consumeChannel = uiState.pendingConsumeChannel
        LaunchedEffect(token, consumeChannel) {
            if (consumeChannel == StoreChannel.Myket && myketClient != null) {
                myketClient.consumePurchase(token)
                viewModel.onPurchaseConsumed()
            } else if (bazaarPayment != null) {
                runCatching {
                    bazaarPayment.consumeProduct(token) {
                        consumeSucceed { viewModel.onPurchaseConsumed() }
                        consumeFailed { viewModel.onPurchaseConsumed() }
                    }
                }.onFailure { viewModel.onPurchaseConsumed() }
            } else {
                viewModel.onPurchaseConsumed()
            }
        }
    }

    val scrollState = rememberScrollState()
    val champagneGold = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)

    VistaSettingsGlassScaffold(
        title = "ویستا پریمیوم",
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        scrollableState = scrollState,
        bottomBar = if (selectedTab == 0) {
            { _, _ ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    val ctaBg = if (isDark) Color(0xFFFBBF24) else Color(0xFF111318)
                    val ctaFg = if (isDark) Color(0xFF1A1405) else Color.White
                    val disabledBg = if (isDark) Color(0xFF232730) else Color(0xFFE5E7EB)
                    val disabledFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
                    Button(
                        onClick = {
                            haptics.tap()
                            if (uiState.pendingStoreVerification != null) {
                                viewModel.retryBazaarVerification()
                            } else {
                                showPaymentConfirmation = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .vistaPressScale(0.98f),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaBg,
                            contentColor = ctaFg,
                            disabledContainerColor = disabledBg,
                            disabledContentColor = disabledFg,
                        ),
                        enabled = !uiState.isLoading && selectedPlan != null && !uiState.isRequestingPayment && !uiState.isVerifyingPayment,
                    ) {
                        if (uiState.isRequestingPayment || uiState.isVerifyingPayment) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ctaFg,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            val retryStoreTitle = if (uiState.pendingStoreVerification?.first == StoreChannel.Myket) {
                                "تایید مجدد خرید مایکت"
                            } else {
                                "تایید مجدد خرید بازار"
                            }
                            Text(
                                text = when {
                                    uiState.pendingStoreVerification != null -> retryStoreTitle
                                    uiState.isLoading -> "در حال دریافت پلن‌ها..."
                                    else -> selectedPlan?.let { "فعال‌سازی ${it.title} • ${it.price}" }
                                        ?: "کاتالوگ اشتراک در دسترس نیست"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                ),
                            )
                        }
                    }
                }
            }
        } else {
            null
        },
        modifier = modifier,
    ) { topContentPadding, bottomContentPadding, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = topContentPadding, bottom = bottomContentPadding),
        ) {
            // Spring-animated segmented pill tab switcher
            val tabs = listOf("اشتراک ویژه", "بسته‌های سکه")
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(screenColors.card)
                    .border(0.6.dp, screenColors.cardBorder, RoundedCornerShape(100.dp))
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / 2f
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * selectedTab.coerceIn(0, 1),
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = 0.85f,
                    ),
                    label = "pricing-tab-indicator",
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .height(36.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (isDark) Color(0xFF232834) else Color(0xFFF1F3F6),
                        ),
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "pricing-tab-color-$index",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .clickable {
                                    haptics.tap()
                                    selectedTab = index
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    // Obsidian & Champagne-Gold Hero
                    val heroBg = if (isDark) Color(0xFF13161F) else Color(0xFFFFFCF3)
                    val heroBorder = if (isDark) Color(0x3AFBBF24) else Color(0x36D97706)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = heroBg,
                        border = BorderStroke(0.8.dp, heroBorder),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val center = Offset(size.width / 2f, size.height * 0.35f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            champagneGold.copy(alpha = if (isDark) 0.16f else 0.10f),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = size.maxDimension * 0.55f,
                                    ),
                                    center = center,
                                    radius = size.maxDimension * 0.55f,
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(champagneGold.copy(alpha = if (isDark) 0.18f else 0.13f))
                                        .border(1.dp, champagneGold.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = null,
                                        tint = champagneGold,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "ویستا پریمیوم",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 21.sp,
                                    ),
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = "تجربه‌ای فراتر از استاندارد با نشان طلایی و Vista AI",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                    ),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Restrained Vista AI inclusion card (palette-consistent)
                    VistaSettingsGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val aiAccent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(aiAccent.copy(alpha = if (isDark) 0.16f else 0.10f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = VistaIcons.VistaAi,
                                    contentDescription = null,
                                    tint = aiAccent,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "همراه با اشتراک برنزی Vista AI",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "دسترسی در ai.cafevista.ir، خلاصه نظرات، تحلیل پست و منشن \u2066@vista\u2069 بدون هزینه اضافه.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                    ),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    VistaSettingsSection(title = "انتخاب پلن اشتراک")

                    if (uiState.isLoading) {
                        Text(
                            text = "در حال دریافت کاتالوگ اشتراک…",
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    } else if (uiState.errorMessage != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp,
                            )
                            TextButton(
                                onClick = viewModel::refresh,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                            ) {
                                Text("تلاش دوباره")
                            }
                        }
                    }

                    if (plans.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            plans.forEachIndexed { index, plan ->
                                val isSelected = selectedPlanIndex == index
                                val borderWidth by animateDpAsState(
                                    targetValue = if (isSelected) 1.5.dp else 0.6.dp,
                                    label = "plan-border-$index",
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .vistaPressScale(0.96f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            haptics.tap()
                                            selectedPlanIndex = index
                                        },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) {
                                        if (isDark) Color(0xFF1D1A12) else Color(0xFFFFFBF0)
                                    } else {
                                        screenColors.card
                                    },
                                    border = BorderStroke(
                                        borderWidth,
                                        if (isSelected) champagneGold else screenColors.cardBorder,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        if (plan.badge != null) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(bottom = 6.dp)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(champagneGold.copy(alpha = if (isDark) 0.18f else 0.14f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = plan.badge,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = champagneGold,
                                                )
                                            }
                                        }

                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            ),
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        if (plan.originalPrice != null) {
                                            Text(
                                                text = plan.originalPrice,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textDecoration = TextDecoration.LineThrough,
                                                ),
                                                textAlign = TextAlign.Center,
                                            )
                                        }

                                        Text(
                                            text = plan.price,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = if (isSelected) champagneGold else MaterialTheme.colorScheme.onBackground,
                                            ),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    VistaSettingsSection(title = "ویژگی‌های حساب پریمیوم")

                    VistaSettingsGroup {
                        displayedFeatures.forEachIndexed { index, feature ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(champagneGold.copy(alpha = if (isDark) 0.14f else 0.10f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = feature.icon,
                                        contentDescription = null,
                                        tint = champagneGold,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.width(13.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = feature.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        ),
                                    )
                                    if (feature.subtitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = feature.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                            ),
                                        )
                                    }
                                }
                            }
                            if (index < displayedFeatures.size - 1) {
                                VistaSettingsDivider()
                            }
                        }
                    }
                }

                1 -> {
                    val coinAccent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = if (isDark) Color(0xFF121822) else Color(0xFFF0F9FF),
                        border = BorderStroke(0.8.dp, coinAccent.copy(alpha = if (isDark) 0.30f else 0.24f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VistaCoinIcon(size = 60.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "بسته‌های سکه ویستا",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 20.sp,
                                ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "برای حمایت از سازندگان، هدایای ویژه و قابلیت‌های اختصاصی",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.5.sp,
                                ),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (uiState.pendingStoreVerification != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val retryCoinsText = if (uiState.pendingStoreVerification?.first == StoreChannel.Myket) {
                            "تایید مجدد خرید سکه از مایکت"
                        } else {
                            "تایید مجدد خرید سکه از بازار"
                        }
                        Button(
                            onClick = { viewModel.retryBazaarVerification() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .height(46.dp)
                                .vistaPressScale(0.98f),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = champagneGold),
                            enabled = !uiState.isVerifyingPayment,
                        ) {
                            Text(
                                text = retryCoinsText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF1A1405) else Color.White,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    VistaSettingsSection(title = "بسته‌های قابل خرید")

                    if (uiState.isLoading) {
                        Text(
                            text = "در حال دریافت بسته‌های سکه…",
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    } else if (uiState.errorMessage != null && uiState.coinPackages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp,
                            )
                            TextButton(
                                onClick = viewModel::refresh,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                            ) {
                                Text("تلاش دوباره")
                            }
                        }
                    }

                    VistaSettingsGroup {
                        uiState.coinPackages.forEachIndexed { index, pkg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VistaCoinIcon(size = 42.dp)
                                Spacer(modifier = Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "%,d سکه".format(pkg.coins),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.5.sp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            ),
                                        )
                                        if (pkg.bonus > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            val bonusColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(bonusColor.copy(alpha = if (isDark) 0.16f else 0.12f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = "+%,d هدیه".format(pkg.bonus),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = bonusColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "%,d تومان".format(pkg.priceToman),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                }
                                Button(
                                    onClick = {
                                        haptics.tap()
                                        launchCheckout(pkg.id, isSubscription = false)
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111318),
                                        contentColor = if (isDark) Color(0xFF0E1115) else Color.White,
                                    ),
                                    modifier = Modifier.vistaPressScale(0.95f),
                                    enabled = !uiState.isRequestingPayment && !uiState.isVerifyingPayment,
                                ) {
                                    Text(
                                        text = "خرید",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                            if (index < uiState.coinPackages.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = screenColors.divider,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPaymentConfirmation && selectedPlan != null) {
        val (dialogTitle, dialogBody, confirmLabel) = when (activeGateway) {
            "myket" -> Triple(
                "خرید از طریق مایکت",
                "برای فعال‌سازی اشتراک ${selectedPlan.title} (${selectedPlan.price}) به درگاه پرداخت درون‌برنامه‌ای مایکت منتقل می‌شوید.",
                "پرداخت با مایکت",
            )
            "zibal" -> Triple(
                "پرداخت امن آنلاین",
                "برای فعال‌سازی اشتراک ${selectedPlan.title} (${selectedPlan.price}) به درگاه پرداخت امن بانکی منتقل می‌شوید.",
                "پرداخت آنلاین",
            )
            else -> Triple(
                "خرید از طریق کافه‌بازار",
                "برای فعال‌سازی اشتراک ${selectedPlan.title} (${selectedPlan.price}) به درگاه پرداخت درون‌برنامه‌ای کافه‌بازار منتقل می‌شوید.",
                "پرداخت با بازار",
            )
        }
        AlertDialog(
            onDismissRequest = { showPaymentConfirmation = false },
            containerColor = screenColors.card,
            shape = RoundedCornerShape(20.dp),
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
            text = { Text(dialogBody, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showPaymentConfirmation = false
                    launchCheckout(selectedPlan.id, isSubscription = true)
                }) { Text(confirmLabel, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentConfirmation = false }) { Text("انصراف") }
            },
        )
    }
}
