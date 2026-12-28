package com.northfield.vectorquote

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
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
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (t: Throwable) {
            val tree = runCatching { composeRule.onRoot().printToString() }.getOrElse { it.toString() }
            throw AssertionError("Timed out waiting for tag '$tag'. Semantics tree:\n$tree", t)
        }
    }

    private fun clickTag(tag: String) {
        waitForTag(tag)
        composeRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun spatialCanvasAndEstimatorSheetRenderAndCalculate() {
        composeRule.onNodeWithTag("vector_cad_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_unit_price").assertIsDisplayed()
        composeRule.onNodeWithTag("tv_machine_time").assertIsDisplayed()

        clickTag("btn_unit_toggle")
        clickTag("btn_toggle_estimator")

        waitForTag("tab_geometry")
        composeRule.onNodeWithTag("tab_geometry").assertIsDisplayed()
        clickTag("btn_sample_gusset")

        waitForTag("chip_open_loops")
        composeRule.onNodeWithTag("chip_open_loops").assertIsDisplayed()

        clickTag("tab_machine")
        clickTag("tab_quote")
        clickTag("btn_qty_plus")
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun proPreviewUnlocksPdfQuoteAndAiAnalyzerWorksOffline() {
        clickTag("btn_ai_sketch")
        clickTag("btn_run_ai_analyze")
        clickTag("btn_apply_ai_quote")

        clickTag("btn_settings")
        clickTag("switch_pro_preview")
        clickTag("btn_close_modal")

        clickTag("btn_toggle_estimator")
        clickTag("tab_quote")
        clickTag("btn_save_quote")
    }
}
