package com.northfield.vectorquote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.northfield.vectorquote.ui.ActiveModalSheet
import com.northfield.vectorquote.ui.VectorQuoteViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class VectorQuoteViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun viewModelWorkflowUpdatesCanvasQuoteAndAiEstimate() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VectorQuoteViewModel(app)

        vm.setSheetExpanded(true)
        assertTrue(vm.uiState.value.sheetExpanded)

        vm.loadSamplePart("gusset")
        awaitCondition {
            advanceUntilIdle()
            vm.uiState.value.job.openLoopCount == 1
        }
        assertEquals(1, vm.uiState.value.job.openLoopCount)

        vm.updateQuantity(2)
        assertEquals(3, vm.uiState.value.quoteParams.quantity)

        vm.openModal(ActiveModalSheet.AI_SKETCH)
        assertEquals(ActiveModalSheet.AI_SKETCH, vm.uiState.value.activeModal)

        vm.runAiBlueprintAnalysis()
        awaitCondition {
            advanceUntilIdle()
            vm.uiState.value.aiEstimate != null
        }
        assertNotNull(vm.uiState.value.aiEstimate)

        vm.applyAiEstimateToWorkbench()
        awaitCondition {
            advanceUntilIdle()
            vm.uiState.value.activeModal == ActiveModalSheet.NONE
        }
        assertEquals(ActiveModalSheet.NONE, vm.uiState.value.activeModal)
    }

    private fun awaitCondition(
        timeoutMs: Long = 5000L,
        check: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!check()) {
            if (System.currentTimeMillis() > deadline) break
            Thread.sleep(15L)
        }
    }
}
