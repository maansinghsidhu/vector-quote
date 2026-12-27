package com.northfield.vectorquote.domain

import kotlinx.serialization.Serializable

@Serializable
enum class VectorFormat {
    DXF,
    SVG,
}

@Serializable
enum class LengthUnit(val label: String, val mmPerUnit: Double) {
    MM("mm", 1.0),
    INCH("in", 25.4),
}

@Serializable
enum class VectorLayerType {
    CUT,
    ENGRAVE,
    DRILL,
    CONSTRUCTION,
}

@Serializable
data class Point2D(
    val x: Double,
    val y: Double,
) {
    fun distanceTo(other: Point2D): Double {
        val dx = other.x - x
        val dy = other.y - y
        return kotlin.math.hypot(dx, dy)
    }
}

@Serializable
data class VectorSegment(
    val id: Int,
    val start: Point2D,
    val end: Point2D,
    val lengthMm: Double,
    val layer: String,
    val layerType: VectorLayerType,
    val entityType: String,
)

@Serializable
data class ContourLoop(
    val id: Int,
    val segments: List<VectorSegment>,
    val isClosed: Boolean,
    val gapMm: Double,
    val perimeterMm: Double,
    val startPoint: Point2D,
    val endPoint: Point2D,
    val layer: String,
    val layerType: VectorLayerType,
    val pierceOrder: Int,
)

@Serializable
data class LayerSummary(
    val layerName: String,
    val layerType: VectorLayerType,
    val entityCount: Int,
    val totalLengthMm: Double,
    val pierceCount: Int,
    val openLoopCount: Int,
)

@Serializable
data class ParsedVectorJob(
    val sourceName: String,
    val format: VectorFormat,
    val detectedUnit: LengthUnit,
    val segments: List<VectorSegment>,
    val contours: List<ContourLoop>,
    val layerSummaries: List<LayerSummary>,
    val openLoopCount: Int,
    val duplicateSegmentCount: Int,
    val pierceCount: Int,
    val drillHoleCount: Int,
    val totalCutLengthMm: Double,
    val totalEngraveLengthMm: Double,
    val boundsMinX: Double,
    val boundsMinY: Double,
    val boundsMaxX: Double,
    val boundsMaxY: Double,
    val warnings: List<String> = emptyList(),
) {
    val widthMm: Double get() = (boundsMaxX - boundsMinX).coerceAtLeast(0.0)
    val heightMm: Double get() = (boundsMaxY - boundsMinY).coerceAtLeast(0.0)
}

@Serializable
enum class MachineKind {
    CO2_LASER,
    FIBER_LASER,
    CNC_ROUTER,
    PLASMA,
}

@Serializable
data class MachinePreset(
    val id: String,
    val name: String,
    val kind: MachineKind,
    val cutFeedMmPerMin: Double,
    val engraveFeedMmPerMin: Double,
    val rapidRateMmPerMin: Double,
    val accelerationMmPerSec2: Double,
    val pierceDelaySeconds: Double,
    val drillCycleSeconds: Double,
    val kerfWidthMm: Double,
    val shopHourlyRate: Double,
    val gasPowerPerHour: Double,
    val pierceConsumableCost: Double,
    val bitWearPerMeter: Double,
)

@Serializable
data class MaterialPreset(
    val id: String,
    val name: String,
    val thicknessMm: Double,
    val costPerSqMeter: Double,
    val defaultSheetWidthMm: Double,
    val defaultSheetHeightMm: Double,
    val scrapFactorPercent: Double,
)

@Serializable
data class QuoteParameters(
    val quantity: Int = 1,
    val kerfCompensationEnabled: Boolean = true,
    val setupFee: Double = 18.0,
    val marginPercent: Double = 32.0,
    val partSpacingMm: Double = 4.0,
    val useBatchNesting: Boolean = false,
)

@Serializable
data class BatchNestingResult(
    val partsPerSheet: Int,
    val sheetsRequired: Int,
    val sheetUtilizationPercent: Double,
    val rotatedParts: Boolean,
    val totalSheetAreaCost: Double,
)

@Serializable
data class QuoteBreakdown(
    val cutLengthMm: Double,
    val kerfCompensatedCutLengthMm: Double,
    val engraveLengthMm: Double,
    val rapidTravelMm: Double,
    val cutMinutes: Double,
    val engraveMinutes: Double,
    val drillMinutes: Double,
    val rapidMinutes: Double,
    val pierceMinutes: Double,
    val totalMachineMinutes: Double,
    val machineRuntimeCost: Double,
    val consumablesCost: Double,
    val materialCostPerPart: Double,
    val setupFeePerPart: Double,
    val unitCost: Double,
    val unitSellPrice: Double,
    val batchTotalPrice: Double,
    val grossProfitTotal: Double,
    val batchNesting: BatchNestingResult,
)

@Serializable
data class AiBlueprintEstimate(
    val partName: String,
    val widthMm: Double,
    val heightMm: Double,
    val estimatedPerimeterMm: Double,
    val holeCount: Int,
    val materialGrade: String,
    val thicknessMm: Double,
    val recommendedProcess: String,
    val toleranceNotes: String,
    val confidenceLabel: String,
    val isOfflinePreview: Boolean = false,
)
