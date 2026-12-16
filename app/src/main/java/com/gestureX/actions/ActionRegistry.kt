package com.gestureX.actions

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings

class ActionRegistry {
    val actions = listOf(
        ActionDefinition("open_camera", "Open camera", "Launch the default camera."),
        ActionDefinition("open_settings", "Phone settings", "Open Android settings."),
        ActionDefinition("open_calculator", "Calculator", "Launch an installed calculator."),
        ActionDefinition("go_back", "Go back", "Perform Android Back."),
        ActionDefinition("go_home", "Go home", "Return to the home screen."),
        ActionDefinition("open_recents", "Recent apps", "Show recent apps."),
        ActionDefinition("notifications", "Notifications", "Open the notification shade."),
        ActionDefinition("quick_settings", "Quick settings", "Open quick settings."),
        ActionDefinition("screenshot", "Take screenshot", "Capture the current screen."),
        ActionDefinition("lock_screen", "Lock screen", "Lock this device."),
        ActionDefinition("volume_up", "Volume up", "Increase media volume."),
        ActionDefinition("volume_down", "Volume down", "Decrease media volume."),
        ActionDefinition("none", "Do nothing", "Disable this gesture.")
    )

    fun execute(context: Context, actionId: String, service: AccessibilityService? = null): ActionResult {
        return try {
            when (actionId) {
                "none", "show_palette" -> ActionResult.Success
                "volume_up", "volume_down" -> {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        if (actionId == "volume_up") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI)
                    ActionResult.Success
                }
                "go_back" -> global(service, AccessibilityService.GLOBAL_ACTION_BACK)
                "go_home" -> global(service, AccessibilityService.GLOBAL_ACTION_HOME)
                "open_recents" -> global(service, AccessibilityService.GLOBAL_ACTION_RECENTS)
                "notifications" -> global(service, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                "quick_settings" -> global(service, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                "screenshot" -> if (Build.VERSION.SDK_INT >= 28) global(service, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                    else ActionResult.Unsupported("Screenshot action requires Android 9 or newer.")
                "lock_screen" -> if (Build.VERSION.SDK_INT >= 28) global(service, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                    else ActionResult.Unsupported("Lock screen action requires Android 9 or newer.")
                else -> {
                    val intent = when (actionId) {
                        "open_camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                        "open_settings" -> Intent(Settings.ACTION_SETTINGS)
                        "open_calculator" -> {
                            val calculator = context.packageManager.queryIntentActivities(
                                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"), 0
                            ).firstOrNull()?.activityInfo ?: return ActionResult.Unsupported("No calculator app is installed.")
                            Intent(Intent.ACTION_MAIN).setClassName(calculator.packageName, calculator.name)
                        }
                        else -> return ActionResult.Unsupported("This action is not available.")
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    ActionResult.Success
                }
            }
        } catch (e: Exception) {
            ActionResult.Failed(e.message ?: "Android could not start that action.")
        }
    }

    private fun global(service: AccessibilityService?, action: Int): ActionResult {
        if (service == null) return ActionResult.Unsupported("Enable the GestureX Accessibility service first.")
        return if (service.performGlobalAction(action)) ActionResult.Success
        else ActionResult.Failed("Android did not perform this system action.")
    }
}
