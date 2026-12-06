package com.example.data.firebase

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.IslandAnimationStyle
import com.example.domain.model.IslandConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nowGlideDataStore by preferencesDataStore(name = "now_glide_local_cache")

class LocalPreferencesStore(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val PRESET_ID = stringPreferencesKey("preset_id")
        val NAME = stringPreferencesKey("name")
        val WIDTH_DP = longPreferencesKey("width_dp")
        val HEIGHT_DP = longPreferencesKey("height_dp")
        val H_OFFSET = longPreferencesKey("h_offset_dp")
        val V_OFFSET = longPreferencesKey("v_offset_dp")
        val CORNER_RADIUS = longPreferencesKey("corner_radius_dp")
        val BG_HEX = stringPreferencesKey("bg_hex")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val TRANSPARENCY = longPreferencesKey("transparency_pct")
        val GLOW_ENABLED = booleanPreferencesKey("glow_enabled")
        val GLOW_INTENSITY = longPreferencesKey("glow_intensity")
        val ANIM_STYLE = stringPreferencesKey("anim_style")
        val ANIM_SPEED = longPreferencesKey("anim_speed_ms")
        val ICON_SIZE = longPreferencesKey("icon_size_dp")
        val TEXT_SIZE = longPreferencesKey("text_size_sp")
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val CHARGING_ENABLED = booleanPreferencesKey("charging_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MEDIA_ENABLED = booleanPreferencesKey("media_enabled")
        val MIC_ENABLED = booleanPreferencesKey("mic_enabled")
        val QUICK_PANEL_ENABLED = booleanPreferencesKey("quick_panel_enabled")
        val CRICKET_ENABLED = booleanPreferencesKey("cricket_enabled")
        val FOOTBALL_ENABLED = booleanPreferencesKey("football_enabled")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val cachedConfigFlow: Flow<IslandConfig> = appContext.nowGlideDataStore.data.map { prefs ->
        IslandConfig(
            presetId = prefs[Keys.PRESET_ID] ?: "iphone_inspired",
            name = prefs[Keys.NAME] ?: "Default Island",
            widthDp = prefs[Keys.WIDTH_DP] ?: 184L,
            heightDp = prefs[Keys.HEIGHT_DP] ?: 38L,
            horizontalOffsetDp = prefs[Keys.H_OFFSET] ?: 0L,
            verticalOffsetDp = prefs[Keys.V_OFFSET] ?: 12L,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22L,
            backgroundColorHex = prefs[Keys.BG_HEX] ?: "#06070D",
            accentColorHex = prefs[Keys.ACCENT_HEX] ?: "#2979FF",
            transparencyPercent = prefs[Keys.TRANSPARENCY] ?: 94L,
            borderGlowEnabled = prefs[Keys.GLOW_ENABLED] ?: true,
            borderGlowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 60L,
            animationStyle = prefs[Keys.ANIM_STYLE] ?: IslandAnimationStyle.SPRING.name,
            animationSpeedMs = prefs[Keys.ANIM_SPEED] ?: 320L,
            iconSizeDp = prefs[Keys.ICON_SIZE] ?: 20L,
            textSizeSp = prefs[Keys.TEXT_SIZE] ?: 13L,
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: false,
            chargingEnabled = prefs[Keys.CHARGING_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            mediaEnabled = prefs[Keys.MEDIA_ENABLED] ?: true,
            micIndicatorEnabled = prefs[Keys.MIC_ENABLED] ?: true,
            quickPanelEnabled = prefs[Keys.QUICK_PANEL_ENABLED] ?: true,
            cricketEnabled = prefs[Keys.CRICKET_ENABLED] ?: true,
            footballEnabled = prefs[Keys.FOOTBALL_ENABLED] ?: true
        )
    }

    val languageCodeFlow: Flow<String> = appContext.nowGlideDataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_CODE] ?: "en"
    }

    suspend fun saveConfig(config: IslandConfig) {
        appContext.nowGlideDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = config.presetId
            prefs[Keys.NAME] = config.name
            prefs[Keys.WIDTH_DP] = config.widthDp
            prefs[Keys.HEIGHT_DP] = config.heightDp
            prefs[Keys.H_OFFSET] = config.horizontalOffsetDp
            prefs[Keys.V_OFFSET] = config.verticalOffsetDp
            prefs[Keys.CORNER_RADIUS] = config.cornerRadiusDp
            prefs[Keys.BG_HEX] = config.backgroundColorHex
            prefs[Keys.ACCENT_HEX] = config.accentColorHex
            prefs[Keys.TRANSPARENCY] = config.transparencyPercent
            prefs[Keys.GLOW_ENABLED] = config.borderGlowEnabled
            prefs[Keys.GLOW_INTENSITY] = config.borderGlowIntensity
            prefs[Keys.ANIM_STYLE] = config.animationStyle
            prefs[Keys.ANIM_SPEED] = config.animationSpeedMs
            prefs[Keys.ICON_SIZE] = config.iconSizeDp
            prefs[Keys.TEXT_SIZE] = config.textSizeSp
            prefs[Keys.ISLAND_ENABLED] = config.islandEnabled
            prefs[Keys.CHARGING_ENABLED] = config.chargingEnabled
            prefs[Keys.NOTIFICATIONS_ENABLED] = config.notificationsEnabled
            prefs[Keys.MEDIA_ENABLED] = config.mediaEnabled
            prefs[Keys.MIC_ENABLED] = config.micIndicatorEnabled
            prefs[Keys.QUICK_PANEL_ENABLED] = config.quickPanelEnabled
            prefs[Keys.CRICKET_ENABLED] = config.cricketEnabled
            prefs[Keys.FOOTBALL_ENABLED] = config.footballEnabled
        }
    }

    suspend fun saveLanguage(languageCode: String) {
        appContext.nowGlideDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }
}
