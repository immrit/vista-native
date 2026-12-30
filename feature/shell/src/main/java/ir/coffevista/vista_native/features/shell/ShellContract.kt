package ir.coffevista.vista_native.features.shell

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Serializable
@Keep
enum class ShellTab(val labelFa: String, val glyph: String) {
    Feed("خانه", "⌂"),
    Search("جستجو", "⌕"),
    Ai("ویستا AI", "✦"),
    Services("خدمات", "◇"),
    Chat("گفت‌وگو", "◌"),
    Profile("نمایه", "◎"),
}

data class ShellNavigationSlotOverride(
    val key: String,
    val label: String = "",
    val visible: Boolean = true,
    val sortOrder: Int = 0,
    val badgeText: String = "",
    val icon: String = "",
    val route: String = "",
)

@Serializable
@Keep
enum class ShellDeferredKind { FEED, POST, PROFILE, GROUP, CHAT, GAME, NOTIFICATIONS, NEARBY }

data class ShellDeepLinkRequest(
    val deliveryId: Long,
    val kind: ShellDeferredKind,
    val reference: String,
    val secondaryReference: String? = null,
)

fun ShellDeferredKind.targetTab(): ShellTab = when (this) {
    ShellDeferredKind.FEED, ShellDeferredKind.POST, ShellDeferredKind.GROUP, ShellDeferredKind.NOTIFICATIONS -> ShellTab.Feed
    ShellDeferredKind.PROFILE -> ShellTab.Profile
    ShellDeferredKind.CHAT -> ShellTab.Chat
    ShellDeferredKind.GAME, ShellDeferredKind.NEARBY -> ShellTab.Services
}

fun shellBackAction(
    selectedTab: ShellTab,
    nested: Boolean,
): ShellBackAction = when {
    nested -> ShellBackAction.PopNested
    selectedTab != ShellTab.Feed -> ShellBackAction.SelectFeed
    else -> ShellBackAction.RequestExit
}

enum class ShellBackAction { PopNested, SelectFeed, RequestExit }

enum class ShellUpdateStage {
    Available,
    Downloading,
    Verifying,
    ReadyToInstall,
    Error,
}

data class ShellUpdateBarState(
    val versionCode: Int,
    val versionName: String,
    val fileSizeBytes: Long = 0L,
    val releaseNotes: String = "",
    val isMandatory: Boolean = false,
    val stage: ShellUpdateStage = ShellUpdateStage.Available,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
)
