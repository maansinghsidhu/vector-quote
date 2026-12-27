package com.northfield.vectorquote

import com.northfield.vectorquote.domain.ContourAnalyzer
import com.northfield.vectorquote.domain.DxfParser
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.domain.SampleParts
import com.northfield.vectorquote.domain.SvgParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DxfSvgParserTest {

    @Test
    fun parsesFlangeBracketDxfAccurately() {
        val job = DxfParser.parse(SampleParts.flangeBracketDxf, SampleParts.FLANGE_BRACKET_NAME)
        assertEquals(LengthUnit.MM, job.detectedUnit)
        assertEquals(140.0, job.widthMm, 0.2)
        assertEquals(95.0, job.heightMm, 0.2)
        assertEquals(0, job.openLoopCount)
        assertEquals(0, job.duplicateSegmentCount)
        assertEquals(4, job.drillHoleCount)
        assertTrue(job.totalCutLengthMm > 500.0)
        assertTrue(job.totalEngraveLengthMm > 50.0)
        assertEquals(8, job.pierceCount)
    }

    @Test
    fun detectsOpenContourAndDuplicateInGussetDxf() {
        val job = DxfParser.parse(SampleParts.gussetOpenLoopDxf, SampleParts.GUSSET_OPEN_LOOP_NAME)
        assertEquals(1, job.openLoopCount)
        assertEquals(1, job.duplicateSegmentCount)
        val openContour = job.contours.first { !it.isClosed }
        assertTrue(openContour.gapMm > 1.0)

        val cleanedDxf = ContourAnalyzer.exportCleanedDxf(job)
        val reparsed = DxfParser.parse(cleanedDxf, "cleaned.dxf")
        assertEquals(0, reparsed.duplicateSegmentCount)
    }

    @Test
    fun convertsInchInsUnitsDxfToMillimeters() {
        val inchDxf = """
            0
            SECTION
            2
            HEADER
            9
            ${'$'}INSUNITS
            70
            1
            0
            ENDSEC
            0
            SECTION
            2
            ENTITIES
            0
            LWPOLYLINE
            8
            CUT
            90
            4
            70
            1
            10
            0.0
            20
            0.0
            10
            4.0
            20
            0.0
            10
            4.0
            20
            2.0
            10
            0.0
            20
            2.0
            0
            ENDSEC
            0
            EOF
        """.trimIndent()

        val job = DxfParser.parse(inchDxf, "inch_plate.dxf")
        assertEquals(LengthUnit.INCH, job.detectedUnit)
        assertEquals(101.6, job.widthMm, 0.2)
        assertEquals(50.8, job.heightMm, 0.2)
        assertEquals(0, job.openLoopCount)
    }

    @Test
    fun parsesControlPanelSvgLayers() {
        val job = SvgParser.parse(SampleParts.controlPanelSvg, SampleParts.CONTROL_PANEL_SVG_NAME)
        assertEquals(180.0, job.widthMm, 0.5)
        assertEquals(110.0, job.heightMm, 0.5)
        assertEquals(0, job.openLoopCount)
        assertEquals(5, job.drillHoleCount)
        assertTrue(job.totalCutLengthMm > 700.0)
        assertTrue(job.totalEngraveLengthMm > 90.0)
    }

    @Test
    fun parsesLwPolylineBulgeAndSpline() {
        val dxf = """
            0
            SECTION
            2
            ENTITIES
            0
            LWPOLYLINE
            8
            CUT
            90
            2
            70
            0
            10
            0.0
            20
            0.0
            42
            1.0
            10
            100.0
            20
            0.0
            0
            SPLINE
            8
            ENGRAVE
            70
            0
            11
            0.0
            21
            20.0
            11
            50.0
            21
            40.0
            11
            100.0
            21
            20.0
            0
            ENDSEC
            0
            EOF
        """.trimIndent()
        val job = DxfParser.parse(dxf, "bulge_spline.dxf")
        // Semicircle of diameter 100mm -> arc length = 50 * PI ~= 157.08mm
        assertEquals(157.08, job.totalCutLengthMm, 2.0)
        assertTrue(job.totalEngraveLengthMm > 100.0)
    }
}
