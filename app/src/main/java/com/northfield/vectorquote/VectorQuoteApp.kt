package com.northfield.vectorquote

import android.app.Application
import com.northfield.vectorquote.data.ai.BlueprintAiAnalyzer
import com.northfield.vectorquote.data.billing.PlayBillingManager
import com.northfield.vectorquote.data.cloud.CloudSyncRepository
import com.northfield.vectorquote.data.export.QuoteDocumentExporter
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import com.northfield.vectorquote.data.local.VectorQuoteDatabase

class VectorQuoteApp : Application() {
    val database: VectorQuoteDatabase by lazy { VectorQuoteDatabase.getInstance(this) }
    val preferencesRepository: ShopPreferencesRepository by lazy { ShopPreferencesRepository(this) }
    val billingManager: PlayBillingManager by lazy { PlayBillingManager(this, preferencesRepository) }
    val aiAnalyzer: BlueprintAiAnalyzer by lazy { BlueprintAiAnalyzer(this) }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(this, database.quoteDao())
    }
    val documentExporter: QuoteDocumentExporter by lazy { QuoteDocumentExporter(this) }
}
