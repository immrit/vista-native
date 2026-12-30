package ir.coffevista.vista_native.billing

import android.content.Context
import androidx.activity.ComponentActivity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest
import ir.coffevista.vista_native.core.common.BazaarBillingBridge
import ir.coffevista.vista_native.core.common.BazaarBillingSession
import ir.coffevista.vista_native.core.common.BazaarPurchaseInfo
import javax.inject.Singleton

private class PoolakeyBazaarBillingSession(
    private val appContext: Context,
    private val payment: Payment,
) : BazaarBillingSession {
    @Volatile
    private var connection: Connection? = null

    override val isConnected: Boolean
        get() = connection?.getState() == ConnectionState.Connected

    override fun connect(
        onConnected: () -> Unit,
        onFailed: (String?) -> Unit,
        onDisconnected: () -> Unit,
    ) {
        runCatching {
            connection?.disconnect()
            connection = payment.connect {
                connectionSucceed { onConnected() }
                connectionFailed { throwable -> onFailed(throwable.message) }
                disconnected { onDisconnected() }
            }
        }.onFailure { throwable ->
            onFailed(throwable.message)
        }
    }

    override fun purchase(
        activity: Any,
        productId: String,
        payload: String,
        isSubscription: Boolean,
        onSuccess: (BazaarPurchaseInfo) -> Unit,
        onCanceled: () -> Unit,
        onFailed: (String?) -> Unit,
        onFailedToBegin: (String?) -> Unit,
    ) {
        val componentActivity = activity as? ComponentActivity
        if (componentActivity == null) {
            onFailed("امکان باز کردن درگاه پرداخت کافه‌بازار وجود ندارد.")
            return
        }
        val request = PurchaseRequest(
            productId = productId,
            payload = payload,
        )
        runCatching {
            if (isSubscription) {
                payment.subscribeProduct(
                    registry = componentActivity.activityResultRegistry,
                    request = request,
                ) {
                    purchaseSucceed { info ->
                        onSuccess(
                            BazaarPurchaseInfo(
                                productId = productId,
                                purchaseToken = info.purchaseToken,
                                packageName = info.packageName.ifBlank { appContext.packageName },
                            ),
                        )
                    }
                    purchaseCanceled { onCanceled() }
                    purchaseFailed { throwable -> onFailed(throwable.message) }
                    failedToBeginFlow { throwable -> onFailedToBegin(throwable.message) }
                }
            } else {
                payment.purchaseProduct(
                    registry = componentActivity.activityResultRegistry,
                    request = request,
                ) {
                    purchaseSucceed { info ->
                        onSuccess(
                            BazaarPurchaseInfo(
                                productId = productId,
                                purchaseToken = info.purchaseToken,
                                packageName = info.packageName.ifBlank { appContext.packageName },
                            ),
                        )
                    }
                    purchaseCanceled { onCanceled() }
                    purchaseFailed { throwable -> onFailed(throwable.message) }
                    failedToBeginFlow { throwable -> onFailedToBegin(throwable.message) }
                }
            }
        }.onFailure { throwable ->
            onFailed(throwable.message)
        }
    }

    override fun consume(token: String, onDone: () -> Unit) {
        runCatching {
            payment.consumeProduct(token) {
                consumeSucceed { onDone() }
                consumeFailed { onDone() }
            }
        }.onFailure { onDone() }
    }

    override fun disconnect() {
        runCatching { connection?.disconnect() }
        connection = null
    }
}

class PoolakeyBazaarBillingBridge : BazaarBillingBridge {
    override val isAvailable: Boolean = true

    override fun createSession(context: Any, rsaPublicKey: String): BazaarBillingSession? {
        val androidContext = (context as? Context)?.applicationContext ?: return null
        val payment = Payment(
            context = androidContext,
            config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey),
            ),
        )
        return PoolakeyBazaarBillingSession(androidContext, payment)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object BazaarBillingModule {
    @Provides
    @Singleton
    fun provideBazaarBillingBridge(): BazaarBillingBridge = PoolakeyBazaarBillingBridge()
}
