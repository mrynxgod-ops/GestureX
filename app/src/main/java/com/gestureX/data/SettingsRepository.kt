package com.gestureX.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "gesturex_settings")

data class GestureXSettings(
    val overlayEnabled: Boolean = false,
    val onboardingComplete: Boolean = false,
    val singleTapAction: String = "open_camera",
    val doubleTapAction: String = "open_settings",
    val longPressAction: String = "show_palette"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val overlayEnabled = booleanPreferencesKey("overlay_enabled")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val singleTapAction = stringPreferencesKey("single_tap_action")
        val doubleTapAction = stringPreferencesKey("double_tap_action")
        val longPressAction = stringPreferencesKey("long_press_action")
    }
    val settings: Flow<GestureXSettings> = context.settingsStore.data.map { p ->
        GestureXSettings(
            overlayEnabled = p[Keys.overlayEnabled] ?: false,
            onboardingComplete = p[Keys.onboardingComplete] ?: false,
            singleTapAction = p[Keys.singleTapAction] ?: "open_camera",
            doubleTapAction = p[Keys.doubleTapAction] ?: "open_settings",
            longPressAction = p[Keys.longPressAction] ?: "show_palette"
        )
    }
    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.overlayEnabled] = enabled }
    }
    suspend fun setOnboardingComplete(complete: Boolean) {
        context.settingsStore.edit { it[Keys.onboardingComplete] = complete }
    }
    suspend fun setGestureAction(gesture: String, actionId: String) {
        val key = when (gesture) {
            "single_tap" -> Keys.singleTapAction
            "double_tap" -> Keys.doubleTapAction
            "long_press" -> Keys.longPressAction
            else -> return
        }
        context.settingsStore.edit { it[key] = actionId }
    }
}
