package ir.coffevista.vista_native.core.model.tier

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class UserTierPolicyTest {
    @After
    fun tearDown() {
        UserTierPolicy.updateRemoteOverrides(emptyMap())
    }

    @Test
    fun `default daily AI profile analysis quotas match canonical values`() {
        assertEquals(3, UserTierPolicy.defaultCapabilitiesFor(UserTier.NORMAL).dailyAiProfileAnalyses)
        assertEquals(40, UserTierPolicy.defaultCapabilitiesFor(UserTier.BLACK_TICK).dailyAiProfileAnalyses)
        assertEquals(25, UserTierPolicy.defaultCapabilitiesFor(UserTier.GOLD_TICK).dailyAiProfileAnalyses)
        assertEquals(60, UserTierPolicy.defaultCapabilitiesFor(UserTier.BLUE_TICK).dailyAiProfileAnalyses)
    }

    @Test
    fun `remote override updates dailyAiProfileAnalyses`() {
        UserTierPolicy.updateRemoteOverrides(
            mapOf(UserTier.NORMAL to RemoteTierCapabilitiesOverride(dailyAiProfileAnalyses = 7)),
        )
        assertEquals(7, UserTierPolicy.capabilitiesFor(UserTier.NORMAL).dailyAiProfileAnalyses)
    }

    @Test
    fun `resolve enforces canonical P1 to P4 truth table`() {
        val now = 1_800_000_000_000L

        // P1: admin / moderator / verified blue tokens
        assertEquals(UserTier.BLUE_TICK, UserTierPolicy.resolve("admin", null, isVerified = false))
        assertEquals(UserTier.BLUE_TICK, UserTierPolicy.resolve("moderator", "black", isVerified = true))
        assertEquals(UserTier.BLUE_TICK, UserTierPolicy.resolve("user", "Blue_Tick", isVerified = true))
        assertEquals(UserTier.BLUE_TICK, UserTierPolicy.resolve("user", "official", isVerified = true))
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve("user", "blue", isVerified = false))

        // P2: verified black tokens
        assertEquals(UserTier.BLACK_TICK, UserTierPolicy.resolve("user", "black_badge", isVerified = true))
        assertEquals(UserTier.BLACK_TICK, UserTierPolicy.resolve("user", "creator", isVerified = true))
        assertEquals(UserTier.BLACK_TICK, UserTierPolicy.resolve("user", "founder", isVerified = true))
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve("user", "black", isVerified = false))

        // P3: non-expired AND (gold token OR role=premium OR subscriptionPlan with explicit active expiry)
        assertEquals(UserTier.GOLD_TICK, UserTierPolicy.resolve("user", "gold", isVerified = false))
        assertEquals(UserTier.GOLD_TICK, UserTierPolicy.resolve("user", "vip", isVerified = false, premiumDaysRemaining = 5))
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve("user", "gold", isVerified = true, premiumDaysRemaining = 0))
        assertEquals(UserTier.GOLD_TICK, UserTierPolicy.resolve("premium", null, isVerified = false))
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve("premium", null, isVerified = false, premiumDaysRemaining = -1))
        assertEquals(
            UserTier.GOLD_TICK,
            UserTierPolicy.resolve("user", null, isVerified = false, subscriptionPlan = "monthly", premiumDaysRemaining = 10),
        )
        assertEquals(
            UserTier.GOLD_TICK,
            UserTierPolicy.resolve(
                role = "user",
                verificationType = null,
                isVerified = false,
                subscriptionPlan = "monthly",
                subscriptionExpiresAtEpochMillis = now + 60_000L,
                nowEpochMillis = now,
            ),
        )
        // Missing explicit expiry with subscriptionPlan MUST NOT promote to GOLD_TICK
        assertEquals(
            UserTier.NORMAL,
            UserTierPolicy.resolve("user", null, isVerified = false, subscriptionPlan = "monthly", premiumDaysRemaining = null),
        )
        // Past timestamp expiry MUST stay NORMAL
        assertEquals(
            UserTier.NORMAL,
            UserTierPolicy.resolve(
                role = "user",
                verificationType = "gold",
                isVerified = true,
                subscriptionPlan = "monthly",
                subscriptionExpiresAtEpochMillis = now - 1_000L,
                nowEpochMillis = now,
            ),
        )

        // P4: NORMAL
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve("user", null, isVerified = false))
        assertEquals(UserTier.NORMAL, UserTierPolicy.resolve(null, null, isVerified = true))
    }
}
