package com.northfield.vectorquote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.northfield.vectorquote.data.ai.BlueprintAiAnalyzer
import com.northfield.vectorquote.data.billing.PlayBillingManager
import com.northfield.vectorquote.data.billing.ProPlanId
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BlueprintAiAndBillingTest {

    @Test
    fun aiAnalyzerDeterministicFallbackParsesDimensionsMaterialAndHoles() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val analyzer = BlueprintAiAnalyzer(app)
        val est = analyzer.buildDeterministicFallback(
            rfqNotes = "240x160mm Aluminum 6061 base plate with 8 holes",
            hasBitmap = false,
        )
        assertEquals(240.0, est.widthMm, 0.1)
        assertEquals(160.0, est.heightMm, 0.1)
        assertEquals(8, est.holeCount)
        assertEquals("Aluminum 6061-T6", est.materialGrade)
        assertTrue(est.isOfflinePreview)
    }

    @Test
    fun billingManagerSupportsDebugPreviewAndProductIds() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ShopPreferencesRepository(app)
        prefs.setDebugProPreview(false)
        val billing = PlayBillingManager(app, prefs)

        assertEquals("vectorquote_pro_monthly", ProPlanId.MONTHLY.productId)
        assertEquals("vectorquote_pro_yearly", ProPlanId.YEARLY.productId)
        assertEquals("vectorquote_pro_lifetime", ProPlanId.LIFETIME.productId)
        assertFalse(billing.state.value.isProUnlocked)

        billing.setDebugPreviewPro(true)
        delay(150)
        assertTrue(billing.state.value.isProUnlocked)
    }
}
