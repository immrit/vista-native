package ir.coffevista.vista_native.navigation

import ir.coffevista.vista_native.core.common.EpochClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkContractTest {
    @Test
    fun canonicalContractsParseToTypedPendingDestinations() {
        val cases = mapOf(
            "vista://post/post_42" to DeferredFeatureKind.POST,
            "vista://profile/user-42" to DeferredFeatureKind.PROFILE,
            "vista://group/invite_42" to DeferredFeatureKind.GROUP,
            "vista://chat/conversation-42" to DeferredFeatureKind.CHAT,
            "vista://game" to DeferredFeatureKind.GAME,
            "vista://duel/11111111-1111-4111-8111-111111111111" to DeferredFeatureKind.GAME,
            "vista://notifications" to DeferredFeatureKind.NOTIFICATIONS,
            "vista://notifications?tab=suggestions" to DeferredFeatureKind.NOTIFICATIONS,
            "vista://nearby" to DeferredFeatureKind.NEARBY,
            "vista://nearby/likes" to DeferredFeatureKind.NEARBY,
            "vista://nearby/matches" to DeferredFeatureKind.NEARBY,
            "https://cafevista.ir/post/post_42" to DeferredFeatureKind.POST,
            "https://vista.me/profile/user-42" to DeferredFeatureKind.PROFILE,
            "https://www.cafevista.ir/group/invite_42" to DeferredFeatureKind.GROUP,
            "https://cafevista.ir/feed" to DeferredFeatureKind.FEED,
            "https://cafevista.ir/feed?utm_source=ig&ref=bio" to DeferredFeatureKind.FEED,
            "https://cafevista.ir/post/post_42?utm_medium=social&share=copy" to DeferredFeatureKind.POST,
            "https://cafevista.ir/profile/user-42?utm_campaign=launch&source=app" to DeferredFeatureKind.PROFILE,
            "https://cafevista.ir/game/duel/create?code=11111111-1111-4111-8111-111111111111" to DeferredFeatureKind.GAME,
            "https://www.cafevista.ir/game/match/11111111-1111-4111-8111-111111111111" to DeferredFeatureKind.GAME,
        )

        cases.forEach { (uri, expectedKind) ->
            val parsed = DeepLinkParser.parse(uri) as DeepLinkParseResult.Supported
            assertEquals(expectedKind, parsed.destination.kind)
        }

        val duelParsed = DeepLinkParser.parse(
            "https://cafevista.ir/game/duel/create?code=11111111-1111-4111-8111-111111111111",
        ) as DeepLinkParseResult.Supported
        assertEquals(
            "/game/duel/create?code=11111111-1111-4111-8111-111111111111",
            duelParsed.destination.reference,
        )
    }

    @Test
    fun invalidAndUnsupportedUrisHaveControlledFailureReasons() {
        val invalid = listOf(
            "vista://post",
            "vista://chat/",
            "vista://profile/a/b",
            "vista://group/unsafe%2Fvalue",
            "https://cafevista.ir/game/sso?ticket=abc",
            "vista://duel/not-a-uuid",
            "vista://notifications/extra",
            "vista://nearby/unknown",
        )
        invalid.forEach { uri ->
            assertEquals(
                DeepLinkParseResult.Rejected(DeepLinkFailureReason.INVALID_ARGUMENT),
                DeepLinkParser.parse(uri),
            )
        }

        val unsupported = listOf(
            "vista://chat-detail/42",
            "javascript://post/42",
            "vista://post/42?token=secret",
            "vista://unknown/42",
            "https://cafevista.ir/post/42?token=secret",
            "https://cafevista.ir/feed?unexpected=1",
            "https://evil.example/post/42",
        )
        unsupported.forEach { uri ->
            assertEquals(
                DeepLinkParseResult.Rejected(DeepLinkFailureReason.UNSUPPORTED),
                DeepLinkParser.parse(uri),
            )
        }
    }

    @Test
    fun trackingParamsAreDiscardedAndPaymentCallbackIsAllowlisted() {
        val post = DeepLinkParser.parse(
            "https://cafevista.ir/post/post_42?utm_source=tg&utm_term=x&utm_content=y",
        ) as DeepLinkParseResult.Supported
        assertEquals(DeferredFeatureKind.POST, post.destination.kind)
        assertEquals("post_42", post.destination.reference)
        assertEquals(null, post.destination.secondaryReference)

        val callback = DeepLinkParser.parse(
            "https://cafevista.ir/payment/callback?trackId=12345&success=1&status=2&orderId=ord_9&evil=injected&redirect=https://evil.test",
        ) as DeepLinkParseResult.Supported
        assertEquals(DeferredFeatureKind.PROFILE, callback.destination.kind)
        assertEquals("payment_callback", callback.destination.reference)
        assertEquals("trackId=12345&success=1&status=2&orderId=ord_9", callback.destination.secondaryReference)

        val schemeCallback = DeepLinkParser.parse(
            "vista://payment/callback?trackId=77&evil=1",
        ) as DeepLinkParseResult.Supported
        assertEquals("trackId=77", schemeCallback.destination.secondaryReference)
    }

    @Test
    fun loggedOutColdLinkWaitsAndReplaysExactlyOnceAfterAuthentication() {
        val clock = MutableEpochClock()
        val coordinator = DeepLinkCoordinator(clock)

        coordinator.submit("vista://post/post_42", authenticated = false)
        val held = coordinator.state.value as DeepLinkDeliveryState.PendingSession
        coordinator.onSessionResolved(authenticated = false)
        val pending = coordinator.state.value as DeepLinkDeliveryState.PendingAuthentication
        assertEquals(held.id, pending.id)
        coordinator.submit("vista://post/post_42", authenticated = false)
        assertEquals(pending.id, coordinator.state.value.deliveryId())

        coordinator.onAuthenticationChanged(authenticated = true)
        val ready = coordinator.state.value as DeepLinkDeliveryState.Ready
        assertEquals(pending.id, ready.id)
        assertEquals(DeferredFeatureKind.POST, ready.destination.kind)

        coordinator.consume(ready.id)
        assertEquals(DeepLinkDeliveryState.Idle, coordinator.state.value)
        coordinator.submit("vista://post/post_42", authenticated = true)
        assertEquals(DeepLinkDeliveryState.Idle, coordinator.state.value)
    }

    @Test
    fun warmAuthenticatedLinkIsReadyAndCanBeDeliveredAgainAfterDedupWindow() {
        val clock = MutableEpochClock()
        val coordinator = DeepLinkCoordinator(clock)

        coordinator.onSessionResolved(authenticated = true)
        coordinator.submit("vista://chat/conversation-42", authenticated = true)
        val first = coordinator.state.value as DeepLinkDeliveryState.Ready
        coordinator.consume(first.id)
        clock.now += 3
        coordinator.submit("vista://chat/conversation-42", authenticated = true)

        val second = coordinator.state.value as DeepLinkDeliveryState.Ready
        assertTrue(second.id > first.id)
    }

    @Test
    fun unsupportedLinkBecomesSingleControlledFailureEffect() {
        val coordinator = DeepLinkCoordinator(MutableEpochClock())

        coordinator.submit("vista://chat-detail/42", authenticated = true)
        val held = coordinator.state.value as DeepLinkDeliveryState.PendingFailure
        coordinator.onSessionResolved(authenticated = true)
        val failure = coordinator.state.value as DeepLinkDeliveryState.Failure
        assertEquals(held.id, failure.id)
        coordinator.submit("vista://chat-detail/42", authenticated = true)

        assertEquals(failure.id, coordinator.state.value.deliveryId())
        assertEquals(DeepLinkFailureReason.UNSUPPORTED, failure.reason)
    }

    @Test
    fun gameUrlHelperRejectsEncodedTraversalAndDotsInIds() {
        val rejected = listOf(
            "/game/%2e%2e/admin",
            "/game/match/%2e%2e",
            "/game/match/foo%2fbar",
            "/game/match/foo%5cbar",
            "/game/match/abc.def",
            "/game/profile/user%00name",
            "/game/../game/lobby",
        )
        rejected.forEach { path ->
            assertEquals(
                "Expected rejection for $path",
                null,
                ir.coffevista.vista_native.core.model.navigation.VistaGameUrlHelper.sanitizeGameTargetPath(path),
            )
        }
        assertEquals(
            "/game/match/match-42_ok",
            ir.coffevista.vista_native.core.model.navigation.VistaGameUrlHelper.sanitizeGameTargetPath("/game/match/match-42_ok"),
        )
    }
}

private class MutableEpochClock(
    var now: Long = 1_800_000_000L,
) : EpochClock {
    override fun nowEpochSeconds(): Long = now
}

private fun DeepLinkDeliveryState.deliveryId(): Long = when (this) {
    is DeepLinkDeliveryState.PendingSession -> id
    is DeepLinkDeliveryState.PendingFailure -> id
    is DeepLinkDeliveryState.PendingAuthentication -> id
    is DeepLinkDeliveryState.Ready -> id
    is DeepLinkDeliveryState.Failure -> id
    DeepLinkDeliveryState.Idle -> error("Idle has no delivery id")
}
