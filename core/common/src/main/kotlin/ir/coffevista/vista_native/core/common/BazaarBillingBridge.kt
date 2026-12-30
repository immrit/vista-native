package ir.coffevista.vista_native.core.common

data class BazaarPurchaseInfo(
    val productId: String,
    val purchaseToken: String,
    val packageName: String,
)

interface BazaarBillingSession {
    val isConnected: Boolean

    fun connect(
        onConnected: () -> Unit = {},
        onFailed: (String?) -> Unit = {},
        onDisconnected: () -> Unit = {},
    )

    fun purchase(
        activity: Any,
        productId: String,
        payload: String,
        isSubscription: Boolean,
        onSuccess: (BazaarPurchaseInfo) -> Unit,
        onCanceled: () -> Unit,
        onFailed: (String?) -> Unit,
        onFailedToBegin: (String?) -> Unit,
    )

    fun consume(token: String, onDone: () -> Unit)

    fun disconnect()
}

interface BazaarBillingBridge {
    val isAvailable: Boolean

    fun createSession(context: Any, rsaPublicKey: String): BazaarBillingSession?
}

object NoOpBazaarBillingBridge : BazaarBillingBridge {
    override val isAvailable: Boolean = false

    override fun createSession(context: Any, rsaPublicKey: String): BazaarBillingSession? = null
}
