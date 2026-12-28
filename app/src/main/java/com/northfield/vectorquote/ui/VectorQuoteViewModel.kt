package com.northfield.vectorquote.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.vectorquote.R
import com.northfield.vectorquote.VectorQuoteApp
import com.northfield.vectorquote.data.ai.BlueprintAiAnalyzer
import com.northfield.vectorquote.data.billing.BillingUiState
import com.northfield.vectorquote.data.billing.PlayBillingManager
import com.northfield.vectorquote.data.billing.ProPlanId
import com.northfield.vectorquote.data.cloud.CloudSyncRepository
import com.northfield.vectorquote.data.cloud.CloudSyncState
import com.northfield.vectorquote.data.export.PdfQuoteInput
import com.northfield.vectorquote.data.export.QuoteDocumentExporter
import com.northfield.vectorquote.data.local.SavedQuoteEntity
import com.northfield.vectorquote.data.local.ShopPreferences
import com.northfield.vectorquote.data.local.ShopPreferencesRepository
import com.northfield.vectorquote.data.local.ThemeMode
import com.northfield.vectorquote.data.local.VectorQuoteDatabase
import com.northfield.vectorquote.domain.AiBlueprintEstimate
import com.northfield.vectorquote.domain.DxfParser
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.domain.MachinePreset
import com.northfield.vectorquote.domain.MaterialPreset
import com.northfield.vectorquote.domain.ParsedVectorJob
import com.northfield.vectorquote.domain.QuoteBreakdown
import com.northfield.vectorquote.domain.QuoteCalculator
import com.northfield.vectorquote.domain.QuoteParameters
import com.northfield.vectorquote.domain.SampleParts
import com.northfield.vectorquote.domain.SvgParser
import com.northfield.vectorquote.domain.VectorFormat
import com.northfield.vectorquote.domain.VectorLayerType
import com.northfield.vectorquote.widget.VectorQuoteWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID

enum class LayerFilter {
    ALL,
    CUT,
    ENGRAVE,
    DRILL,
}

enum class ActiveModalSheet {
    NONE,
    IMPORT,
    AI_SKETCH,
    HISTORY,
    SETTINGS,
    PAYWALL,
}

data class VectorWorkbenchUiState(
    val job: ParsedVectorJob,
    val rawVectorContent: String,
    val machinePresets: List<MachinePreset> = SampleParts.defaultMachinePresets,
    val materialPresets: List<MaterialPreset> = SampleParts.defaultMaterialPresets,
    val selectedMachine: MachinePreset = SampleParts.defaultMachinePresets.first(),
    val selectedMaterial: MaterialPreset = SampleParts.defaultMaterialPresets.first(),
    val quoteParams: QuoteParameters = QuoteParameters(),
    val breakdown: QuoteBreakdown,
    val preferences: ShopPreferences = ShopPreferences(),
    val layerFilter: LayerFilter = LayerFilter.ALL,
    val showPierceOrder: Boolean = true,
    val highlightOpenLoopsOnly: Boolean = false,
    val animateToolpath: Boolean = false,
    val fitCanvasTrigger: Int = 0,
    val sheetExpanded: Boolean = false,
    val estimatorTab: Int = 0,
    val activeModal: ActiveModalSheet = ActiveModalSheet.NONE,
    val savedQuotes: List<SavedQuoteEntity> = emptyList(),
    val billingState: BillingUiState = BillingUiState(),
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val aiSelectedImageUri: Uri? = null,
    val aiRfqNotes: String = "180x120mm Aluminum 6061 bracket, 6 M6 holes",
    val aiEstimate: AiBlueprintEstimate? = null,
    val isAiAnalyzing: Boolean = false,
    val lastGeneratedPdfName: String? = null,
    val snackbarMessage: String? = null,
)

class VectorQuoteViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {

    private val appInstance = application as? VectorQuoteApp
    private val db: VectorQuoteDatabase by lazy {
        appInstance?.database ?: VectorQuoteDatabase.getInstance(application)
    }
    private val prefsRepo: ShopPreferencesRepository by lazy {
        appInstance?.preferencesRepository ?: ShopPreferencesRepository(application)
    }
    private val billingManager: PlayBillingManager by lazy {
        appInstance?.billingManager ?: PlayBillingManager(application, prefsRepo)
    }
    private val aiAnalyzer: BlueprintAiAnalyzer by lazy {
        appInstance?.aiAnalyzer ?: BlueprintAiAnalyzer(application)
    }
    private val cloudSyncRepo: CloudSyncRepository by lazy {
        appInstance?.cloudSyncRepository ?: CloudSyncRepository(application, db.quoteDao())
    }
    private val exporter: QuoteDocumentExporter by lazy {
        appInstance?.documentExporter ?: QuoteDocumentExporter(application)
    }

    private val _uiState: MutableStateFlow<VectorWorkbenchUiState>
    val uiState: StateFlow<VectorWorkbenchUiState>

    init {
        val initialJob = DxfParser.parse(SampleParts.flangeBracketDxf, SampleParts.FLANGE_BRACKET_NAME)
        val initialMachine = SampleParts.defaultMachinePresets.first()
        val initialMaterial = SampleParts.defaultMaterialPresets.first()
        val initialParams = QuoteParameters()
        val initialBreakdown = QuoteCalculator.calculate(initialJob, initialMachine, initialMaterial, initialParams)

        _uiState = MutableStateFlow(
            VectorWorkbenchUiState(
                job = initialJob,
                rawVectorContent = SampleParts.flangeBracketDxf,
                breakdown = initialBreakdown,
            ),
        )
        uiState = _uiState.asStateFlow()

        observePersistence()
    }

    private fun observePersistence() {
        var appliedInitialPrefs = false
        var lastPrefsMachineId = ""
        var lastPrefsMaterialId = ""
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    val shouldUpdateMachine = !appliedInitialPrefs || prefs.selectedMachineId != lastPrefsMachineId
                    val shouldUpdateMaterial = !appliedInitialPrefs || prefs.selectedMaterialId != lastPrefsMaterialId
                    val matchedMachine = if (shouldUpdateMachine) {
                        state.machinePresets.firstOrNull { it.id == prefs.selectedMachineId }
                            ?: state.selectedMachine
                    } else {
                        state.selectedMachine
                    }
                    val matchedMaterial = if (shouldUpdateMaterial) {
                        state.materialPresets.firstOrNull { it.id == prefs.selectedMaterialId }
                            ?: state.selectedMaterial
                    } else {
                        state.selectedMaterial
                    }
                    val updatedParams = state.quoteParams.copy(
                        setupFee = prefs.defaultSetupFee,
                        marginPercent = prefs.defaultMarginPercent,
                    )
                    appliedInitialPrefs = true
                    lastPrefsMachineId = prefs.selectedMachineId
                    lastPrefsMaterialId = prefs.selectedMaterialId
                    state.copy(
                        preferences = prefs,
                        selectedMachine = matchedMachine,
                        selectedMaterial = matchedMaterial,
                        quoteParams = updatedParams,
                        breakdown = QuoteCalculator.calculate(
                            state.job,
                            matchedMachine,
                            matchedMaterial,
                            updatedParams,
                        ),
                    )
                }
            }
        }

        viewModelScope.launch {
            db.quoteDao().observeAll().collect { quotes ->
                _uiState.update { it.copy(savedQuotes = quotes) }
            }
        }

        viewModelScope.launch {
            billingManager.state.collect { billing ->
                _uiState.update { it.copy(billingState = billing) }
            }
        }

        viewModelScope.launch {
            cloudSyncRepo.state.collect { sync ->
                _uiState.update { it.copy(cloudSyncState = sync) }
            }
        }
    }

    fun onResume() {
        billingManager.refreshOnResume()
        cloudSyncRepo.refreshAuthState()
    }

    fun openModal(modal: ActiveModalSheet) {
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = ActiveModalSheet.NONE) }
    }

    fun setSheetExpanded(expanded: Boolean) {
        _uiState.update { it.copy(sheetExpanded = expanded) }
    }

    fun setEstimatorTab(tabIndex: Int) {
        _uiState.update { it.copy(estimatorTab = tabIndex.coerceIn(0, 2), sheetExpanded = true) }
    }

    fun setLayerFilter(filter: LayerFilter) {
        _uiState.update { it.copy(layerFilter = filter, highlightOpenLoopsOnly = false) }
    }

    fun togglePierceOrder() {
        _uiState.update { it.copy(showPierceOrder = !it.showPierceOrder) }
    }

    fun toggleAnimateToolpath() {
        _uiState.update { it.copy(animateToolpath = !it.animateToolpath) }
    }

    fun toggleHighlightOpenLoops() {
        _uiState.update {
            it.copy(
                highlightOpenLoopsOnly = !it.highlightOpenLoopsOnly,
                layerFilter = LayerFilter.ALL,
            )
        }
    }

    fun triggerFitCanvas() {
        _uiState.update { it.copy(fitCanvasTrigger = it.fitCanvasTrigger + 1) }
    }

    fun toggleDisplayUnit() {
        val current = _uiState.value.preferences.displayUnit
        val next = if (current == LengthUnit.MM) LengthUnit.INCH else LengthUnit.MM
        setDisplayUnit(next)
    }

    fun setDisplayUnit(unit: LengthUnit) {
        viewModelScope.launch {
            prefsRepo.setDisplayUnit(unit)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDynamicColor(enabled)
        }
    }

    fun updateShopName(name: String) {
        viewModelScope.launch {
            prefsRepo.setShopName(name)
        }
    }

    fun setDebugProPreview(enabled: Boolean) {
        billingManager.setDebugPreviewPro(enabled)
    }

    fun selectMachine(machine: MachinePreset) {
        _uiState.update { state ->
            state.copy(
                selectedMachine = machine,
                breakdown = QuoteCalculator.calculate(
                    state.job,
                    machine,
                    state.selectedMaterial,
                    state.quoteParams,
                ),
            )
        }
        viewModelScope.launch { prefsRepo.setSelectedMachineId(machine.id) }
    }

    fun updateMachineFeed(feedMmPerMin: Double) {
        val clamped = feedMmPerMin.coerceIn(100.0, 30000.0)
        val updated = _uiState.value.selectedMachine.copy(cutFeedMmPerMin = clamped)
        recalculateWithMachine(updated)
    }

    fun updateMachineAccel(accelMmPerSec2: Double) {
        val clamped = accelMmPerSec2.coerceIn(100.0, 15000.0)
        val updated = _uiState.value.selectedMachine.copy(accelerationMmPerSec2 = clamped)
        recalculateWithMachine(updated)
    }

    fun updatePierceDelay(delaySeconds: Double) {
        val clamped = delaySeconds.coerceIn(0.0, 15.0)
        val updated = _uiState.value.selectedMachine.copy(pierceDelaySeconds = clamped)
        recalculateWithMachine(updated)
    }

    fun updateShopHourlyRate(rateUsd: Double) {
        val clamped = rateUsd.coerceIn(10.0, 600.0)
        val updated = _uiState.value.selectedMachine.copy(shopHourlyRate = clamped)
        recalculateWithMachine(updated)
    }

    private fun recalculateWithMachine(machine: MachinePreset) {
        _uiState.update { state ->
            state.copy(
                selectedMachine = machine,
                breakdown = QuoteCalculator.calculate(
                    state.job,
                    machine,
                    state.selectedMaterial,
                    state.quoteParams,
                ),
            )
        }
    }

    fun selectMaterial(material: MaterialPreset) {
        _uiState.update { state ->
            state.copy(
                selectedMaterial = material,
                breakdown = QuoteCalculator.calculate(
                    state.job,
                    state.selectedMachine,
                    material,
                    state.quoteParams,
                ),
            )
        }
        viewModelScope.launch { prefsRepo.setSelectedMaterialId(material.id) }
    }

    fun updateQuantity(delta: Int) {
        val nextQty = (_uiState.value.quoteParams.quantity + delta).coerceIn(1, 10000)
        updateQuoteParams(_uiState.value.quoteParams.copy(quantity = nextQty))
    }

    fun toggleKerfCompensation() {
        val current = _uiState.value.quoteParams.kerfCompensationEnabled
        updateQuoteParams(_uiState.value.quoteParams.copy(kerfCompensationEnabled = !current))
    }

    fun updateSetupFee(fee: Double) {
        val clamped = fee.coerceIn(0.0, 1000.0)
        val next = _uiState.value.quoteParams.copy(setupFee = clamped)
        updateQuoteParams(next)
        viewModelScope.launch { prefsRepo.setQuoteDefaults(clamped, next.marginPercent) }
    }

    fun updateMarginPercent(margin: Double) {
        val clamped = margin.coerceIn(0.0, 200.0)
        val next = _uiState.value.quoteParams.copy(marginPercent = clamped)
        updateQuoteParams(next)
        viewModelScope.launch { prefsRepo.setQuoteDefaults(next.setupFee, clamped) }
    }

    fun toggleBatchNesting() {
        if (!_uiState.value.billingState.isProUnlocked) {
            openModal(ActiveModalSheet.PAYWALL)
            return
        }
        val current = _uiState.value.quoteParams.useBatchNesting
        updateQuoteParams(_uiState.value.quoteParams.copy(useBatchNesting = !current))
    }

    private fun updateQuoteParams(params: QuoteParameters) {
        _uiState.update { state ->
            state.copy(
                quoteParams = params,
                breakdown = QuoteCalculator.calculate(
                    state.job,
                    state.selectedMachine,
                    state.selectedMaterial,
                    params,
                ),
            )
        }
    }

    fun loadSamplePart(sampleId: String) {
        val (name, content, isSvg) = when (sampleId) {
            "gusset" -> Triple(SampleParts.GUSSET_OPEN_LOOP_NAME, SampleParts.gussetOpenLoopDxf, false)
            "panel" -> Triple(SampleParts.CONTROL_PANEL_SVG_NAME, SampleParts.controlPanelSvg, true)
            else -> Triple(SampleParts.FLANGE_BRACKET_NAME, SampleParts.flangeBracketDxf, false)
        }
        parseAndApplyVector(content, name, forceSvg = isSvg)
        closeModal()
    }

    fun parsePastedMarkup(raw: String) {
        if (raw.isBlank()) return
        val isSvg = raw.trimStart().startsWith("<")
        val name = if (isSvg) "pasted_part.svg" else "pasted_part.dxf"
        parseAndApplyVector(raw, name, forceSvg = isSvg)
        closeModal()
    }

    fun importVectorFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val displayName = resolveFileName(uri) ?: "imported_part.dxf"
            val maxBytes = 5 * 1024 * 1024
            val bytesResult = runCatching {
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            error("TOO_LARGE")
                        }
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            }

            val bytes = bytesResult.getOrElse { err ->
                val msg = if (err.message == "TOO_LARGE") {
                    app.getString(R.string.msg_file_too_large)
                } else {
                    app.getString(R.string.msg_parse_error)
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
                return@launch
            } ?: return@launch

            val text = bytes.toString(Charsets.UTF_8)
            val isSvg = displayName.endsWith(".svg", ignoreCase = true) ||
                text.trimStart().startsWith("<svg", ignoreCase = true) ||
                text.trimStart().startsWith("<?xml", ignoreCase = true)
            withContext(Dispatchers.Main) {
                parseAndApplyVector(text, displayName, forceSvg = isSvg)
                closeModal()
            }
        }
    }

    private fun parseAndApplyVector(
        content: String,
        sourceName: String,
        forceSvg: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val job = if (forceSvg) {
                SvgParser.parse(content, sourceName)
            } else {
                DxfParser.parse(content, sourceName)
            }
            val state = _uiState.value
            val breakdown = QuoteCalculator.calculate(
                job,
                state.selectedMachine,
                state.selectedMaterial,
                state.quoteParams,
            )
            _uiState.update {
                it.copy(
                    job = job,
                    rawVectorContent = content,
                    breakdown = breakdown,
                    fitCanvasTrigger = it.fitCanvasTrigger + 1,
                    highlightOpenLoopsOnly = false,
                    layerFilter = LayerFilter.ALL,
                    snackbarMessage = if (job.segments.isEmpty()) {
                        getApplication<Application>().getString(R.string.msg_parse_error)
                    } else {
                        null
                    },
                )
            }
            updateGlanceWidget(job.sourceName, breakdown)
        }
    }

    fun saveCurrentQuote() {
        viewModelScope.launch {
            val s = _uiState.value
            val now = System.currentTimeMillis()
            val entity = SavedQuoteEntity(
                id = UUID.randomUUID().toString(),
                partName = s.job.sourceName,
                format = s.job.format.name,
                widthMm = s.job.widthMm,
                heightMm = s.job.heightMm,
                cutLengthMm = s.breakdown.kerfCompensatedCutLengthMm,
                pierceCount = s.job.pierceCount,
                openLoopCount = s.job.openLoopCount,
                machineName = s.selectedMachine.name,
                materialName = s.selectedMaterial.name,
                quantity = s.quoteParams.quantity,
                machineMinutes = s.breakdown.totalMachineMinutes,
                unitPrice = s.breakdown.unitSellPrice,
                batchTotalPrice = s.breakdown.batchTotalPrice,
                marginPercent = s.quoteParams.marginPercent,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                rawVectorContent = s.rawVectorContent.take(250_000),
                syncedToCloud = false,
            )
            withContext(Dispatchers.IO) {
                db.quoteDao().upsert(entity)
            }
            updateGlanceWidget(s.job.sourceName, s.breakdown)
            val msg = getApplication<Application>().getString(R.string.msg_quote_saved, s.job.sourceName)
            _uiState.update { it.copy(snackbarMessage = msg) }
        }
    }

    fun loadSavedQuote(entity: SavedQuoteEntity) {
        if (entity.rawVectorContent.isNotBlank()) {
            val isSvg = entity.format == VectorFormat.SVG.name
            parseAndApplyVector(entity.rawVectorContent, entity.partName, forceSvg = isSvg)
        } else {
            val syntheticDxf = buildSyntheticRectDxf(entity.widthMm, entity.heightMm)
            parseAndApplyVector(syntheticDxf, entity.partName, forceSvg = false)
        }
        closeModal()
    }

    fun deleteSavedQuote(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.quoteDao().deleteById(id)
        }
    }

    fun sharePlainTextQuote() {
        val s = _uiState.value
        exporter.sharePlainText(s.job, s.selectedMachine, s.selectedMaterial, s.quoteParams, s.breakdown)
    }

    fun exportCsvQuote() {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            exporter.exportAndShareCsv(s.job, s.selectedMachine, s.selectedMaterial, s.quoteParams, s.breakdown)
        }
    }

    fun exportProPdfQuote() {
        val s = _uiState.value
        if (!s.billingState.isProUnlocked) {
            openModal(ActiveModalSheet.PAYWALL)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val file = exporter.generatePdfQuote(
                PdfQuoteInput(
                    shopName = s.preferences.shopName,
                    job = s.job,
                    machine = s.selectedMachine,
                    material = s.selectedMaterial,
                    params = s.quoteParams,
                    breakdown = s.breakdown,
                ),
            )
            val msg = getApplication<Application>().getString(R.string.msg_pdf_generated, file.name)
            _uiState.update { it.copy(lastGeneratedPdfName = file.name, snackbarMessage = msg) }
            withContext(Dispatchers.Main) {
                exporter.sharePdfFile(file)
            }
        }
    }

    fun exportProCleanedDxf() {
        val s = _uiState.value
        if (!s.billingState.isProUnlocked) {
            openModal(ActiveModalSheet.PAYWALL)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val file = exporter.exportAndShareCleanedDxf(s.job)
            val msg = getApplication<Application>().getString(R.string.msg_dxf_cleaned, file.name)
            _uiState.update { it.copy(snackbarMessage = msg) }
        }
    }

    fun setAiImageUri(uri: Uri?) {
        _uiState.update { it.copy(aiSelectedImageUri = uri) }
    }

    fun updateAiRfqNotes(notes: String) {
        _uiState.update { it.copy(aiRfqNotes = notes) }
    }

    fun runAiBlueprintAnalysis() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isAiAnalyzing = true) }
            val result = aiAnalyzer.analyzeDrawing(s.aiSelectedImageUri, s.aiRfqNotes)
            _uiState.update { it.copy(isAiAnalyzing = false, aiEstimate = result) }
        }
    }

    fun applyAiEstimateToWorkbench() {
        val est = _uiState.value.aiEstimate ?: return
        val matchedMachine = _uiState.value.machinePresets.firstOrNull {
            est.recommendedProcess.contains("Router", ignoreCase = true) && it.id.contains("router") ||
                est.recommendedProcess.contains("Fiber", ignoreCase = true) && it.id.contains("fiber") ||
                est.recommendedProcess.contains("Plasma", ignoreCase = true) && it.id.contains("plasma")
        } ?: _uiState.value.selectedMachine
        val matchedMaterial = _uiState.value.materialPresets.firstOrNull {
            it.name.contains(est.materialGrade.substringBefore(" "), ignoreCase = true)
        } ?: _uiState.value.selectedMaterial

        val dxf = buildSyntheticPartWithHolesDxf(est.widthMm, est.heightMm, est.holeCount)
        _uiState.update { it.copy(selectedMachine = matchedMachine, selectedMaterial = matchedMaterial) }
        parseAndApplyVector(dxf, "${est.partName}.dxf", forceSvg = false)
        closeModal()
    }

    fun launchBillingPlan(activity: Activity, planId: ProPlanId) {
        billingManager.launchPurchase(activity, planId)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            cloudSyncRepo.signInWithGoogle(activity)
        }
    }

    fun signOut() {
        cloudSyncRepo.signOut()
    }

    fun syncCloudNow() {
        if (!_uiState.value.billingState.isProUnlocked) {
            openModal(ActiveModalSheet.PAYWALL)
            return
        }
        viewModelScope.launch {
            cloudSyncRepo.syncQuotesNow()
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private suspend fun updateGlanceWidget(partName: String, breakdown: QuoteBreakdown) {
        prefsRepo.updateWidgetQuote(partName, breakdown.totalMachineMinutes, breakdown.unitSellPrice)
        runCatching { VectorQuoteWidget().updateAll(getApplication()) }
    }

    private fun resolveFileName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    private fun buildSyntheticRectDxf(w: Double, h: Double): String =
        buildSyntheticPartWithHolesDxf(w, h, 0)

    private fun buildSyntheticPartWithHolesDxf(w: Double, h: Double, holes: Int): String = buildString {
        appendLine("0\nSECTION\n2\nHEADER\n9\n\$INSUNITS\n70\n4\n0\nENDSEC")
        appendLine("0\nSECTION\n2\nENTITIES")
        appendLine("0\nLWPOLYLINE\n8\nCUT\n90\n4\n70\n1")
        appendLine("10\n0.0\n20\n0.0")
        appendLine("10\n${fmt2(w)}\n20\n0.0")
        appendLine("10\n${fmt2(w)}\n20\n${fmt2(h)}")
        appendLine("10\n0.0\n20\n${fmt2(h)}")
        val clampedHoles = holes.coerceIn(0, 16)
        for (i in 0 until clampedHoles) {
            val hx = (w * 0.2) + (w * 0.6) * ((i + 0.5) / clampedHoles.coerceAtLeast(1))
            val hy = if (i % 2 == 0) h * 0.25 else h * 0.75
            appendLine("0\nCIRCLE\n8\nDRILL\n10\n${fmt2(hx)}\n20\n${fmt2(hy)}\n40\n3.5")
        }
        appendLine("0\nENDSEC\n0\nEOF")
    }

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun filteredContours(): List<com.northfield.vectorquote.domain.ContourLoop> {
        val s = _uiState.value
        val base = s.job.contours.filter { it.layerType != VectorLayerType.CONSTRUCTION }
        if (s.highlightOpenLoopsOnly) {
            return base.filter { !it.isClosed && it.layerType == VectorLayerType.CUT }
        }
        return when (s.layerFilter) {
            LayerFilter.ALL -> base
            LayerFilter.CUT -> base.filter { it.layerType == VectorLayerType.CUT }
            LayerFilter.ENGRAVE -> base.filter { it.layerType == VectorLayerType.ENGRAVE }
            LayerFilter.DRILL -> base.filter { it.layerType == VectorLayerType.DRILL }
        }
    }
}
