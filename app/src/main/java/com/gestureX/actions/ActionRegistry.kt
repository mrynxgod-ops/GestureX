package com.gestureX.actions

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings

class ActionRegistry {
    val actions = listOf(
        ActionDefinition("open_camera", "Open camera", "Launch the phone camera app."),
        ActionDefinition("open_settings", "Open settings", "Open Android system settings."),
        ActionDefinition("open_calculator", "Open calculator", "Launch an installed calculator."),
        ActionDefinition("show_palette", "Action palette", "Show a quick action confirmation.")
    )

    fun execute(context: Context, actionId: String): ActionResult {
        return try {
            val intent = when (actionId) {
                "open_camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                "open_settings" -> Intent(Settings.ACTION_SETTINGS)
                "open_calculator" -> {
                    val calculator = context.packageManager.queryIntentActivities(
                        Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"), 0
                    ).firstOrNull()?.activityInfo
                    if (calculator == null) {
                        return ActionResult.Unsupported("No calculator app is installed.")
                    }
                    Intent(Intent.ACTION_MAIN).setClassName(calculator.packageName, calculator.name)
                }
                "show_palette" -> return ActionResult.Success
                else -> return ActionResult.Unsupported("This action is not available in this build.")
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failed(e.message ?: "Android could not start that action.")
        }
    }
}
