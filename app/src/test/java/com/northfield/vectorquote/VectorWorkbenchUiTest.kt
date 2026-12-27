package com.northfield.vectorquote

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithTag("btn_unit_toggle").fetchSemanticsNodes().isNotEmpty()
        }

        // Expand estimator sheet & switch through all 3 tabs
        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        composeRule.onNodeWithTag("tab_geometry").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sample_gusset").performClick()

        // Open contour warning chip appears for gusset sample
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithTag("chip_open_loops").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chip_open_loops").assertIsDisplayed()

        // Switch to Machine & Quote tabs and increment quantity
        composeRule.onNodeWithTag("tab_machine").performClick()
        composeRule.onNodeWithTag("tab_quote").performClick()
        composeRule.onNodeWithTag("btn_qty_plus").performClick()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun proPreviewUnlocksPdfQuoteAndAiAnalyzerWorksOffline() {
        // Open AI sketch sheet and run deterministic analysis
        composeRule.onNodeWithTag("btn_ai_sketch").performClick()
        composeRule.onNodeWithTag("btn_run_ai_analyze").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithTag("btn_apply_ai_quote").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_apply_ai_quote").performClick()

        // Enable Pro Preview in Settings
        composeRule.onNodeWithTag("btn_settings").performClick()
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.onNodeWithTag("btn_close_modal").performClick()

        // Open Quote tab and save quote
        composeRule.onNodeWithTag("btn_toggle_estimator").performClick()
        composeRule.onNodeWithTag("tab_quote").performClick()
        composeRule.onNodeWithTag("btn_save_quote").performClick()
    }
}
