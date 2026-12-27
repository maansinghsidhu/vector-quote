package com.northfield.vectorquote.domain

object SampleParts {
    const val FLANGE_BRACKET_NAME = "flange_bracket_140x95.dxf"
    const val GUSSET_OPEN_LOOP_NAME = "gusset_open_contour.dxf"
    const val CONTROL_PANEL_SVG_NAME = "control_panel_3layer.svg"

    val defaultMachinePresets: List<MachinePreset> = listOf(
        MachinePreset(
            id = "co2_laser_130w",
            name = "CO2 Laser 130W",
            kind = MachineKind.CO2_LASER,
            cutFeedMmPerMin = 1500.0,
            engraveFeedMmPerMin = 4800.0,
            rapidRateMmPerMin = 12000.0,
            accelerationMmPerSec2 = 1800.0,
            pierceDelaySeconds = 0.35,
            drillCycleSeconds = 0.8,
            kerfWidthMm = 0.22,
            shopHourlyRate = 75.0,
            gasPowerPerHour = 8.5,
            pierceConsumableCost = 0.02,
            bitWearPerMeter = 0.05,
        ),
        MachinePreset(
            id = "fiber_laser_3kw",
            name = "Fiber Laser 3kW",
            kind = MachineKind.FIBER_LASER,
            cutFeedMmPerMin = 4200.0,
            engraveFeedMmPerMin = 9000.0,
            rapidRateMmPerMin = 24000.0,
            accelerationMmPerSec2 = 4500.0,
            pierceDelaySeconds = 0.45,
            drillCycleSeconds = 0.6,
            kerfWidthMm = 0.16,
            shopHourlyRate = 120.0,
            gasPowerPerHour = 18.0,
            pierceConsumableCost = 0.05,
            bitWearPerMeter = 0.08,
        ),
        MachinePreset(
            id = "cnc_router_spindle",
            name = "CNC Router 3kW",
            kind = MachineKind.CNC_ROUTER,
            cutFeedMmPerMin = 2200.0,
            engraveFeedMmPerMin = 1800.0,
            rapidRateMmPerMin = 8000.0,
            accelerationMmPerSec2 = 900.0,
            pierceDelaySeconds = 1.2,
            drillCycleSeconds = 2.4,
            kerfWidthMm = 3.175,
            shopHourlyRate = 85.0,
            gasPowerPerHour = 4.5,
            pierceConsumableCost = 0.08,
            bitWearPerMeter = 0.28,
        ),
        MachinePreset(
            id = "cnc_plasma_65a",
            name = "CNC Plasma 65A",
            kind = MachineKind.PLASMA,
            cutFeedMmPerMin = 2800.0,
            engraveFeedMmPerMin = 3500.0,
            rapidRateMmPerMin = 15000.0,
            accelerationMmPerSec2 = 2200.0,
            pierceDelaySeconds = 0.85,
            drillCycleSeconds = 1.2,
            kerfWidthMm = 1.4,
            shopHourlyRate = 95.0,
            gasPowerPerHour = 14.0,
            pierceConsumableCost = 0.15,
            bitWearPerMeter = 0.18,
        ),
    )

    val defaultMaterialPresets: List<MaterialPreset> = listOf(
        MaterialPreset(
            id = "mild_steel_3mm",
            name = "Mild Steel A36 (3.0 mm)",
            thicknessMm = 3.0,
            costPerSqMeter = 42.0,
            defaultSheetWidthMm = 1220.0,
            defaultSheetHeightMm = 2440.0,
            scrapFactorPercent = 12.0,
        ),
        MaterialPreset(
            id = "alu_6061_3mm",
            name = "Aluminum 6061-T6 (3.0 mm)",
            thicknessMm = 3.0,
            costPerSqMeter = 68.0,
            defaultSheetWidthMm = 1220.0,
            defaultSheetHeightMm = 2440.0,
            scrapFactorPercent = 14.0,
        ),
        MaterialPreset(
            id = "stainless_304_2mm",
            name = "Stainless 304 (2.0 mm)",
            thicknessMm = 2.0,
            costPerSqMeter = 88.0,
            defaultSheetWidthMm = 1220.0,
            defaultSheetHeightMm = 2440.0,
            scrapFactorPercent = 15.0,
        ),
        MaterialPreset(
            id = "baltic_birch_6mm",
            name = "Baltic Birch Ply (6.0 mm)",
            thicknessMm = 6.0,
            costPerSqMeter = 24.0,
            defaultSheetWidthMm = 1525.0,
            defaultSheetHeightMm = 1525.0,
            scrapFactorPercent = 10.0,
        ),
        MaterialPreset(
            id = "cast_acrylic_5mm",
            name = "Cast Acrylic (5.0 mm)",
            thicknessMm = 5.0,
            costPerSqMeter = 52.0,
            defaultSheetWidthMm = 1220.0,
            defaultSheetHeightMm = 2440.0,
            scrapFactorPercent = 11.0,
        ),
    )

    val flangeBracketDxf: String = buildString {
        appendLine("0")
        appendLine("SECTION")
        appendLine("2")
        appendLine("HEADER")
        appendLine("9")
        appendLine("\$INSUNITS")
        appendLine("70")
        appendLine("4")
        appendLine("0")
        appendLine("ENDSEC")
        appendLine("0")
        appendLine("SECTION")
        appendLine("2")
        appendLine("ENTITIES")
        // Outer flange profile (chamfered rectangle 140 x 95 mm)
        appendLine("0\nLWPOLYLINE\n8\nCUT_OUTER\n90\n6\n70\n1")
        appendLine("10\n0.0\n20\n12.0")
        appendLine("10\n12.0\n20\n0.0")
        appendLine("10\n128.0\n20\n0.0")
        appendLine("10\n140.0\n20\n12.0")
        appendLine("10\n140.0\n20\n95.0")
        appendLine("10\n0.0\n20\n95.0")
        // Center bore circle
        appendLine("0\nCIRCLE\n8\nCUT_BORE\n10\n70.0\n20\n47.5\n40\n18.0")
        // 4 mounting bolt holes on DRILL layer
        appendLine("0\nCIRCLE\n8\nDRILL_HOLES\n10\n16.0\n20\n16.0\n40\n4.2")
        appendLine("0\nCIRCLE\n8\nDRILL_HOLES\n10\n124.0\n20\n16.0\n40\n4.2")
        appendLine("0\nCIRCLE\n8\nDRILL_HOLES\n10\n16.0\n20\n79.0\n40\n4.2")
        appendLine("0\nCIRCLE\n8\nDRILL_HOLES\n10\n124.0\n20\n79.0\n40\n4.2")
        // Part ID score mark on ENGRAVE layer
        appendLine("0\nLINE\n8\nENGRAVE_MARK\n10\n52.0\n20\n15.0\n11\n88.0\n21\n15.0")
        appendLine("0\nARC\n8\nENGRAVE_MARK\n10\n70.0\n20\n76.0\n40\n14.0\n50\n20.0\n51\n160.0")
        appendLine("0")
        appendLine("ENDSEC")
        appendLine("0")
        appendLine("EOF")
    }

    val gussetOpenLoopDxf: String = buildString {
        appendLine("0\nSECTION\n2\nHEADER\n9\n\$INSUNITS\n70\n4\n0\nENDSEC")
        appendLine("0\nSECTION\n2\nENTITIES")
        // Intentional 1.6mm open gap at bottom-left corner + 1 duplicate segment
        appendLine("0\nLINE\n8\nCUT\n10\n1.6\n20\n0.0\n11\n110.0\n21\n0.0")
        appendLine("0\nLINE\n8\nCUT\n10\n1.6\n20\n0.0\n11\n110.0\n21\n0.0")
        appendLine("0\nLINE\n8\nCUT\n10\n110.0\n20\n0.0\n11\n110.0\n21\n32.0")
        appendLine("0\nLINE\n8\nCUT\n10\n110.0\n20\n32.0\n11\n32.0\n21\n110.0")
        appendLine("0\nLINE\n8\nCUT\n10\n32.0\n20\n110.0\n11\n0.0\n21\n110.0")
        appendLine("0\nLINE\n8\nCUT\n10\n0.0\n20\n110.0\n11\n0.0\n21\n0.0")
        appendLine("0\nCIRCLE\n8\nDRILL\n10\n26.0\n20\n26.0\n40\n5.5")
        appendLine("0\nCIRCLE\n8\nDRILL\n10\n26.0\n20\n82.0\n40\n5.5")
        appendLine("0\nCIRCLE\n8\nDRILL\n10\n82.0\n20\n26.0\n40\n5.5")
        appendLine("0\nENDSEC\n0\nEOF")
    }

    val controlPanelSvg: String = """
        <svg xmlns="http://www.w3.org/2000/svg" width="180mm" height="110mm" viewBox="0 0 180 110">
          <g id="CUT_OUTER">
            <rect x="0" y="0" width="180" height="110" rx="8" ry="8" />
            <rect x="24" y="28" width="68" height="46" rx="3" ry="3" />
          </g>
          <g id="DRILL_MOUNT">
            <circle cx="10" cy="10" r="3.2" />
            <circle cx="170" cy="10" r="3.2" />
            <circle cx="10" cy="100" r="3.2" />
            <circle cx="170" cy="100" r="3.2" />
            <circle cx="132" cy="52" r="14" />
          </g>
          <g id="ENGRAVE_LEGEND">
            <path d="M 24 18 L 92 18 M 114 82 L 154 82" />
          </g>
        </svg>
    """.trimIndent()
}
