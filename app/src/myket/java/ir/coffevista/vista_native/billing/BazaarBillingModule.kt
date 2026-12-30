package ir.coffevista.vista_native.billing

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.coffevista.vista_native.core.common.BazaarBillingBridge
import ir.coffevista.vista_native.core.common.NoOpBazaarBillingBridge
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BazaarBillingModule {
    @Provides
    @Singleton
    fun provideBazaarBillingBridge(): BazaarBillingBridge = NoOpBazaarBillingBridge
}
