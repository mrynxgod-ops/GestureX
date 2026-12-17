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
    val tripleTapAction: String = "none",
    val longPressAction: String = "open_settings",
    val doubleTapHoldAction: String = "none",
    val swipeUpAction: String = "quick_settings",
    val swipeDownAction: String = "notifications",
    val swipeLeftAction: String = "none",
    val swipeRightAction: String = "none",
    val swipeUpLeftAction: String = "none",
    val swipeUpRightAction: String = "none",
    val swipeDownLeftAction: String = "none",
    val swipeDownRightAction: String = "none",
    val overlayPosition: String = "auto",
    val overlaySize: String = "auto"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val overlayEnabled = booleanPreferencesKey("overlay_enabled")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val singleTapAction = stringPreferencesKey("single_tap_action")
        val doubleTapAction = stringPreferencesKey("double_tap_action")
        val tripleTapAction = stringPreferencesKey("triple_tap_action")
        val longPressAction = stringPreferencesKey("long_press_action")
        val doubleTapHoldAction = stringPreferencesKey("double_tap_hold_action")
        val swipeUpAction = stringPreferencesKey("swipe_up_action")
        val swipeDownAction = stringPreferencesKey("swipe_down_action")
        val swipeLeftAction = stringPreferencesKey("swipe_left_action")
        val swipeRightAction = stringPreferencesKey("swipe_right_action")
        val swipeUpLeftAction = stringPreferencesKey("swipe_up_left_action")
        val swipeUpRightAction = stringPreferencesKey("swipe_up_right_action")
        val swipeDownLeftAction = stringPreferencesKey("swipe_down_left_action")
        val swipeDownRightAction = stringPreferencesKey("swipe_down_right_action")
        val overlayPosition = stringPreferencesKey("overlay_position")
        val overlaySize = stringPreferencesKey("overlay_size")
    }
    val settings: Flow<GestureXSettings> = context.settingsStore.data.map { p ->
        GestureXSettings(
            overlayEnabled = p[Keys.overlayEnabled] ?: false,
            onboardingComplete = p[Keys.onboardingComplete] ?: false,
            singleTapAction = p[Keys.singleTapAction] ?: "open_camera",
            doubleTapAction = p[Keys.doubleTapAction] ?: "open_settings",
            tripleTapAction = p[Keys.tripleTapAction] ?: "none",
            longPressAction = p[Keys.longPressAction] ?: "open_settings",
            doubleTapHoldAction = p[Keys.doubleTapHoldAction] ?: "none",
            swipeUpAction = p[Keys.swipeUpAction] ?: "quick_settings",
            swipeDownAction = p[Keys.swipeDownAction] ?: "notifications",
            swipeLeftAction = p[Keys.swipeLeftAction] ?: "none",
            swipeRightAction = p[Keys.swipeRightAction] ?: "none",
            swipeUpLeftAction = p[Keys.swipeUpLeftAction] ?: "none",
            swipeUpRightAction = p[Keys.swipeUpRightAction] ?: "none",
            swipeDownLeftAction = p[Keys.swipeDownLeftAction] ?: "none",
            swipeDownRightAction = p[Keys.swipeDownRightAction] ?: "none",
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
            "triple_tap" -> Keys.tripleTapAction
            "long_press" -> Keys.longPressAction
            "double_tap_hold" -> Keys.doubleTapHoldAction
            "swipe_up" -> Keys.swipeUpAction
            "swipe_down" -> Keys.swipeDownAction
            "swipe_left" -> Keys.swipeLeftAction
            "swipe_right" -> Keys.swipeRightAction
            "swipe_up_left" -> Keys.swipeUpLeftAction
            "swipe_up_right" -> Keys.swipeUpRightAction
            "swipe_down_left" -> Keys.swipeDownLeftAction
            "swipe_down_right" -> Keys.swipeDownRightAction
            "swipe" -> Keys.swipeUpAction
            else -> return
        }
        context.settingsStore.edit { it[key] = actionId }
    }
    suspend fun setOverlayPosition(value: String) { context.settingsStore.edit { it[Keys.overlayPosition] = value } }
    suspend fun setOverlaySize(value: String) { context.settingsStore.edit { it[Keys.overlaySize] = value } }
}
