package ir.coffevista.vista_native.navigation

import ir.coffevista.vista_native.core.common.EpochClock
import ir.coffevista.vista_native.core.model.navigation.VistaGameUrlHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class PendingDestination(
    val kind: DeferredFeatureKind,
    val reference: String,
    val secondaryReference: String? = null,
) {
    val deliveryKey: String
        get() = "${kind.name}:$reference:${secondaryReference.orEmpty()}"
}

sealed interface DeepLinkParseResult {
    data class Supported(val destination: PendingDestination) : DeepLinkParseResult
    data class Rejected(val reason: DeepLinkFailureReason) : DeepLinkParseResult
}

object DeepLinkParser {
    fun parse(rawUri: String): DeepLinkParseResult {
        val uri = runCatching { URI(rawUri) }.getOrNull()
            ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
        if (uri.userInfo != null || uri.port != -1 || uri.fragment != null) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        if (uri.scheme?.lowercase() == HTTPS_SCHEME) {
            return parseVistaWebLink(uri)
        }
        if (uri.scheme?.lowercase() != SCHEME) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        val host = uri.host?.lowercase()
        val segments = uri.path.orEmpty()
            .split('/')
            .filter(String::isNotBlank)
        if (host in setOf("game", "duel")) {
            val gameTargetPath = VistaGameUrlHelper.parseGameTargetPath(rawUri)
                ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.GAME,
                    reference = gameTargetPath,
                ),
            )
        }
        if (host == "payment" && segments == listOf("callback")) {
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.PROFILE,
                    reference = "payment_callback",
                    secondaryReference = sanitizePaymentCallbackQuery(uri.rawQuery),
                ),
            )
        }
        if (host == "payment" && segments == listOf("coins")) {
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.PROFILE,
                    reference = "payment_coins",
                ),
            )
        }
        if (host == "appeal") {
            val postId = segments.singleOrNull()?.takeIf(REFERENCE_PATTERN::matches)
                ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.POST,
                    reference = postId,
                    secondaryReference = "appeal",
                ),
            )
        }
        if (host == "notifications") {
            if (segments.isNotEmpty()) {
                return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
            }
            val tab = when (uri.rawQuery?.trim()) {
                null, "" -> "all"
                "tab=suggestions" -> "suggestions"
                else -> return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
            }
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.NOTIFICATIONS,
                    reference = tab,
                ),
            )
        }
        if (host == "nearby") {
            if (uri.rawQuery != null) {
                return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
            }
            val section = when (segments.size) {
                0 -> "explore"
                1 -> when (segments.single().lowercase()) {
                    "likes" -> "likes"
                    "matches" -> "matches"
                    else -> return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
                }
                else -> return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
            }
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.NEARBY,
                    reference = section,
                ),
            )
        }
        val kind = when (host) {
            "post" -> DeferredFeatureKind.POST
            "profile" -> DeferredFeatureKind.PROFILE
            "group" -> DeferredFeatureKind.GROUP
            "chat" -> DeferredFeatureKind.CHAT
            else -> return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        val allowedPattern = if (kind == DeferredFeatureKind.PROFILE) {
            USERNAME_REFERENCE_PATTERN
        } else {
            REFERENCE_PATTERN
        }
        if (segments.size != 1 || !allowedPattern.matches(segments.single())) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
        }
        val secondaryReference = when {
            uri.rawQuery == null -> null
            kind == DeferredFeatureKind.POST && uri.rawQuery in setOf("appeal=1", "appeal=true") -> "appeal"
            kind != DeferredFeatureKind.CHAT ->
                return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
            else -> parseChatMessageReference(uri.rawQuery)
                ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
        }
        return DeepLinkParseResult.Supported(
            PendingDestination(
                kind = kind,
                reference = segments.single(),
                secondaryReference = secondaryReference,
            ),
        )
    }

    private fun parseVistaWebLink(uri: URI): DeepLinkParseResult {
        if (uri.host?.lowercase() !in VISTA_WEB_HOSTS) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        val segments = uri.path.orEmpty()
            .split('/')
            .filter(String::isNotBlank)
        if (segments.size == 2 && segments[0].equals("payment", ignoreCase = true) && segments[1].equals("callback", ignoreCase = true)) {
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.PROFILE,
                    reference = "payment_callback",
                    secondaryReference = sanitizePaymentCallbackQuery(uri.rawQuery),
                ),
            )
        }
        val firstSegment = segments.firstOrNull()?.lowercase()
        if (firstSegment == "game") {
            val gameTargetPath = VistaGameUrlHelper.parseGameTargetPath(uri.toString())
                ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.GAME,
                    reference = gameTargetPath,
                ),
            )
        }
        if (!hasOnlyAllowedTrackingParams(uri.rawQuery)) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        if (segments.size == 1 && firstSegment == "feed") {
            return DeepLinkParseResult.Supported(
                PendingDestination(
                    kind = DeferredFeatureKind.FEED,
                    reference = "feed",
                ),
            )
        }
        val kind = when (firstSegment) {
            "post" -> DeferredFeatureKind.POST
            "profile", "u" -> DeferredFeatureKind.PROFILE
            "group", "join" -> DeferredFeatureKind.GROUP
            else -> return DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED)
        }
        val allowedPattern = if (kind == DeferredFeatureKind.PROFILE) {
            USERNAME_REFERENCE_PATTERN
        } else {
            REFERENCE_PATTERN
        }
        val reference = segments.getOrNull(1)
            ?.takeIf(allowedPattern::matches)
            ?: return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
        if (segments.size != 2) {
            return DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT)
        }
        val secondaryReference = if (firstSegment == "join") "invite_code" else null
        return DeepLinkParseResult.Supported(
            PendingDestination(
                kind = kind,
                reference = reference,
                secondaryReference = secondaryReference,
            ),
        )
    }

    private fun parseChatMessageReference(rawQuery: String): String? {
        val pairs = rawQuery.split('&')
        if (pairs.size != 1) return null
        val parts = pairs.single().split('=', limit = 2)
        if (parts.size != 2 || parts[0] !in setOf("messageId", "message_id")) return null
        return parts[1].takeIf(REFERENCE_PATTERN::matches)
    }

    private fun hasOnlyAllowedTrackingParams(rawQuery: String?): Boolean {
        if (rawQuery.isNullOrBlank()) return true
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val key = pair.substringBefore('=')
            if (key.isEmpty() || key.lowercase() !in ALLOWED_TRACKING_PARAMS) {
                return false
            }
        }
        return true
    }

    private fun sanitizePaymentCallbackQuery(rawQuery: String?): String? {
        if (rawQuery.isNullOrBlank()) return null
        val allowed = mutableListOf<String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val key = pair.substring(0, idx)
            val value = pair.substring(idx + 1)
            if (key in ALLOWED_PAYMENT_CALLBACK_PARAMS && SAFE_PAYMENT_VALUE_PATTERN.matches(value)) {
                allowed += "$key=$value"
            }
        }
        return allowed.takeIf { it.isNotEmpty() }?.joinToString("&")
    }

    private val REFERENCE_PATTERN = Regex("[A-Za-z0-9_-]{1,128}")
    private val USERNAME_REFERENCE_PATTERN = Regex("[A-Za-z0-9_.-]{1,128}")
    private val SAFE_PAYMENT_VALUE_PATTERN = Regex("[A-Za-z0-9_-]{1,64}")
    private val ALLOWED_TRACKING_PARAMS = setOf(
        "utm_source",
        "utm_medium",
        "utm_campaign",
        "utm_term",
        "utm_content",
        "ref",
        "source",
        "share",
    )
    private val ALLOWED_PAYMENT_CALLBACK_PARAMS = setOf(
        "trackId",
        "success",
        "status",
        "orderId",
    )
    private const val SCHEME = "vista"
    private const val HTTPS_SCHEME = "https"
    private val VISTA_WEB_HOSTS = setOf(
        "cafevista.ir",
        "www.cafevista.ir",
        "coffevista.ir",
        "www.coffevista.ir",
        "vista.me",
    )
}

sealed interface DeepLinkDeliveryState {
    data object Idle : DeepLinkDeliveryState

    data class PendingSession(
        val id: Long,
        val destination: PendingDestination,
    ) : DeepLinkDeliveryState

    data class PendingFailure(
        val id: Long,
        val reason: DeepLinkFailureReason,
        val deliveryKey: String,
    ) : DeepLinkDeliveryState

    data class PendingAuthentication(
        val id: Long,
        val destination: PendingDestination,
    ) : DeepLinkDeliveryState

    data class Ready(
        val id: Long,
        val destination: PendingDestination,
    ) : DeepLinkDeliveryState

    data class Failure(
        val id: Long,
        val reason: DeepLinkFailureReason,
        val deliveryKey: String,
    ) : DeepLinkDeliveryState
}

@Singleton
class DeepLinkCoordinator @Inject constructor(
    private val clock: EpochClock,
) {
    private val mutableState = MutableStateFlow<DeepLinkDeliveryState>(
        DeepLinkDeliveryState.Idle,
    )
    val state: StateFlow<DeepLinkDeliveryState> = mutableState.asStateFlow()

    private var nextDeliveryId = 1L
    private var lastConsumedKey: String? = null
    private var lastConsumedAtEpochSeconds = Long.MIN_VALUE
    private var sessionResolved = false

    @Synchronized
    fun submit(
        rawUri: String?,
        authenticated: Boolean,
    ) {
        if (rawUri.isNullOrBlank()) return
        when (val parsed = DeepLinkParser.parse(rawUri)) {
            is DeepLinkParseResult.Rejected -> {
                val key = failureKey(parsed.reason, rawUri)
                if (isDuplicate(key)) return
                val id = nextDeliveryId++
                mutableState.value = if (sessionResolved) {
                    DeepLinkDeliveryState.Failure(
                        id = id,
                        reason = parsed.reason,
                        deliveryKey = key,
                    )
                } else {
                    DeepLinkDeliveryState.PendingFailure(
                        id = id,
                        reason = parsed.reason,
                        deliveryKey = key,
                    )
                }
            }
            is DeepLinkParseResult.Supported -> {
                val destination = parsed.destination
                if (isDuplicate(destination.deliveryKey)) return
                val id = nextDeliveryId++
                mutableState.value = if (!sessionResolved) {
                    DeepLinkDeliveryState.PendingSession(
                        id = id,
                        destination = destination,
                    )
                } else if (authenticated) {
                    DeepLinkDeliveryState.Ready(id, destination)
                } else {
                    DeepLinkDeliveryState.PendingAuthentication(id, destination)
                }
            }
        }
    }

    @Synchronized
    fun onSessionResolved(authenticated: Boolean) {
        sessionResolved = true
        mutableState.value = when (val pending = mutableState.value) {
            is DeepLinkDeliveryState.PendingSession -> {
                if (authenticated) {
                    DeepLinkDeliveryState.Ready(pending.id, pending.destination)
                } else {
                    DeepLinkDeliveryState.PendingAuthentication(pending.id, pending.destination)
                }
            }
            is DeepLinkDeliveryState.PendingFailure -> {
                DeepLinkDeliveryState.Failure(
                    id = pending.id,
                    reason = pending.reason,
                    deliveryKey = pending.deliveryKey,
                )
            }
            else -> pending
        }
    }

    @Synchronized
    fun onAuthenticationChanged(authenticated: Boolean) {
        sessionResolved = true
        val pending = mutableState.value as? DeepLinkDeliveryState.PendingAuthentication
            ?: return
        if (authenticated) {
            mutableState.value = DeepLinkDeliveryState.Ready(
                id = pending.id,
                destination = pending.destination,
            )
        }
    }

    @Synchronized
    fun consume(id: Long) {
        val current = mutableState.value
        val key = when {
            current is DeepLinkDeliveryState.Ready && current.id == id ->
                current.destination.deliveryKey
            current is DeepLinkDeliveryState.Failure && current.id == id ->
                current.deliveryKey
            else -> return
        }
        lastConsumedKey = key
        lastConsumedAtEpochSeconds = clock.nowEpochSeconds()
        mutableState.value = DeepLinkDeliveryState.Idle
    }

    @androidx.annotation.VisibleForTesting
    @Synchronized
    fun resetForTesting() {
        mutableState.value = DeepLinkDeliveryState.Idle
        lastConsumedKey = null
        lastConsumedAtEpochSeconds = Long.MIN_VALUE
        sessionResolved = false
    }

    private fun isDuplicate(key: String): Boolean {
        val currentKey = when (val current = mutableState.value) {
            is DeepLinkDeliveryState.PendingSession -> current.destination.deliveryKey
            is DeepLinkDeliveryState.PendingFailure -> current.deliveryKey
            is DeepLinkDeliveryState.PendingAuthentication -> current.destination.deliveryKey
            is DeepLinkDeliveryState.Ready -> current.destination.deliveryKey
            is DeepLinkDeliveryState.Failure -> current.deliveryKey
            DeepLinkDeliveryState.Idle -> null
        }
        if (currentKey == key) return true
        return lastConsumedKey == key &&
            clock.nowEpochSeconds() - lastConsumedAtEpochSeconds <= DUPLICATE_WINDOW_SECONDS
    }

    private fun failureKey(
        reason: DeepLinkFailureReason,
        rawUri: String,
    ): String {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(rawUri.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xFF) }
        return "failure:${reason.name}:$hash"
    }

    private companion object {
        const val DUPLICATE_WINDOW_SECONDS = 2
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface DeepLinkCoordinatorTestEntryPoint {
    fun deepLinkCoordinator(): DeepLinkCoordinator
}
