package com.northfield.vectorquote.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProPlanId(
    val productId: String,
    val productType: String,
    val fallbackPrice: String,
) {
    MONTHLY("vectorquote_pro_monthly", BillingClient.ProductType.SUBS, "$6.99/mo"),
    YEARLY("vectorquote_pro_yearly", BillingClient.ProductType.SUBS, "$49.99/yr"),
    LIFETIME("vectorquote_pro_lifetime", BillingClient.ProductType.INAPP, "$79.99"),
}

data class BillingUiState(
    val hasPlayProEntitlement: Boolean = false,
    val hasDebugPreviewPro: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isConnecting: Boolean = false,
    val planPrices: Map<ProPlanId, String> = ProPlanId.entries.associateWith { it.fallbackPrice },
    val activePlanProductId: String? = null,
    val statusMessage: String? = null,
) {
    val isProUnlocked: Boolean get() = hasPlayProEntitlement || hasDebugPreviewPro
}

class PlayBillingManager(
    context: Context,
    private val prefsRepo: ShopPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val productDetailsCache = mutableMapOf<ProPlanId, ProductDetails>()
    private var hasActiveSub = false
    private var hasActiveInApp = false

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.let { handlePurchases(it, fromSubs = null) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled") }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = billingResult.debugMessage.ifBlank { "Billing unavailable" })
                }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .build()

    init {
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _state.update { it.copy(hasDebugPreviewPro = prefs.debugProPreview) }
            }
        }
        connectAndSync()
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        scope.launch {
            prefsRepo.setDebugProPreview(enabled)
        }
    }

    fun refreshOnResume() {
        if (billingClient.isReady) {
            queryCatalogAndPurchases()
        } else {
            connectAndSync()
        }
    }

    fun restorePurchases() {
        if (billingClient.isReady) {
            queryPurchases()
        } else {
            connectAndSync()
        }
    }

    fun connectAndSync() {
        if (billingClient.isReady || _state.value.isConnecting) return
        _state.update { it.copy(isConnecting = true) }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        _state.update { it.copy(isConnecting = false) }
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            queryCatalogAndPurchases()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isConnecting = false) }
                    }
                },
            )
        }.onFailure {
            _state.update { it.copy(isConnecting = false) }
        }
    }

    fun launchPurchase(activity: Activity, planId: ProPlanId) {
        val details = productDetailsCache[planId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Play Store unavailable offline. Use Preview Mode in Settings for local QA.",
                )
            }
            connectAndSync()
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (planId.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    private fun queryCatalogAndPurchases() {
        queryProducts(BillingClient.ProductType.SUBS, listOf(ProPlanId.MONTHLY, ProPlanId.YEARLY))
        queryProducts(BillingClient.ProductType.INAPP, listOf(ProPlanId.LIFETIME))
        queryPurchases()
    }

    private fun queryProducts(productType: String, plans: List<ProPlanId>) {
        val products = plans.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val updatedPrices = _state.value.planPrices.toMutableMap()
                for (pd in queryResult.productDetailsList) {
                    val matched = plans.firstOrNull { it.productId == pd.productId } ?: continue
                    productDetailsCache[matched] = pd
                    val formatted = if (matched.productType == BillingClient.ProductType.SUBS) {
                        pd.subscriptionOfferDetails?.firstOrNull()
                            ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                    } else {
                        pd.oneTimePurchaseOfferDetails?.formattedPrice
                    }
                    if (!formatted.isNullOrBlank()) {
                        updatedPrices[matched] = formatted
                    }
                }
                _state.update { it.copy(planPrices = updatedPrices) }
            }
        }
    }

    private fun queryPurchases() {
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, fromSubs = true)
            }
        }

        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, fromSubs = false)
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, fromSubs: Boolean?) {
        val proIds = ProPlanId.entries.map { it.productId }.toSet()
        var foundPurchased = false
        var foundPending = false
        var activeId: String? = null

        for (purchase in purchases) {
            val matchesPro = purchase.products.any { it in proIds }
            if (!matchesPro) continue

            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    foundPurchased = true
                    activeId = purchase.products.firstOrNull { it in proIds }
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    foundPending = true
                }
            }
        }

        when (fromSubs) {
            true -> hasActiveSub = foundPurchased
            false -> hasActiveInApp = foundPurchased
            null -> if (foundPurchased) {
                hasActiveSub = true
            }
        }

        _state.update {
            it.copy(
                hasPlayProEntitlement = hasActiveSub || hasActiveInApp,
                isPendingPurchase = foundPending,
                activePlanProductId = activeId ?: it.activePlanProductId,
            )
        }
    }
}
