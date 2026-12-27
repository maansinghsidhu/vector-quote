package com.northfield.vectorquote.domain

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt

object QuoteCalculator {

    fun calculate(
        job: ParsedVectorJob,
        machine: MachinePreset,
        material: MaterialPreset,
        params: QuoteParameters,
    ): QuoteBreakdown {
        val quantity = params.quantity.coerceAtLeast(1)
        val closedCutLoops = job.contours.count {
            it.layerType == VectorLayerType.CUT && it.isClosed
        }
        val kerfExtraMm = if (params.kerfCompensationEnabled) {
            closedCutLoops * PI * machine.kerfWidthMm
        } else {
            0.0
        }
        val kerfAdjustedCutMm = job.totalCutLengthMm + kerfExtraMm

        val cutSeconds = computeContoursMotionSeconds(
            contours = job.contours.filter { it.layerType == VectorLayerType.CUT },
            feedMmPerMin = machine.cutFeedMmPerMin,
            accelMmPerSec2 = machine.accelerationMmPerSec2,
            kerfMultiplier = if (job.totalCutLengthMm > 0.0) {
                kerfAdjustedCutMm / job.totalCutLengthMm
            } else {
                1.0
            },
        )
        val engraveSeconds = computeContoursMotionSeconds(
            contours = job.contours.filter { it.layerType == VectorLayerType.ENGRAVE },
            feedMmPerMin = machine.engraveFeedMmPerMin,
            accelMmPerSec2 = machine.accelerationMmPerSec2,
            kerfMultiplier = 1.0,
        )
        val drillSeconds = job.drillHoleCount * machine.drillCycleSeconds.coerceAtLeast(0.0)

        var rapidDistanceMm = 0.0
        var rapidSeconds = 0.0
        var cursor = Point2D(0.0, 0.0)
        for (contour in job.contours.filter { it.layerType != VectorLayerType.CONSTRUCTION }) {
            val d = cursor.distanceTo(contour.startPoint)
            rapidDistanceMm += d
            rapidSeconds += trapezoidalSeconds(
                distanceMm = d,
                maxVelocityMmPerSec = (machine.rapidRateMmPerMin / 60.0).coerceAtLeast(1.0),
                accelMmPerSec2 = machine.accelerationMmPerSec2.coerceAtLeast(1.0),
            )
            cursor = contour.endPoint
        }

        val pierceSeconds = job.pierceCount * machine.pierceDelaySeconds.coerceAtLeast(0.0)

        val cutMin = cutSeconds / 60.0
        val engraveMin = engraveSeconds / 60.0
        val drillMin = drillSeconds / 60.0
        val rapidMin = rapidSeconds / 60.0
        val pierceMin = pierceSeconds / 60.0
        val totalMin = cutMin + engraveMin + drillMin + rapidMin + pierceMin

        val machineRuntimeCost = (totalMin / 60.0) * machine.shopHourlyRate
        val consumablesCost = ((cutMin + engraveMin) / 60.0) * machine.gasPowerPerHour +
            job.pierceCount * machine.pierceConsumableCost +
            ((kerfAdjustedCutMm + job.totalEngraveLengthMm) / 1000.0) * machine.bitWearPerMeter

        val nesting = computeBatchNesting(
            partWidthMm = job.widthMm + machine.kerfWidthMm,
            partHeightMm = job.heightMm + machine.kerfWidthMm,
            material = material,
            quantity = quantity,
            spacingMm = params.partSpacingMm.coerceAtLeast(0.0),
        )

        val singlePartAreaM2 =
            ((job.widthMm + params.partSpacingMm) * (job.heightMm + params.partSpacingMm)) / 1_000_000.0
        val singlePartMatCost = singlePartAreaM2 * material.costPerSqMeter *
            (1.0 + material.scrapFactorPercent / 100.0)
        val materialCostPerPart = if (params.useBatchNesting) {
            nesting.totalSheetAreaCost / quantity.toDouble()
        } else {
            singlePartMatCost
        }

        val setupFeePerPart = params.setupFee.coerceAtLeast(0.0) / quantity.toDouble()
        val unitCost = machineRuntimeCost + consumablesCost + materialCostPerPart + setupFeePerPart
        val marginMultiplier = 1.0 + (params.marginPercent.coerceIn(0.0, 500.0) / 100.0)
        val unitSellPrice = unitCost * marginMultiplier
        val batchTotalPrice = unitSellPrice * quantity
        val grossProfitTotal = (unitSellPrice - unitCost) * quantity

        return QuoteBreakdown(
            cutLengthMm = job.totalCutLengthMm,
            kerfCompensatedCutLengthMm = kerfAdjustedCutMm,
            engraveLengthMm = job.totalEngraveLengthMm,
            rapidTravelMm = rapidDistanceMm,
            cutMinutes = cutMin,
            engraveMinutes = engraveMin,
            drillMinutes = drillMin,
            rapidMinutes = rapidMin,
            pierceMinutes = pierceMin,
            totalMachineMinutes = totalMin,
            machineRuntimeCost = machineRuntimeCost,
            consumablesCost = consumablesCost,
            materialCostPerPart = materialCostPerPart,
            setupFeePerPart = setupFeePerPart,
            unitCost = unitCost,
            unitSellPrice = unitSellPrice,
            batchTotalPrice = batchTotalPrice,
            grossProfitTotal = grossProfitTotal,
            batchNesting = nesting,
        )
    }

    internal fun trapezoidalSeconds(
        distanceMm: Double,
        maxVelocityMmPerSec: Double,
        accelMmPerSec2: Double,
    ): Double {
        if (distanceMm <= 0.0) return 0.0
        val v = maxVelocityMmPerSec.coerceAtLeast(0.1)
        val a = accelMmPerSec2.coerceAtLeast(1.0)
        val accelDist = (v * v) / (2.0 * a)
        return if (distanceMm >= 2.0 * accelDist) {
            (2.0 * v / a) + (distanceMm - 2.0 * accelDist) / v
        } else {
            2.0 * sqrt(distanceMm / a)
        }
    }

    private fun computeContoursMotionSeconds(
        contours: List<ContourLoop>,
        feedMmPerMin: Double,
        accelMmPerSec2: Double,
        kerfMultiplier: Double,
    ): Double {
        val vFeed = (feedMmPerMin / 60.0).coerceAtLeast(0.5)
        val accel = accelMmPerSec2.coerceAtLeast(1.0)
        var totalSeconds = 0.0

        for (contour in contours) {
            val segs = contour.segments
            for (i in segs.indices) {
                val seg = segs[i]
                totalSeconds += trapezoidalSeconds(seg.lengthMm * kerfMultiplier, vFeed, accel)
                if (i + 1 < segs.size) {
                    val cornerPenalty = cornerSlowdownSeconds(seg, segs[i + 1], vFeed, accel)
                    totalSeconds += cornerPenalty
                }
            }
        }
        return totalSeconds
    }

    private fun cornerSlowdownSeconds(
        a: VectorSegment,
        b: VectorSegment,
        vFeed: Double,
        accel: Double,
    ): Double {
        val ax = a.end.x - a.start.x
        val ay = a.end.y - a.start.y
        val bx = b.end.x - b.start.x
        val by = b.end.y - b.start.y
        val magA = kotlin.math.hypot(ax, ay)
        val magB = kotlin.math.hypot(bx, by)
        if (magA <= 1e-4 || magB <= 1e-4) return 0.0
        val dot = ((ax * bx + ay * by) / (magA * magB)).coerceIn(-1.0, 1.0)
        // Sharp corner (< 135 deg, cos < -0.707 or cos < 0.707) forces decel/accel dwell
        return if (dot < cos(Math.toRadians(45.0))) {
            (1.0 - dot) * 0.12 * (vFeed / accel).coerceAtLeast(0.02)
        } else {
            0.0
        }
    }

    fun computeBatchNesting(
        partWidthMm: Double,
        partHeightMm: Double,
        material: MaterialPreset,
        quantity: Int,
        spacingMm: Double,
    ): BatchNestingResult {
        val safeW = max(partWidthMm + spacingMm, 1.0)
        val safeH = max(partHeightMm + spacingMm, 1.0)
        val sheetW = material.defaultSheetWidthMm.coerceAtLeast(100.0)
        val sheetH = material.defaultSheetHeightMm.coerceAtLeast(100.0)

        val cols0 = (sheetW / safeW).toInt()
        val rows0 = (sheetH / safeH).toInt()
        val cap0 = max(1, cols0 * rows0)

        val cols90 = (sheetW / safeH).toInt()
        val rows90 = (sheetH / safeW).toInt()
        val cap90 = max(1, cols90 * rows90)

        val rotated = cap90 > cap0
        val perSheet = max(cap0, cap90)
        val sheetsRequired = max(1, ceil(quantity.toDouble() / perSheet.toDouble()).toInt())
        val sheetAreaM2 = (sheetW * sheetH) / 1_000_000.0
        val partAreaMm2 = max(partWidthMm * partHeightMm, 1.0)
        val partsOnSheets = minOf(quantity, perSheet)
        val utilization = ((partsOnSheets * partAreaMm2) / (sheetW * sheetH) * 100.0).coerceIn(0.0, 100.0)
        val fullSheetCost = sheetAreaM2 * material.costPerSqMeter * sheetsRequired

        return BatchNestingResult(
            partsPerSheet = perSheet,
            sheetsRequired = sheetsRequired,
            sheetUtilizationPercent = utilization,
            rotatedParts = rotated,
            totalSheetAreaCost = fullSheetCost,
        )
    }
}
