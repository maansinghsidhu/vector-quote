package com.northfield.vectorquote.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.vectorquote.R
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.ui.ActiveModalSheet
import com.northfield.vectorquote.ui.LayerFilter
import com.northfield.vectorquote.ui.VectorQuoteViewModel
import com.northfield.vectorquote.ui.components.EstimatorBottomSheet
import com.northfield.vectorquote.ui.components.VectorCadCanvas
import com.northfield.vectorquote.ui.theme.TabularMonoMedium
import com.northfield.vectorquote.ui.theme.TabularMonoSmall
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VectorWorkbenchScreen(viewModel: VectorQuoteViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed Spatial Pan/Zoom Vector CAD Canvas
            VectorCadCanvas(
                job = state.job,
                contours = viewModel.filteredContours(),
                showPierceOrder = state.showPierceOrder,
                animateToolpath = state.animateToolpath,
                fitTrigger = state.fitCanvasTrigger,
                modifier = Modifier.fillMaxSize(),
            )

            // Floating CAD Top Toolbar + HUD
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.job.sourceName,
                                style = TabularMonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("tv_part_name"),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = viewModel::toggleDisplayUnit,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_unit_toggle"),
                            ) {
                                Text(
                                    text = if (state.preferences.displayUnit == LengthUnit.MM) {
                                        stringResource(R.string.unit_mm)
                                    } else {
                                        stringResource(R.string.unit_inch)
                                    },
                                    style = TabularMonoMedium,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openModal(ActiveModalSheet.IMPORT) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_import"),
                            ) {
                                Icon(
                                    Icons.Outlined.FolderOpen,
                                    contentDescription = stringResource(R.string.cd_import_vector),
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openModal(ActiveModalSheet.AI_SKETCH) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_ai_sketch"),
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_ai_sketch),
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openModal(ActiveModalSheet.HISTORY) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_history"),
                            ) {
                                Icon(
                                    Icons.Outlined.History,
                                    contentDescription = stringResource(R.string.cd_saved_quotes),
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openModal(ActiveModalSheet.SETTINGS) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_settings"),
                            ) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                )
                            }
                        }
                    }
                }

                // Telemetry & Open-Contour Warning HUD
                val unit = state.preferences.displayUnit
                val div = unit.mmPerUnit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        tonalElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1f × %.1f %s",
                                    state.job.widthMm / div,
                                    state.job.heightMm / div,
                                    unit.label,
                                ),
                                style = TabularMonoSmall,
                                modifier = Modifier.testTag("tv_part_dimensions"),
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1f %s · %dP",
                                    state.breakdown.kerfCompensatedCutLengthMm / div,
                                    unit.label,
                                    state.job.pierceCount,
                                ),
                                style = TabularMonoSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("tv_cut_summary"),
                            )
                        }
                    }

                    if (state.job.openLoopCount > 0) {
                        AssistChip(
                            onClick = viewModel::toggleHighlightOpenLoops,
                            label = {
                                Text(
                                    text = stringResource(R.string.warning_open_loops, state.job.openLoopCount),
                                    style = TabularMonoSmall,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_open_loops"),
                        )
                    }

                    AssistChip(
                        onClick = { viewModel.openModal(ActiveModalSheet.PAYWALL) },
                        label = {
                            Text(
                                text = if (state.billingState.isProUnlocked) {
                                    stringResource(R.string.badge_pro)
                                } else {
                                    stringResource(R.string.badge_free)
                                },
                                style = TabularMonoSmall,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_pro_badge"),
                    )
                }
            }

            // Bottom Dock: Layer Chips + Fit FAB + Slide-Up Estimator Sheet
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = state.layerFilter == LayerFilter.ALL && !state.highlightOpenLoopsOnly,
                            onClick = { viewModel.setLayerFilter(LayerFilter.ALL) },
                            label = { Text(stringResource(R.string.filter_all)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_filter_all"),
                        )
                        FilterChip(
                            selected = state.layerFilter == LayerFilter.CUT,
                            onClick = { viewModel.setLayerFilter(LayerFilter.CUT) },
                            label = { Text(stringResource(R.string.filter_cut)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_filter_cut"),
                        )
                        FilterChip(
                            selected = state.layerFilter == LayerFilter.ENGRAVE,
                            onClick = { viewModel.setLayerFilter(LayerFilter.ENGRAVE) },
                            label = { Text(stringResource(R.string.filter_engrave)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_filter_engrave"),
                        )
                        FilterChip(
                            selected = state.layerFilter == LayerFilter.DRILL,
                            onClick = { viewModel.setLayerFilter(LayerFilter.DRILL) },
                            label = { Text(stringResource(R.string.filter_drill)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_filter_drill"),
                        )
                        FilterChip(
                            selected = state.showPierceOrder,
                            onClick = viewModel::togglePierceOrder,
                            label = { Text(stringResource(R.string.chip_pierce_order)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_pierce_order"),
                        )
                        FilterChip(
                            selected = state.animateToolpath,
                            onClick = viewModel::toggleAnimateToolpath,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (state.animateToolpath) {
                                        Icons.Outlined.Stop
                                    } else {
                                        Icons.Outlined.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(stringResource(R.string.chip_animate_path)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    FilledTonalIconButton(
                        onClick = viewModel::triggerFitCanvas,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_fit_canvas"),
                    ) {
                        Icon(
                            Icons.Outlined.CenterFocusStrong,
                            contentDescription = stringResource(R.string.cd_fit_canvas),
                        )
                    }
                }

                EstimatorBottomSheet(
                    state = state,
                    onToggleExpanded = viewModel::setSheetExpanded,
                    onSelectTab = viewModel::setEstimatorTab,
                    onToggleKerf = viewModel::toggleKerfCompensation,
                    onSelectSample = viewModel::loadSamplePart,
                    onOpenImportSheet = { viewModel.openModal(ActiveModalSheet.IMPORT) },
                    onSelectMachine = viewModel::selectMachine,
                    onUpdateFeed = viewModel::updateMachineFeed,
                    onUpdateAccel = viewModel::updateMachineAccel,
                    onUpdatePierceDelay = viewModel::updatePierceDelay,
                    onUpdateShopRate = viewModel::updateShopHourlyRate,
                    onSelectMaterial = viewModel::selectMaterial,
                    onUpdateQuantity = viewModel::updateQuantity,
                    onUpdateSetupFee = viewModel::updateSetupFee,
                    onUpdateMargin = viewModel::updateMarginPercent,
                    onToggleBatchNesting = viewModel::toggleBatchNesting,
                    onSaveQuote = viewModel::saveCurrentQuote,
                    onShareText = viewModel::sharePlainTextQuote,
                    onExportCsv = viewModel::exportCsvQuote,
                    onExportPdf = viewModel::exportProPdfQuote,
                    onExportCleanedDxf = viewModel::exportProCleanedDxf,
                )
            }
        }
    }

    WorkbenchModalHost(state = state, viewModel = viewModel)
}
