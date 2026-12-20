package ir.coffevista.vista_native.features.services.ui.ai

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.features.services.data.ServicesRepository
import ir.coffevista.vista_native.features.services.data.ai.VISTA_AI_HOST
import ir.coffevista.vista_native.features.services.data.ai.VISTA_AI_UPGRADE_URL
import ir.coffevista.vista_native.features.services.data.ai.VistaAiMessage
import ir.coffevista.vista_native.features.services.data.ai.VistaAiSseParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI

/**
 * Coordinates Vista AI session cleanup on sign-out/account switch.
 * Preserved under its original name so AppNavGraph requires zero changes.
 */
object VistaAiWebViewRegistry {
    @Volatile
    private var sessionCleaner: ((String?) -> Unit)? = null

    fun registerSessionCleaner(cleaner: (String?) -> Unit) {
        sessionCleaner = cleaner
    }

    fun clearForUser(userId: String? = null) {
        runCatching { sessionCleaner?.invoke(userId) }
    }
}

private val StarterPrompts = listOf(
    "یک ایده کوتاه برای پست امروز",
    "این متن رو حرفه‌ای‌تر بازنویسی کن",
    "برنامه‌ریزی کارهای فردام رو بچین",
    "یک مفهوم علمی رو ساده توضیح بده",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VistaAiScreen(
    userId: String,
    @Suppress("UNUSED_PARAMETER") repository: ServicesRepository,
    routeOverride: String? = null,
    onOpenWebFallback: (url: String, title: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    // Non-chat shared/external links still fall back cleanly to web viewer
    val externalFallbackUrl = remember(routeOverride) { resolveExternalFallbackUrl(routeOverride) }
    LaunchedEffect(externalFallbackUrl) {
        if (externalFallbackUrl != null) {
            onOpenWebFallback(externalFallbackUrl, "ویستا AI")
        }
    }

    val viewModel: VistaAiViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val density = LocalDensity.current
    val clipboard = LocalClipboardManager.current
    val haptics = rememberVistaHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val bg = MaterialTheme.colorScheme.background
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var draft by rememberSaveable(userId) { mutableStateOf("") }
    var showModelSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val isImeVisible = imeBottomPx > navBottomPx
    val bottomIslandClearance = if (isImeVisible) 0.dp else 74.dp

    LaunchedEffect(userId) {
        viewModel.ensureInitialized(userId)
    }

    LaunchedEffect(copiedMessageId) {
        if (copiedMessageId != null) {
            delay(1600)
            copiedMessageId = null
        }
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content?.length) {
        if (state.messages.isNotEmpty()) {
            val lastIdx = state.messages.lastIndex
            runCatching { listState.scrollToItem(lastIdx) }
        }
    }

    val openExternalBrowser: (String) -> Unit = { url ->
        runCatching {
            val uri = Uri.parse(url)
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val attachmentInfo = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
                    var name = "file"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) name = cursor.getString(idx).orEmpty().ifBlank { "file" }
                            }
                        }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching null
                    if (bytes.size > 6 * 1024 * 1024) return@runCatching null
                    Triple(name, mime, bytes)
                }.getOrNull()
            }
            if (attachmentInfo != null) {
                viewModel.attachFile(attachmentInfo.first, attachmentInfo.second, attachmentInfo.third)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(bg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = bottomIslandClearance)
                .imePadding(),
        ) {
            // Minimal native top bar (52dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        showHistorySheet = true
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "تاریخچه گفتگوها",
                        tint = inkPrimary,
                        modifier = Modifier.size(23.dp),
                    )
                }

                // Quiet tonal Model Picker pill
                Surface(
                    onClick = {
                        haptics.tap()
                        if (state.models.isNotEmpty()) showModelSheet = true
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = tonalSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.selectedModel?.label?.ifBlank { "ویستا AI" } ?: "ویستا AI",
                            fontFamily = VistaFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 170.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "انتخاب مدل",
                            tint = inkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        viewModel.startNewChat()
                        draft = ""
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "گفتگوی جدید",
                        tint = inkPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = hairline)

            // Main body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.isLoading && state.models.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.dp,
                                color = inkPrimary,
                            )
                        }
                    }

                    state.error != null && state.models.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = VistaIcons.VistaAi,
                                contentDescription = null,
                                tint = inkSecondary,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = state.error.orEmpty(),
                                fontFamily = VistaFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 23.sp,
                                textAlign = TextAlign.Center,
                                color = inkSecondary,
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    haptics.tap()
                                    viewModel.retryBootstrap()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Text(
                                    text = "تلاش مجدد",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    state.isLoadingConversation -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = inkPrimary,
                            )
                        }
                    }

                    state.messages.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = VistaIcons.VistaAi,
                                contentDescription = null,
                                tint = inkPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "چطور می‌تونم کمکت کنم؟",
                                fontFamily = VistaFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary,
                            )
                            Spacer(Modifier.height(22.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StarterPrompts.forEach { prompt ->
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            viewModel.sendMessage(prompt)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = tonalSurface,
                                    ) {
                                        Text(
                                            text = prompt,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = inkPrimary.copy(alpha = 0.88f),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            items(state.messages, key = { it.id }) { msg ->
                                if (msg.role == "user") {
                                    UserMessageBubble(text = msg.content)
                                } else {
                                    val isLastAsst = state.messages.lastOrNull { it.role == "assistant" }?.id == msg.id
                                    AssistantMessageRow(
                                        message = msg,
                                        isCopied = copiedMessageId == msg.id,
                                        canRegenerate = isLastAsst && !state.isStreaming,
                                        onCopy = {
                                            haptics.confirm()
                                            clipboard.setText(AnnotatedString(msg.content))
                                            copiedMessageId = msg.id
                                        },
                                        onFeedback = { rating ->
                                            haptics.tap()
                                            viewModel.sendFeedback(msg.id, rating)
                                        },
                                        onRegenerate = {
                                            haptics.tap()
                                            viewModel.regenerateLast()
                                        },
                                        onOpenSource = openExternalBrowser,
                                        onOpenUpgradeSite = {
                                            haptics.confirm()
                                            viewModel.openPlanInfoSheet()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle inline quota notice above composer when exceeded
            if (state.isQuotaExceeded) {
                Surface(
                    onClick = {
                        haptics.tap()
                        viewModel.openPlanInfoSheet()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "سهمیه فعلی به پایان رسید • ارتقا در $VISTA_AI_HOST",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = inkPrimary,
                        )
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            tint = inkSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Pending attachment / error line
            state.pendingAttachment?.let { att ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tonalSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = inkSecondary, modifier = Modifier.size(15.dp))
                        Text(
                            text = att.filename.ifBlank { "پیوست" },
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "حذف پیوست",
                            tint = inkSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { viewModel.clearAttachment() },
                        )
                    }
                }
            }
            state.attachmentError?.let { attErr ->
                Text(
                    text = attErr,
                    fontFamily = VistaFontFamily,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                )
            }

            // Clean monochrome bottom composer
            val canSend = draft.trim().isNotEmpty() && !state.isStreaming && !state.isUploadingAttachment
            val submitAction = {
                val msg = draft.trim()
                if (msg.isNotEmpty() && !state.isStreaming) {
                    haptics.confirm()
                    draft = ""
                    viewModel.sendMessage(msg)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(tonalSurface)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        filePickerLauncher.launch(arrayOf("image/*", "application/pdf", "text/*"))
                    },
                    enabled = !state.isUploadingAttachment && !state.isStreaming,
                    modifier = Modifier.size(36.dp),
                ) {
                    if (state.isUploadingAttachment) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 1.8.dp, color = inkPrimary)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "پیوست فایل",
                            tint = inkSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        viewModel.toggleWebSearch()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "جستجوی وب",
                        tint = if (state.useWebSearch) inkPrimary else inkSecondary.copy(alpha = 0.45f),
                        modifier = Modifier.size(19.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = "پیامی به ویستا AI بنویس…",
                            fontFamily = VistaFontFamily,
                            fontSize = 14.sp,
                            color = inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 12000) draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(
                            fontFamily = VistaFontFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            color = inkPrimary,
                            textDirection = TextDirection.Content,
                        ),
                        cursorBrush = SolidColor(inkPrimary),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitAction() }),
                    )
                }

                Spacer(Modifier.width(4.dp))
                Surface(
                    onClick = {
                        if (state.isStreaming) {
                            haptics.tap()
                            viewModel.stopStreaming()
                        } else if (canSend) {
                            submitAction()
                        }
                    },
                    enabled = state.isStreaming || canSend,
                    shape = CircleShape,
                    color = when {
                        state.isStreaming || canSend -> MaterialTheme.colorScheme.primary
                        else -> inkPrimary.copy(alpha = 0.10f)
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isStreaming) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (state.isStreaming) "توقف" else "ارسال",
                            tint = if (state.isStreaming || canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                inkSecondary.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }

    if (showModelSheet) {
        VistaAiModelPickerSheet(
            models = state.models,
            selectedModelId = state.selectedModelId,
            onSelectModel = viewModel::selectModel,
            onDismiss = { showModelSheet = false },
        )
    }

    if (showHistorySheet) {
        VistaAiHistorySheet(
            conversations = state.conversations,
            activeConversationId = state.activeConversationId,
            planStatus = state.planStatus,
            usage = state.usage,
            onNewChat = {
                viewModel.startNewChat()
                draft = ""
            },
            onSelectConversation = viewModel::openConversation,
            onDeleteConversation = viewModel::deleteConversation,
            onOpenPlanSheet = viewModel::openPlanInfoSheet,
            onDismiss = { showHistorySheet = false },
        )
    }

    state.limitNotice?.let { notice ->
        VistaAiLimitBottomSheet(
            notice = notice,
            planStatus = state.planStatus,
            usage = state.usage,
            onOpenWebsite = { url ->
                openExternalBrowser(url.ifBlank { VISTA_AI_UPGRADE_URL })
                viewModel.dismissLimitNotice()
            },
            onDismiss = viewModel::dismissLimitNotice,
        )
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Text(
                text = text,
                fontFamily = VistaFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AssistantMessageRow(
    message: VistaAiMessage,
    isCopied: Boolean,
    canRegenerate: Boolean,
    onCopy: () -> Unit,
    onFeedback: (String) -> Unit,
    onRegenerate: () -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenUpgradeSite: () -> Unit,
) {
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            message.isStreaming && message.content.isEmpty() -> {
                val pulse by rememberInfiniteTransition(label = "aiPulse").animateFloat(
                    initialValue = 0.45f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                    label = "alpha",
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = VistaIcons.VistaAi,
                        contentDescription = null,
                        tint = inkSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer(alpha = pulse),
                    )
                    Text(
                        text = message.statusLabel.ifBlank { "در حال پاسخ…" },
                        fontFamily = VistaFontFamily,
                        fontSize = 13.sp,
                        color = inkSecondary,
                    )
                }
            }

            message.isError -> {
                Text(
                    text = message.content,
                    fontFamily = VistaFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.error,
                )
                if (VistaAiSseParser.isQuotaOrUpgradeError(message.errorCode, null, message.content)) {
                    Button(
                        onClick = onOpenUpgradeSite,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ارتقا در سایت $VISTA_AI_HOST",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            else -> {
                VistaAiMarkdownText(markdown = message.content)

                if (message.sources.isNotEmpty() && !message.isStreaming) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(message.sources, key = { it.url }) { src ->
                            Surface(
                                onClick = { onOpenSource(src.url) },
                                shape = RoundedCornerShape(999.dp),
                                color = tonalSurface,
                            ) {
                                Text(
                                    text = src.title.take(36),
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    color = inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                if (!message.isStreaming && message.content.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "کپی",
                                tint = inkSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (!message.id.startsWith("local-")) {
                            IconButton(onClick = { onFeedback("up") }, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.ThumbUp,
                                    contentDescription = "مفید بود",
                                    tint = if (message.feedback == "up") inkPrimary else inkSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            IconButton(onClick = { onFeedback("down") }, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.ThumbDown,
                                    contentDescription = "مفید نبود",
                                    tint = if (message.feedback == "down") inkPrimary else inkSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        if (canRegenerate) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "تولید مجدد",
                                    tint = inkSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveExternalFallbackUrl(routeOverride: String?): String? {
    val raw = routeOverride?.trim().orEmpty()
    if (raw.isBlank() || raw.equals("vista://ai", ignoreCase = true)) return null
    val parsed = runCatching { URI(raw) }.getOrNull() ?: return null
    val host = parsed.host?.lowercase().orEmpty()
    val path = parsed.path.orEmpty()
    return when {
        host.isNotBlank() && host != VISTA_AI_HOST && parsed.scheme in listOf("http", "https") -> raw
        host == VISTA_AI_HOST && path.startsWith("/share/") -> raw
        else -> null
    }
}
