package com.northfield.vectorquote

import com.northfield.vectorquote.domain.CsvSanitizer
import com.northfield.vectorquote.domain.DxfParser
import com.northfield.vectorquote.domain.QuoteCalculator
import com.northfield.vectorquote.domain.QuoteParameters
import com.northfield.vectorquote.domain.SampleParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteCalculatorTest {

    @Test
    fun trapezoidalProfileHandlesLongAndShortMoves() {
        // v = 100 mm/s, a = 1000 mm/s^2 -> d_acc = 5mm -> for 100mm: t = 0.2 + 90/100 = 1.1s
        val longSec = QuoteCalculator.trapezoidalSeconds(100.0, 100.0, 1000.0)
        assertEquals(1.1, longSec, 0.001)

        // Short 4mm move never reaches 100mm/s: triangular 2 * sqrt(4 / 1000) = 0.12649s
        val shortSec = QuoteCalculator.trapezoidalSeconds(4.0, 100.0, 1000.0)
        assertEquals(0.1265, shortSec, 0.002)
    }

    @Test
    fun kerfCompensationIncreasesCutLengthAndPrice() {
        val job = DxfParser.parse(SampleParts.flangeBracketDxf, SampleParts.FLANGE_BRACKET_NAME)
        val machine = SampleParts.defaultMachinePresets.first { it.id == "cnc_router_spindle" }
        val material = SampleParts.defaultMaterialPresets.first()

        val noKerf = QuoteCalculator.calculate(
            job,
            machine,
            material,
            QuoteParameters(kerfCompensationEnabled = false),
        )
        val withKerf = QuoteCalculator.calculate(
            job,
            machine,
            material,
            QuoteParameters(kerfCompensationEnabled = true),
        )

        assertTrue(withKerf.kerfCompensatedCutLengthMm > noKerf.kerfCompensatedCutLengthMm)
        assertTrue(withKerf.totalMachineMinutes > noKerf.totalMachineMinutes)
        assertTrue(withKerf.unitSellPrice > noKerf.unitSellPrice)
    }

    @Test
    fun batchNestingComputesValidUtilizationAndSheets() {
        val material = SampleParts.defaultMaterialPresets.first()
        val nesting = QuoteCalculator.computeBatchNesting(
            partWidthMm = 140.0,
            partHeightMm = 95.0,
            material = material,
            quantity = 200,
            spacingMm = 4.0,
        )
        assertTrue(nesting.partsPerSheet > 100)
        assertTrue(nesting.sheetsRequired >= 1)
        assertTrue(nesting.sheetUtilizationPercent in 1.0..100.0)
    }

    @Test
    fun csvSanitizerNeutralizesFormulaInjection() {
        assertEquals("'=CMD()", CsvSanitizer.sanitizeCell("=CMD()"))
        assertEquals("'+SUM(A1)", CsvSanitizer.sanitizeCell("+SUM(A1)"))
        assertEquals("'-1+1", CsvSanitizer.sanitizeCell("-1+1"))
        assertEquals("'@HYPERLINK", CsvSanitizer.sanitizeCell("@HYPERLINK"))
        assertEquals("'  =1+2", CsvSanitizer.sanitizeCell("  =1+2"))
        assertEquals("\"hello, world\"", CsvSanitizer.sanitizeCell("hello, world"))
    }
}
