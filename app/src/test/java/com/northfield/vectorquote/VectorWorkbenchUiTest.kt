package com.northfield.vectorquote

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class VectorWorkbenchUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetPrefs() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        ShopPreferencesRepository(app).setDebugProPreview(false)
    }

    private fun waitForTag(tag: String) {
        try {
            composeRule.waitUntil(5000) {
                ShadowLooper.idleMainLooper()
                composeRule.waitForIdle()
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (t: Throwable) {
            val tree = runCatching { composeRule.onRoot().printToString() }.getOrElse { it.toString() }
            throw AssertionError("Timed out waiting for tag '$tag'. Semantics tree:\n$tree", t)
        }
    }

    @Test
    fun spatialCanvasAndEstimatorSheetRenderAndCalculate() {
        composeRule.onNodeWithTag("vector_cad_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_unit_price").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_machine_time").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_unit_toggle").performClick()
        waitForTag("btn_unit_toggle")

        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        waitForTag("tab_geometry")
        composeRule.onNodeWithTag("tab_geometry").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sample_gusset").performScrollTo().performClick()

        waitForTag("chip_open_loops")
        composeRule.onNodeWithTag("chip_open_loops").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_machine").performClick()
        composeRule.onNodeWithTag("tab_quote").performClick()
        waitForTag("btn_qty_plus")
        composeRule.onNodeWithTag("btn_qty_plus").performScrollTo().performClick()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun proPreviewUnlocksPdfQuoteAndAiAnalyzerWorksOffline() {
        composeRule.onNodeWithTag("btn_ai_sketch").performClick()
        waitForTag("btn_run_ai_analyze")
        composeRule.onNodeWithTag("btn_run_ai_analyze").performScrollTo().performClick()
        waitForTag("btn_apply_ai_quote")
        composeRule.onNodeWithTag("btn_apply_ai_quote").performScrollTo().performClick()

        waitForTag("btn_settings")
        composeRule.onNodeWithTag("btn_settings").performClick()
        waitForTag("switch_pro_preview")
        composeRule.onNodeWithTag("switch_pro_preview").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_close_modal").performClick()

        waitForTag("btn_toggle_estimator")
        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        waitForTag("tab_quote")
        composeRule.onNodeWithTag("tab_quote").performClick()
        waitForTag("btn_save_quote")
        composeRule.onNodeWithTag("btn_save_quote").performScrollTo().performClick()
    }
}
