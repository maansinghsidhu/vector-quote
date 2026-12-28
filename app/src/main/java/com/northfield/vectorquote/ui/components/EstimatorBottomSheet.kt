package com.northfield.vectorquote.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.vectorquote.R
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.domain.MachinePreset
import com.northfield.vectorquote.domain.MaterialPreset
import com.northfield.vectorquote.ui.VectorWorkbenchUiState
import com.northfield.vectorquote.ui.theme.TabularMonoLarge
import com.northfield.vectorquote.ui.theme.TabularMonoMedium
import com.northfield.vectorquote.ui.theme.TabularMonoSmall
import java.util.Locale

@Composable
fun EstimatorBottomSheet(
    state: VectorWorkbenchUiState,
    onToggleExpanded: (Boolean) -> Unit,
    onSelectTab: (Int) -> Unit,
    onToggleKerf: () -> Unit,
    onSelectSample: (String) -> Unit,
    onOpenImportSheet: () -> Unit,
    onSelectMachine: (MachinePreset) -> Unit,
    onUpdateFeed: (Double) -> Unit,
    onUpdateAccel: (Double) -> Unit,
    onUpdatePierceDelay: (Double) -> Unit,
    onUpdateShopRate: (Double) -> Unit,
    onSelectMaterial: (MaterialPreset) -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onUpdateSetupFee: (Double) -> Unit,
    onUpdateMargin: (Double) -> Unit,
    onToggleBatchNesting: () -> Unit,
    onSaveQuote: () -> Unit,
    onShareText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCleanedDxf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .animateContentSize(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LiveQuoteHeaderBar(state = state, onToggleExpanded = onToggleExpanded)
            if (state.sheetExpanded) {
                ExpandedEstimatorBody(
                    state = state,
                    onSelectTab = onSelectTab,
                    onToggleKerf = onToggleKerf,
                    onSelectSample = onSelectSample,
                    onOpenImportSheet = onOpenImportSheet,
                    onSelectMachine = onSelectMachine,
                    onUpdateFeed = onUpdateFeed,
                    onUpdateAccel = onUpdateAccel,
                    onUpdatePierceDelay = onUpdatePierceDelay,
                    onUpdateShopRate = onUpdateShopRate,
                    onSelectMaterial = onSelectMaterial,
                    onUpdateQuantity = onUpdateQuantity,
                    onUpdateSetupFee = onUpdateSetupFee,
                    onUpdateMargin = onUpdateMargin,
                    onToggleBatchNesting = onToggleBatchNesting,
                    onSaveQuote = onSaveQuote,
                    onShareText = onShareText,
                    onExportCsv = onExportCsv,
                    onExportPdf = onExportPdf,
                    onExportCleanedDxf = onExportCleanedDxf,
                )
            }
        }
    }
}

@Composable
private fun LiveQuoteHeaderBar(
    state: VectorWorkbenchUiState,
    onToggleExpanded: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.hud_unit_price),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(Locale.US, "$%.2f", state.breakdown.unitSellPrice),
                style = TabularMonoLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("tv_unit_price"),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.hud_machine_time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(Locale.US, "%.2f min", state.breakdown.totalMachineMinutes),
                style = TabularMonoMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("tv_machine_time"),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.hud_batch_total),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(Locale.US, "$%.2f", state.breakdown.batchTotalPrice),
                style = TabularMonoMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("tv_batch_total"),
            )
        }
        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpanded(!state.sheetExpanded)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_toggle_estimator"),
        ) {
            Icon(
                imageVector = if (state.sheetExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                contentDescription = stringResource(R.string.cd_expand_estimator),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (state.sheetExpanded) {
                    stringResource(R.string.action_collapse_estimator)
                } else {
                    stringResource(R.string.action_expand_estimator)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ExpandedEstimatorBody(
    state: VectorWorkbenchUiState,
    onSelectTab: (Int) -> Unit,
    onToggleKerf: () -> Unit,
    onSelectSample: (String) -> Unit,
    onOpenImportSheet: () -> Unit,
    onSelectMachine: (MachinePreset) -> Unit,
    onUpdateFeed: (Double) -> Unit,
    onUpdateAccel: (Double) -> Unit,
    onUpdatePierceDelay: (Double) -> Unit,
    onUpdateShopRate: (Double) -> Unit,
    onSelectMaterial: (MaterialPreset) -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onUpdateSetupFee: (Double) -> Unit,
    onUpdateMargin: (Double) -> Unit,
    onToggleBatchNesting: () -> Unit,
    onSaveQuote: () -> Unit,
    onShareText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCleanedDxf: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        TabRow(selectedTabIndex = state.estimatorTab) {
            Tab(
                selected = state.estimatorTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier.testTag("tab_geometry"),
                text = {
                    Text(
                        stringResource(R.string.tab_geometry),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            Tab(
                selected = state.estimatorTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier.testTag("tab_machine"),
                text = {
                    Text(
                        stringResource(R.string.tab_machine),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            Tab(
                selected = state.estimatorTab == 2,
                onClick = { onSelectTab(2) },
                modifier = Modifier.testTag("tab_quote"),
                text = {
                    Text(
                        stringResource(R.string.tab_quote),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.estimatorTab) {
                0 -> GeometryTabContent(state, onToggleKerf, onSelectSample, onOpenImportSheet)
                1 -> MachineTabContent(
                    state,
                    onSelectMachine,
                    onUpdateFeed,
                    onUpdateAccel,
                    onUpdatePierceDelay,
                    onUpdateShopRate,
                )
                else -> QuoteTabContent(
                    state,
                    onSelectMaterial,
                    onUpdateQuantity,
                    onUpdateSetupFee,
                    onUpdateMargin,
                    onToggleBatchNesting,
                    onSaveQuote,
                    onShareText,
                    onExportCsv,
                    onExportPdf,
                    onExportCleanedDxf,
                )
            }
        }
    }
}

@Composable
private fun GeometryTabContent(
    state: VectorWorkbenchUiState,
    onToggleKerf: () -> Unit,
    onSelectSample: (String) -> Unit,
    onOpenImportSheet: () -> Unit,
) {
    val unit = state.preferences.displayUnit
    Text(stringResource(R.string.section_vector_health), style = MaterialTheme.typography.titleMedium)
    ContourHealthCard(state = state, onToggleKerf = onToggleKerf)

    Text(stringResource(R.string.section_layers), style = MaterialTheme.typography.titleMedium)
    for (layer in state.job.layerSummaries) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = layer.layerName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.label_layer_stats, layer.entityCount, layer.pierceCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatLength(layer.totalLengthMm, unit, unit.mmPerUnit),
                    style = TabularMonoMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    Text(stringResource(R.string.section_quick_samples), style = MaterialTheme.typography.titleMedium)
    SampleButtonsRow(onSelectSample = onSelectSample, onOpenImportSheet = onOpenImportSheet)
}

@Composable
private fun ContourHealthCard(
    state: VectorWorkbenchUiState,
    onToggleKerf: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.label_kerf_comp), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(R.string.label_kerf_value, state.selectedMachine.kerfWidthMm),
                        style = TabularMonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.quoteParams.kerfCompensationEnabled,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleKerf()
                    },
                    modifier = Modifier.testTag("switch_kerf_comp"),
                )
            }
            Text(
                text = if (state.job.openLoopCount == 0) {
                    stringResource(R.string.label_open_loops_ok)
                } else {
                    stringResource(R.string.warning_open_loops, state.job.openLoopCount)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.job.openLoopCount == 0) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
            if (state.job.duplicateSegmentCount > 0) {
                Text(
                    text = stringResource(R.string.warning_duplicates, state.job.duplicateSegmentCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SampleButtonsRow(
    onSelectSample: (String) -> Unit,
    onOpenImportSheet: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onSelectSample("flange") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sample_flange"),
        ) {
            Text(stringResource(R.string.sample_flange))
        }
        OutlinedButton(
            onClick = { onSelectSample("gusset") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sample_gusset"),
        ) {
            Text(stringResource(R.string.sample_gusset))
        }
        OutlinedButton(
            onClick = { onSelectSample("panel") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sample_panel"),
        ) {
            Text(stringResource(R.string.sample_panel))
        }
        Button(
            onClick = onOpenImportSheet,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_open_file"),
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_import_dxf_svg))
        }
    }
}

@Composable
private fun MachineTabContent(
    state: VectorWorkbenchUiState,
    onSelectMachine: (MachinePreset) -> Unit,
    onUpdateFeed: (Double) -> Unit,
    onUpdateAccel: (Double) -> Unit,
    onUpdatePierceDelay: (Double) -> Unit,
    onUpdateShopRate: (Double) -> Unit,
) {
    Text(stringResource(R.string.section_machine_preset), style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (preset in state.machinePresets) {
            FilterChip(
                selected = preset.id == state.selectedMachine.id,
                onClick = { onSelectMachine(preset) },
                label = { Text(preset.name, maxLines = 1) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }

    Text(stringResource(R.string.section_kinematics), style = MaterialTheme.typography.titleMedium)
    KinematicsSliderRow(
        label = stringResource(R.string.label_cut_feed),
        valueText = String.format(Locale.US, "%.0f", state.selectedMachine.cutFeedMmPerMin),
        value = state.selectedMachine.cutFeedMmPerMin.toFloat(),
        range = 300f..8000f,
        onValueChange = { onUpdateFeed(it.toDouble()) },
    )
    KinematicsSliderRow(
        label = stringResource(R.string.label_acceleration),
        valueText = String.format(Locale.US, "%.0f", state.selectedMachine.accelerationMmPerSec2),
        value = state.selectedMachine.accelerationMmPerSec2.toFloat(),
        range = 300f..6000f,
        onValueChange = { onUpdateAccel(it.toDouble()) },
    )
    KinematicsSliderRow(
        label = stringResource(R.string.label_pierce_delay),
        valueText = String.format(Locale.US, "%.2f s", state.selectedMachine.pierceDelaySeconds),
        value = state.selectedMachine.pierceDelaySeconds.toFloat(),
        range = 0f..4f,
        onValueChange = { onUpdatePierceDelay(it.toDouble()) },
    )
    KinematicsSliderRow(
        label = stringResource(R.string.label_shop_rate),
        valueText = String.format(Locale.US, "$%.0f/hr", state.selectedMachine.shopHourlyRate),
        value = state.selectedMachine.shopHourlyRate.toFloat(),
        range = 25f..250f,
        onValueChange = { onUpdateShopRate(it.toDouble()) },
    )

    Text(stringResource(R.string.section_time_breakdown), style = MaterialTheme.typography.titleMedium)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricRow(stringResource(R.string.label_time_cut), state.breakdown.cutMinutes)
            MetricRow(stringResource(R.string.label_time_engrave), state.breakdown.engraveMinutes)
            MetricRow(stringResource(R.string.label_time_drill), state.breakdown.drillMinutes)
            MetricRow(stringResource(R.string.label_time_rapid), state.breakdown.rapidMinutes)
            MetricRow(stringResource(R.string.label_time_pierce), state.breakdown.pierceMinutes)
        }
    }
}

@Composable
private fun QuoteTabContent(
    state: VectorWorkbenchUiState,
    onSelectMaterial: (MaterialPreset) -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onUpdateSetupFee: (Double) -> Unit,
    onUpdateMargin: (Double) -> Unit,
    onToggleBatchNesting: () -> Unit,
    onSaveQuote: () -> Unit,
    onShareText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCleanedDxf: () -> Unit,
) {
    Text(stringResource(R.string.section_material_spec), style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (mat in state.materialPresets) {
            FilterChip(
                selected = mat.id == state.selectedMaterial.id,
                onClick = { onSelectMaterial(mat) },
                label = { Text(mat.name, maxLines = 1) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }

    Text(stringResource(R.string.section_pricing_controls), style = MaterialTheme.typography.titleMedium)
    QuantityStepperRow(quantity = state.quoteParams.quantity, onUpdateQuantity = onUpdateQuantity)
    KinematicsSliderRow(
        label = stringResource(R.string.label_setup_fee),
        valueText = String.format(Locale.US, "$%.0f", state.quoteParams.setupFee),
        value = state.quoteParams.setupFee.toFloat(),
        range = 0f..150f,
        onValueChange = { onUpdateSetupFee(it.toDouble()) },
    )
    KinematicsSliderRow(
        label = stringResource(R.string.label_margin_pct),
        valueText = String.format(Locale.US, "%.0f%%", state.quoteParams.marginPercent),
        value = state.quoteParams.marginPercent.toFloat(),
        range = 0f..120f,
        onValueChange = { onUpdateMargin(it.toDouble()) },
    )
    BatchNestingCard(state = state, onToggleBatchNesting = onToggleBatchNesting)

    Text(stringResource(R.string.section_cost_breakdown), style = MaterialTheme.typography.titleMedium)
    CostBreakdownCard(state = state)

    QuoteActionButtonsRow(
        isProUnlocked = state.billingState.isProUnlocked,
        onSaveQuote = onSaveQuote,
        onShareText = onShareText,
        onExportCsv = onExportCsv,
        onExportPdf = onExportPdf,
        onExportCleanedDxf = onExportCleanedDxf,
    )
}

@Composable
private fun QuantityStepperRow(quantity: Int, onUpdateQuantity: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.label_quantity),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onUpdateQuantity(-1) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_qty_minus"),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.cd_decrease_qty))
            }
            Text(
                text = quantity.toString(),
                style = TabularMonoLarge,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .testTag("tv_quantity"),
            )
            IconButton(
                onClick = { onUpdateQuantity(1) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_qty_plus"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_increase_qty))
            }
        }
    }
}

@Composable
private fun BatchNestingCard(state: VectorWorkbenchUiState, onToggleBatchNesting: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.label_batch_nesting), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(
                        R.string.label_nesting_summary,
                        state.breakdown.batchNesting.partsPerSheet,
                        state.breakdown.batchNesting.sheetsRequired,
                        state.breakdown.batchNesting.sheetUtilizationPercent,
                    ),
                    style = TabularMonoSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.quoteParams.useBatchNesting,
                onCheckedChange = { onToggleBatchNesting() },
                modifier = Modifier.testTag("switch_batch_nesting"),
            )
        }
    }
}

@Composable
private fun CostBreakdownCard(state: VectorWorkbenchUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CurrencyRow(stringResource(R.string.label_cost_machine), state.breakdown.machineRuntimeCost)
            CurrencyRow(stringResource(R.string.label_cost_consumables), state.breakdown.consumablesCost)
            CurrencyRow(stringResource(R.string.label_cost_material), state.breakdown.materialCostPerPart)
            CurrencyRow(stringResource(R.string.label_cost_setup), state.breakdown.setupFeePerPart)
            CurrencyRow(stringResource(R.string.label_gross_profit), state.breakdown.grossProfitTotal)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuoteActionButtonsRow(
    isProUnlocked: Boolean,
    onSaveQuote: () -> Unit,
    onShareText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCleanedDxf: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Button(
            onClick = onSaveQuote,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_save_quote"),
        ) {
            Icon(Icons.Outlined.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_save_quote))
        }
        OutlinedButton(
            onClick = onShareText,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_share_text"),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_share_text))
        }
        OutlinedButton(
            onClick = onExportCsv,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_csv"),
        ) {
            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_export_csv))
        }
        Button(
            onClick = onExportPdf,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_pdf"),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_export_pdf))
            if (!isProUnlocked) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
        OutlinedButton(
            onClick = onExportCleanedDxf,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_dxf"),
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_export_dxf))
        }
    }
}

@Composable
private fun KinematicsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(text = valueText, style = TabularMonoMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun MetricRow(label: String, minutes: Double) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Text(text = String.format(Locale.US, "%.2f min", minutes), style = TabularMonoMedium)
    }
}

@Composable
private fun CurrencyRow(label: String, usd: Double) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Text(text = String.format(Locale.US, "$%.2f", usd), style = TabularMonoMedium)
    }
}

private fun formatLength(mm: Double, unit: LengthUnit, mmPerUnit: Double): String =
    String.format(Locale.US, "%.1f %s", mm / mmPerUnit, unit.label)
