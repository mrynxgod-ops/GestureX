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
    val longPressAction: String = "open_settings",
    val swipeAction: String = "quick_settings",
    val customGesturePath: String = "",
    val customGestureAction: String = "none",
    val overlayPosition: String = "auto",
    val overlaySize: String = "auto"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val overlayEnabled = booleanPreferencesKey("overlay_enabled")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val singleTapAction = stringPreferencesKey("single_tap_action")
        val doubleTapAction = stringPreferencesKey("double_tap_action")
        val longPressAction = stringPreferencesKey("long_press_action")
        val swipeAction = stringPreferencesKey("swipe_action")
        val customGesturePath = stringPreferencesKey("custom_gesture_path")
        val customGestureAction = stringPreferencesKey("custom_gesture_action")
        val overlayPosition = stringPreferencesKey("overlay_position")
        val overlaySize = stringPreferencesKey("overlay_size")
    }
    val settings: Flow<GestureXSettings> = context.settingsStore.data.map { p ->
        GestureXSettings(
            overlayEnabled = p[Keys.overlayEnabled] ?: false,
            onboardingComplete = p[Keys.onboardingComplete] ?: false,
            singleTapAction = p[Keys.singleTapAction] ?: "open_camera",
            doubleTapAction = p[Keys.doubleTapAction] ?: "open_settings",
            longPressAction = p[Keys.longPressAction] ?: "open_settings",
            swipeAction = p[Keys.swipeAction] ?: "quick_settings",
            customGesturePath = p[Keys.customGesturePath] ?: "",
            customGestureAction = p[Keys.customGestureAction] ?: "none",
            overlayPosition = p[Keys.overlayPosition] ?: "auto",
            overlaySize = p[Keys.overlaySize] ?: "auto"
        )
    }
    suspend fun setOverlayEnabled(enabled: Boolean) { context.settingsStore.edit { it[Keys.overlayEnabled] = enabled } }
    suspend fun setOnboardingComplete(complete: Boolean) { context.settingsStore.edit { it[Keys.onboardingComplete] = complete } }
    suspend fun setGestureAction(gesture: String, actionId: String) {
        val key = when (gesture) {
            "single_tap" -> Keys.singleTapAction
            "double_tap" -> Keys.doubleTapAction
            "long_press" -> Keys.longPressAction
            "swipe" -> Keys.swipeAction
            else -> return
        }
        context.settingsStore.edit { it[key] = actionId }
    }
    suspend fun saveCustomGesture(path: String, actionId: String) {
        context.settingsStore.edit {
            it[Keys.customGesturePath] = path
            it[Keys.customGestureAction] = actionId
        }
    }
    suspend fun clearCustomGesture() {
        context.settingsStore.edit {
            it[Keys.customGesturePath] = ""
            it[Keys.customGestureAction] = "none"
        }
    }
    suspend fun setOverlayPosition(value: String) { context.settingsStore.edit { it[Keys.overlayPosition] = value } }
    suspend fun setOverlaySize(value: String) { context.settingsStore.edit { it[Keys.overlaySize] = value } }
}
