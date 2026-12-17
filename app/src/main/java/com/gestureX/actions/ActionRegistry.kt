package com.gestureX.actions

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.hardware.camera2.CameraManager
import android.app.NotificationManager
import android.provider.Settings.System
import android.content.pm.PackageManager
import android.Manifest
import android.os.PowerManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent

class ActionRegistry {
    companion object { private val torchState = mutableMapOf<String, Boolean>() }
    val actions = listOf(
        ActionDefinition("launch_app", "Choose an app", "Select any installed app to launch."),
        ActionDefinition("open_camera", "Open camera", "Launch the default camera."),
        ActionDefinition("record_front_video", "Record front camera", "Open video capture requesting the front camera."),
        ActionDefinition("record_back_video", "Record back camera", "Open video capture requesting the rear camera."),
        ActionDefinition("record_audio", "Record audio", "Open the device audio recorder."),
        ActionDefinition("flashlight", "Flashlight", "Toggle the rear LED torch (Camera permission required)."),
        ActionDefinition("open_settings", "Phone settings", "Open Android settings."),
        ActionDefinition("open_calculator", "Calculator", "Launch an installed calculator."),
        ActionDefinition("open_browser", "Open browser", "Open your default web browser."),
        ActionDefinition("open_phone", "Phone dialer", "Open the phone dialer."),
        ActionDefinition("open_messages", "Messages", "Open the messaging app."),
        ActionDefinition("open_calendar", "Calendar", "Open your calendar."),
        ActionDefinition("open_alarm", "Alarm / Clock", "Open your clock and alarms."),
        ActionDefinition("go_back", "Go back", "Perform Android Back."),
        ActionDefinition("go_home", "Go home", "Return to the home screen."),
        ActionDefinition("open_recents", "Recent apps", "Show recent apps."),
        ActionDefinition("notifications", "Notifications", "Open the notification shade."),
        ActionDefinition("quick_settings", "Quick settings", "Open quick settings."),
        ActionDefinition("screenshot", "Take screenshot", "Capture the current screen."),
        ActionDefinition("lock_screen", "Lock screen", "Lock this device."),
        ActionDefinition("scroll_top", "Scroll to top", "Scroll the current page to its beginning."),
        ActionDefinition("screen_rotation", "Rotation settings", "Open auto-rotate controls."),
        ActionDefinition("dnd_settings", "Do Not Disturb", "Open Do Not Disturb controls."),
        ActionDefinition("qr_scanner", "QR / barcode scanner", "Open an installed scanner app."),
        ActionDefinition("brightness", "Brightness", "Open display brightness controls."),
        ActionDefinition("ringer_mode", "Ringer mode", "Open sound and vibration controls."),
        ActionDefinition("music_next", "Next track", "Skip to the next track."),
        ActionDefinition("music_previous", "Previous track", "Go to the previous track."),
        ActionDefinition("volume_up", "Volume up", "Increase media volume."),
        ActionDefinition("volume_down", "Volume down", "Decrease media volume."),
        ActionDefinition("media_play_pause", "Play / pause media", "Toggle music or video playback."),
        ActionDefinition("open_wifi", "Wi-Fi settings", "Open Wi-Fi controls."),
        ActionDefinition("open_bluetooth", "Bluetooth settings", "Open Bluetooth controls."),
        ActionDefinition("open_display", "Display settings", "Open brightness and display settings."),
        ActionDefinition("power_dialog", "Power menu", "Open Android power options."),
        ActionDefinition("split_screen", "Split screen", "Toggle split-screen mode where supported."),
        ActionDefinition("none", "Do nothing", "Disable this gesture.")
    )

    fun execute(context: Context, actionId: String, service: AccessibilityService? = null): ActionResult {
        return try {
            if (actionId.startsWith("launch_app:")) {
                val packageName = actionId.removePrefix("launch_app:")
                if (packageName.isBlank()) return ActionResult.Unsupported("Choose an app first.")
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                    ?: return ActionResult.Unsupported("That app is not installed or cannot be launched.")
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return ActionResult.Success
            }
            when (actionId) {
                "none" -> ActionResult.Success
                "volume_up", "volume_down" -> {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        if (actionId == "volume_up") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ActionResult.Success
                }
                "music_next", "music_previous" -> {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val key = if (actionId == "music_next") KeyEvent.KEYCODE_MEDIA_NEXT else KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
                    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
                    ActionResult.Success
                }
                "flashlight" -> {
                    if (context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return ActionResult.Unsupported("Grant Camera permission to GestureX from Android App permissions, then try again.")
                    val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    val id = manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                        ?: return ActionResult.Unsupported("No rear flashlight was found on this device.")
                    val current = torchState[id] ?: false
                    manager.setTorchMode(id, !current)
                    torchState[id] = !current
                    ActionResult.Success
                }
                "media_play_pause" -> {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
                    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
                    ActionResult.Success
                }
                "go_back" -> global(service, AccessibilityService.GLOBAL_ACTION_BACK)
                "go_home" -> global(service, AccessibilityService.GLOBAL_ACTION_HOME)
                "open_recents" -> global(service, AccessibilityService.GLOBAL_ACTION_RECENTS)
                "notifications" -> global(service, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                "quick_settings" -> global(service, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                "power_dialog" -> global(service, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                "split_screen" -> if (Build.VERSION.SDK_INT >= 24) global(service, AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                    else ActionResult.Unsupported("Split screen requires Android 7 or newer.")
                "screenshot" -> if (Build.VERSION.SDK_INT >= 28) global(service, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                    else ActionResult.Unsupported("Screenshot requires Android 9 or newer.")
                "lock_screen" -> if (Build.VERSION.SDK_INT >= 28) global(service, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                    else ActionResult.Unsupported("Lock screen requires Android 9 or newer.")
                "scroll_top" -> scrollToTop(service)
                "record_front_video" -> launch(context, Intent(MediaStore.ACTION_VIDEO_CAPTURE).putExtra("android.intent.extras.CAMERA_FACING", 1))
                "record_back_video" -> launch(context, Intent(MediaStore.ACTION_VIDEO_CAPTURE).putExtra("android.intent.extras.CAMERA_FACING", 0))
                "record_audio" -> launch(context, Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))
                "screen_rotation" -> launch(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
                "dnd_settings" -> launch(context, if (Build.VERSION.SDK_INT >= 24) Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) else Intent(Settings.ACTION_SOUND_SETTINGS))
                "brightness" -> launch(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
                "ringer_mode" -> launch(context, Intent(Settings.ACTION_SOUND_SETTINGS))
                "qr_scanner" -> {
                    val scanIntent = Intent("com.google.zxing.client.android.SCAN")
                    launch(context, scanIntent)
                }
                else -> {
                    val intent = when (actionId) {
                        "open_camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                        "open_settings" -> Intent(Settings.ACTION_SETTINGS)
                        "open_wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                        "open_bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        "open_display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                        "open_calculator" -> {
                            val calculator = context.packageManager.queryIntentActivities(
                                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"), 0
                            ).firstOrNull()?.activityInfo
                                ?: return ActionResult.Unsupported("No calculator app was found.")
                            Intent(Intent.ACTION_MAIN).setClassName(calculator.packageName, calculator.name)
                        }
                        "open_browser" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                        "open_phone" -> Intent(Intent.ACTION_DIAL)
                        "open_messages" -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
                        "open_calendar" -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                        "open_alarm" -> Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_ALARM")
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

    private fun launch(context: Context, intent: Intent): ActionResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) return ActionResult.Unsupported("No compatible app is installed for this action.")
        context.startActivity(intent)
        return ActionResult.Success
    }

    private fun scrollToTop(service: AccessibilityService?): ActionResult {
        if (service == null) return ActionResult.Unsupported("Enable GestureX Accessibility service first.")
        val root = service.rootInActiveWindow ?: return ActionResult.Unsupported("The current app does not expose a scrollable page.")
        fun find(node: android.view.accessibility.AccessibilityNodeInfo): android.view.accessibility.AccessibilityNodeInfo? {
            if (node.isScrollable) return android.view.accessibility.AccessibilityNodeInfo.obtain(node)
            for (i in 0 until node.childCount) { val child = node.getChild(i) ?: continue; val found = find(child); if (found != null) return found }
            return null
        }
        val target = find(root) ?: return ActionResult.Unsupported("No scrollable area was found on this screen.")
        return try {
            val ok = if (Build.VERSION.SDK_INT >= 23) target.performAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_TO_POSITION.id, android.os.Bundle().apply { putInt(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_ROW_INT, 0); putInt(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_COLUMN_INT, 0) }) else false
            if (ok) ActionResult.Success else if (target.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) ActionResult.Success else ActionResult.Unsupported("This app does not support scrolling to the top.")
        } finally { target.recycle(); root.recycle() }
    }

    private fun global(service: AccessibilityService?, action: Int): ActionResult {
        if (service == null) return ActionResult.Unsupported("Enable the GestureX Accessibility service first.")
        return if (service.performGlobalAction(action)) ActionResult.Success
        else ActionResult.Failed("Android did not perform this system action.")
    }
}
