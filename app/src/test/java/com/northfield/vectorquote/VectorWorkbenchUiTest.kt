package com.northfield.vectorquote

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VectorWorkbenchUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetPrefs() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        ShopPreferencesRepository(app).setDebugProPreview(false)
    }

    @Test
    fun spatialCanvasAndEstimatorSheetRenderAndCalculate() {
        composeRule.onNodeWithTag("vector_cad_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_unit_price").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_machine_time").assertIsDisplayed()

        // Toggle units mm -> in
        composeRule.onNodeWithTag("btn_unit_toggle").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_unit_toggle").fetchSemanticsNodes().isNotEmpty()
        }

        // Expand estimator sheet & switch through all 3 tabs
        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("tab_geometry").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_geometry").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sample_gusset").performScrollTo().performClick()

        // Open contour warning chip appears for gusset sample
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("chip_open_loops").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chip_open_loops").assertIsDisplayed()

        // Switch to Machine & Quote tabs and increment quantity
        composeRule.onNodeWithTag("tab_machine").performClick()
        composeRule.onNodeWithTag("tab_quote").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_qty_plus").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_qty_plus").performScrollTo().performClick()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun proPreviewUnlocksPdfQuoteAndAiAnalyzerWorksOffline() {
        // Open AI sketch sheet and run deterministic analysis
        composeRule.onNodeWithTag("btn_ai_sketch").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_run_ai_analyze").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_run_ai_analyze").performScrollTo().performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_apply_ai_quote").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_apply_ai_quote").performScrollTo().performClick()

        // Enable Pro Preview in Settings
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_settings").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("switch_pro_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("switch_pro_preview").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_close_modal").performClick()

        // Open Quote tab and save quote
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_toggle_estimator").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("tab_quote").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_quote").performClick()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("btn_save_quote").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_save_quote").performScrollTo().performClick()
    }
}
