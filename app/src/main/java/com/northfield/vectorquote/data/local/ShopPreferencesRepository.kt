package com.northfield.vectorquote.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.vectorquote.domain.LengthUnit
import com.northfield.vectorquote.domain.SampleParts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "vector_quote_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class ShopPreferences(
    val displayUnit: LengthUnit = LengthUnit.MM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val shopName: String = "Northfield Precision Fab",
    val selectedMachineId: String = SampleParts.defaultMachinePresets.first().id,
    val selectedMaterialId: String = SampleParts.defaultMaterialPresets.first().id,
    val defaultSetupFee: Double = 18.0,
    val defaultMarginPercent: Double = 32.0,
    val debugProPreview: Boolean = false,
    val widgetPartName: String = SampleParts.FLANGE_BRACKET_NAME,
    val widgetMinutes: Double = 1.42,
    val widgetPrice: Double = 28.50,
)

class ShopPreferencesRepository(private val context: Context) {

    private object Keys {
        val DISPLAY_UNIT = stringPreferencesKey("display_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val MACHINE_ID = stringPreferencesKey("machine_id")
        val MATERIAL_ID = stringPreferencesKey("material_id")
        val SETUP_FEE = doublePreferencesKey("setup_fee")
        val MARGIN_PERCENT = doublePreferencesKey("margin_percent")
        val DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val WIDGET_PART = stringPreferencesKey("widget_part")
        val WIDGET_MINUTES = doublePreferencesKey("widget_minutes")
        val WIDGET_PRICE = doublePreferencesKey("widget_price")
    }

    val preferencesFlow: Flow<ShopPreferences> = context.shopDataStore.data
        .map { prefs -> mapPreferences(prefs) }
        .flowOn(Dispatchers.IO)

    suspend fun getSnapshot(): ShopPreferences = withContext(Dispatchers.IO) {
        mapPreferences(context.shopDataStore.data.first())
    }

    suspend fun setDisplayUnit(unit: LengthUnit) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.DISPLAY_UNIT] = unit.name }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.THEME_MODE] = mode.name }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setShopName(name: String) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.SHOP_NAME] = name.take(64) }
        }
    }

    suspend fun setSelectedMachineId(id: String) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.MACHINE_ID] = id }
        }
    }

    suspend fun setSelectedMaterialId(id: String) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.MATERIAL_ID] = id }
        }
    }

    suspend fun setQuoteDefaults(setupFee: Double, marginPercent: Double) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit {
                it[Keys.SETUP_FEE] = setupFee
                it[Keys.MARGIN_PERCENT] = marginPercent
            }
        }
    }

    suspend fun setDebugProPreview(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit { it[Keys.DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun updateWidgetQuote(partName: String, minutes: Double, price: Double) {
        withContext(Dispatchers.IO) {
            context.shopDataStore.edit {
                it[Keys.WIDGET_PART] = partName.take(40)
                it[Keys.WIDGET_MINUTES] = minutes
                it[Keys.WIDGET_PRICE] = price
            }
        }
    }

    private fun mapPreferences(prefs: Preferences): ShopPreferences {
        val unit = prefs[Keys.DISPLAY_UNIT]
            ?.let { runCatching { LengthUnit.valueOf(it) }.getOrNull() }
            ?: LengthUnit.MM
        val theme = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        return ShopPreferences(
            displayUnit = unit,
            themeMode = theme,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            shopName = prefs[Keys.SHOP_NAME] ?: "Northfield Precision Fab",
            selectedMachineId = prefs[Keys.MACHINE_ID] ?: SampleParts.defaultMachinePresets.first().id,
            selectedMaterialId = prefs[Keys.MATERIAL_ID] ?: SampleParts.defaultMaterialPresets.first().id,
            defaultSetupFee = prefs[Keys.SETUP_FEE] ?: 18.0,
            defaultMarginPercent = prefs[Keys.MARGIN_PERCENT] ?: 32.0,
            debugProPreview = prefs[Keys.DEBUG_PRO_PREVIEW] ?: false,
            widgetPartName = prefs[Keys.WIDGET_PART] ?: SampleParts.FLANGE_BRACKET_NAME,
            widgetMinutes = prefs[Keys.WIDGET_MINUTES] ?: 1.42,
            widgetPrice = prefs[Keys.WIDGET_PRICE] ?: 28.50,
        )
    }
}
