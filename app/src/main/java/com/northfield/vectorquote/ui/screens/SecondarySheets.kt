package com.northfield.vectorquote.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.vectorquote.R
import com.northfield.vectorquote.data.billing.ProPlanId
import com.northfield.vectorquote.data.local.SavedQuoteEntity
import com.northfield.vectorquote.data.local.ThemeMode
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.ui.ActiveModalSheet
import com.northfield.vectorquote.ui.VectorQuoteViewModel
import com.northfield.vectorquote.ui.VectorWorkbenchUiState
import com.northfield.vectorquote.ui.theme.TabularMonoMedium
import com.northfield.vectorquote.ui.theme.TabularMonoSmall
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun WorkbenchModalHost(
    state: VectorWorkbenchUiState,
    viewModel: VectorQuoteViewModel,
) {
    when (state.activeModal) {
        ActiveModalSheet.NONE -> Unit
        ActiveModalSheet.IMPORT -> ModalBottomSheet(onDismissRequest = viewModel::closeModal) {
            ImportVectorSheetContent(viewModel = viewModel)
        }
        ActiveModalSheet.AI_SKETCH -> ModalBottomSheet(onDismissRequest = viewModel::closeModal) {
            AiSketchSheetContent(state = state, viewModel = viewModel)
        }
        ActiveModalSheet.HISTORY -> ModalBottomSheet(onDismissRequest = viewModel::closeModal) {
            SavedQuotesSheetContent(state = state, viewModel = viewModel)
        }
        ActiveModalSheet.SETTINGS -> ModalBottomSheet(onDismissRequest = viewModel::closeModal) {
            SettingsSheetContent(state = state, viewModel = viewModel)
        }
        ActiveModalSheet.PAYWALL -> ModalBottomSheet(onDismissRequest = viewModel::closeModal) {
            PaywallSheetContent(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ImportVectorSheetContent(viewModel: VectorQuoteViewModel) {
    var rawPaste by remember { mutableStateOf("") }
    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.importVectorFromUri(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.sheet_import_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(R.string.sheet_import_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = {
                docLauncher.launch(
                    arrayOf(
                        "application/dxf",
                        "application/x-dxf",
                        "image/svg+xml",
                        "text/plain",
                        "application/octet-stream",
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_pick_dxf_file"),
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_import_dxf_svg))
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { viewModel.loadSamplePart("flange") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_modal_sample_flange"),
            ) {
                Text(stringResource(R.string.sample_flange))
            }
            OutlinedButton(
                onClick = { viewModel.loadSamplePart("gusset") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_modal_sample_gusset"),
            ) {
                Text(stringResource(R.string.sample_gusset))
            }
            OutlinedButton(
                onClick = { viewModel.loadSamplePart("panel") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_modal_sample_panel"),
            ) {
                Text(stringResource(R.string.sample_panel))
            }
        }

        OutlinedTextField(
            value = rawPaste,
            onValueChange = { rawPaste = it },
            label = { Text(stringResource(R.string.label_paste_vector)) },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { viewModel.parsePastedMarkup(rawPaste) },
            enabled = rawPaste.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.btn_parse_pasted))
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AiSketchSheetContent(
    state: VectorWorkbenchUiState,
    viewModel: VectorQuoteViewModel,
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        viewModel.setAiImageUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.sheet_ai_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(R.string.sheet_ai_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_pick_sketch_photo))
        }

        OutlinedTextField(
            value = state.aiRfqNotes,
            onValueChange = viewModel::updateAiRfqNotes,
            label = { Text(stringResource(R.string.label_rfq_notes)) },
            placeholder = { Text(stringResource(R.string.hint_rfq_notes)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_rfq_notes"),
        )

        Button(
            onClick = viewModel::runAiBlueprintAnalysis,
            enabled = !state.isAiAnalyzing,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_run_ai_analyze"),
        ) {
            if (state.isAiAnalyzing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_analyze_sketch))
        }

        state.aiEstimate?.let { est ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(est.partName, style = MaterialTheme.typography.titleMedium)
                        Badge {
                            Text(
                                text = if (est.isOfflinePreview) {
                                    stringResource(R.string.ai_offline_badge)
                                } else {
                                    stringResource(R.string.ai_live_badge)
                                },
                            )
                        }
                    }
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.0f x %.0f mm · %d holes · %.0f mm perim",
                            est.widthMm,
                            est.heightMm,
                            est.holeCount,
                            est.estimatedPerimeterMm,
                        ),
                        style = TabularMonoSmall,
                    )
                    Text(
                        text = "${est.materialGrade} (${est.thicknessMm} mm) · ${est.recommendedProcess}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = est.toleranceNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = viewModel::applyAiEstimateToWorkbench,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_apply_ai_quote"),
                    ) {
                        Text(stringResource(R.string.btn_apply_ai_quote))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SavedQuotesSheetContent(
    state: VectorWorkbenchUiState,
    viewModel: VectorQuoteViewModel,
) {
    var pendingDelete by remember { mutableStateOf<SavedQuoteEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.sheet_history_title),
            style = MaterialTheme.typography.titleLarge,
        )

        if (state.savedQuotes.isNotEmpty()) {
            val totalSum = state.savedQuotes.sumOf { it.batchTotalPrice }
            val avgMargin = state.savedQuotes.map { it.marginPercent }.average()
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.analytics_pro_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(
                            R.string.analytics_summary,
                            state.savedQuotes.size,
                            avgMargin,
                            totalSum,
                        ),
                        style = TabularMonoSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (state.savedQuotes.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.history_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.history_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.savedQuotes, key = { it.id }) { quote ->
                    Card(
                        onClick = { viewModel.loadSavedQuote(quote) },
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
                                Text(quote.partName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${quote.machineName} · ${quote.materialName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "$%.2f (Qty %d) · %.2f min",
                                        quote.batchTotalPrice,
                                        quote.quantity,
                                        quote.machineMinutes,
                                    ),
                                    style = TabularMonoMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = { pendingDelete = quote },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_quote),
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.confirm_delete_body, target.partName),
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSavedQuote(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("btn_confirm_delete"),
                ) {
                    Text(stringResource(R.string.btn_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheetContent(
    state: VectorWorkbenchUiState,
    viewModel: VectorQuoteViewModel,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sheet_settings_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = viewModel::closeModal,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_close_modal"),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close_sheet))
            }
        }

        OutlinedTextField(
            value = state.preferences.shopName,
            onValueChange = viewModel::updateShopName,
            label = { Text(stringResource(R.string.label_shop_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(stringResource(R.string.label_default_units), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LengthUnit.entries.forEach { unit ->
                FilterChip(
                    selected = state.preferences.displayUnit == unit,
                    onClick = { viewModel.setDisplayUnit(unit) },
                    label = {
                        Text(
                            if (unit == LengthUnit.MM) {
                                stringResource(R.string.unit_mm)
                            } else {
                                stringResource(R.string.unit_inch)
                            },
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        Text(stringResource(R.string.label_theme_mode), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.preferences.themeMode == ThemeMode.SYSTEM,
                onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                label = { Text(stringResource(R.string.theme_system)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            FilterChip(
                selected = state.preferences.themeMode == ThemeMode.LIGHT,
                onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                label = { Text(stringResource(R.string.theme_light)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            FilterChip(
                selected = state.preferences.themeMode == ThemeMode.DARK,
                onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                label = { Text(stringResource(R.string.theme_dark)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.label_dynamic_color), style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = state.preferences.dynamicColorEnabled,
                onCheckedChange = viewModel::setDynamicColor,
            )
        }

        HorizontalDivider()
        Text(stringResource(R.string.section_cloud_sync), style = MaterialTheme.typography.titleMedium)
        Text(
            text = state.cloudSyncState.signedInEmail?.let {
                stringResource(R.string.cloud_signed_in_as, it)
            } ?: stringResource(R.string.cloud_signed_out),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.cloudSyncState.signedInEmail == null) {
                OutlinedButton(
                    onClick = { activity?.let { viewModel.signInWithGoogle(it) } },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.btn_google_sign_in))
                }
            } else {
                OutlinedButton(
                    onClick = viewModel::signOut,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.btn_sign_out))
                }
                Button(
                    onClick = viewModel::syncCloudNow,
                    enabled = !state.cloudSyncState.isSyncing,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_cloud_sync"),
                ) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_sync_now))
                }
            }
        }
        state.cloudSyncState.statusMessage?.let { msg ->
            Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }

        HorizontalDivider()
        Text(stringResource(R.string.section_subscription), style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = { viewModel.openModal(ActiveModalSheet.PAYWALL) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_open_paywall"),
        ) {
            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_open_paywall))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.label_debug_pro_preview), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.label_debug_pro_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.preferences.debugProPreview,
                onCheckedChange = viewModel::setDebugProPreview,
                modifier = Modifier.testTag("switch_pro_preview"),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PaywallSheetContent(
    state: VectorWorkbenchUiState,
    viewModel: VectorQuoteViewModel,
) {
    val activity = LocalContext.current as? Activity

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.paywall_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(R.string.paywall_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.billingState.isPendingPurchase) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(
                    text = stringResource(R.string.paywall_pending),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        PaywallPlanCard(
            title = stringResource(R.string.paywall_plan_yearly),
            price = state.billingState.planPrices[ProPlanId.YEARLY] ?: ProPlanId.YEARLY.fallbackPrice,
            isHighlighted = true,
            badgeLabel = stringResource(R.string.paywall_best_value),
            onClick = { activity?.let { viewModel.launchBillingPlan(it, ProPlanId.YEARLY) } },
            tag = "btn_buy_yearly",
        )
        PaywallPlanCard(
            title = stringResource(R.string.paywall_plan_monthly),
            price = state.billingState.planPrices[ProPlanId.MONTHLY] ?: ProPlanId.MONTHLY.fallbackPrice,
            isHighlighted = false,
            badgeLabel = null,
            onClick = { activity?.let { viewModel.launchBillingPlan(it, ProPlanId.MONTHLY) } },
            tag = "btn_buy_monthly",
        )
        PaywallPlanCard(
            title = stringResource(R.string.paywall_plan_lifetime),
            price = state.billingState.planPrices[ProPlanId.LIFETIME] ?: ProPlanId.LIFETIME.fallbackPrice,
            isHighlighted = false,
            badgeLabel = null,
            onClick = { activity?.let { viewModel.launchBillingPlan(it, ProPlanId.LIFETIME) } },
            tag = "btn_buy_lifetime",
        )

        OutlinedButton(
            onClick = viewModel::restorePurchases,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_restore_purchases"),
        ) {
            Text(stringResource(R.string.btn_restore_purchases))
        }

        state.billingState.statusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PaywallPlanCard(
    title: String,
    price: String,
    isHighlighted: Boolean,
    badgeLabel: String?,
    onClick: () -> Unit,
    tag: String,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (badgeLabel != null) {
                        Badge { Text(badgeLabel) }
                    }
                }
                Text(
                    text = price,
                    style = TabularMonoMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(tag),
            ) {
                Text(stringResource(R.string.btn_unlock_plan))
            }
        }
    }
}
