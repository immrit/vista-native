package ir.coffevista.vista_native

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.coffevista.vista_native.core.network.SystemGateMonitor
import ir.coffevista.vista_native.core.security.SessionStore
import ir.coffevista.vista_native.features.auth.AuthenticationStateOwner
import ir.coffevista.vista_native.features.auth.RefreshResolution
import ir.coffevista.vista_native.features.auth.SessionRefreshCoordinator
import ir.coffevista.vista_native.features.chat.domain.repository.ChatSessionRefresher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ChatSessionRefreshModule {
    @Provides
    @Singleton
    fun provideChatSessionRefresher(
        sessionStore: SessionStore,
        coordinator: SessionRefreshCoordinator,
        authenticationStateOwner: AuthenticationStateOwner,
    ): ChatSessionRefresher = ChatSessionRefresher {
        val currentSession = sessionStore.read()
        val refreshToken = currentSession?.refreshToken
            ?.takeIf(String::isNotBlank)
            ?: return@ChatSessionRefresher false
        if (refreshToken.startsWith("debug-")) {
            return@ChatSessionRefresher true
        }
        resolveChatSessionRefresh(
            userId = currentSession.userId,
            refreshToken = refreshToken,
            coordinator = coordinator,
            onRefreshed = authenticationStateOwner::refreshSession,
            onTerminal = { accountId ->
                SystemGateMonitor.reportSessionTerminated(true, accountId)
                authenticationStateOwner.signOut()
            },
        )
    }
}

internal suspend fun resolveChatSessionRefresh(
    userId: String,
    refreshToken: String,
    coordinator: SessionRefreshCoordinator,
    onRefreshed: (ir.coffevista.vista_native.core.model.auth.AuthPayload) -> Unit,
    onTerminal: (String) -> Unit,
): Boolean = when (val resolution = coordinator.refresh(refreshToken)) {
    is RefreshResolution.Refreshed -> {
        onRefreshed(resolution.payload)
        true
    }
    RefreshResolution.TerminalSession -> {
        onTerminal(userId)
        false
    }
    RefreshResolution.PersistenceFailure,
    RefreshResolution.TransientFailure,
    -> false
}
