package com.gestureX

import android.content.Intent
import android.Manifest
import android.widget.Toast
import android.os.Bundle
import android.graphics.Color as AndroidColor
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gestureX.data.GestureXSettings
import com.gestureX.data.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Ink = Color(0xFF141414)
private val Indigo = Color(0xFFFF6A00)
private val Canvas = Color(0xFF08090B)
private val Muted = Color(0xFFB8BEC8)
private val PrimaryText = Color(0xFFF7F8FA)
private val SecondaryText = Color(0xFFB8BEC8)
private val CardSurface = Color(0xFF171A20)
private val AccentSurface = Color(0xFF2A190F)

private data class ActionOption(val id: String, val title: String, val detail: String, val icon: String)
private data class LaunchableApp(val label: String, val packageName: String)
private val actionOptions = listOf(
    ActionOption("launch_app", "Choose an app", "Pick an installed app to launch", "📲"),
    ActionOption("open_camera", "Open camera", "Launch the default camera", "📷"),
    ActionOption("record_front_video", "Record front camera", "Open video capture with front camera requested", "🤳"),
    ActionOption("record_back_video", "Record back camera", "Open video capture with rear camera requested", "🎥"),
    ActionOption("record_audio", "Record audio", "Open the phone audio recorder", "🎙️"),
    ActionOption("flashlight", "Flashlight", "Toggle the rear LED torch", "🔦"),
    ActionOption("open_settings", "Phone settings", "Open Android settings", "⚙️"),
    ActionOption("open_calculator", "Calculator", "Open your calculator app", "🧮"),
    ActionOption("open_browser", "Open browser", "Launch your default browser", "🌐"),
    ActionOption("open_phone", "Phone dialer", "Open the dial pad", "☎️"),
    ActionOption("open_messages", "Messages", "Open your messaging app", "✉️"),
    ActionOption("open_calendar", "Calendar", "Open your calendar", "📅"),
    ActionOption("open_alarm", "Alarm / Clock", "Open clock and alarms", "⏰"),
    ActionOption("go_back", "Go back", "Perform Android Back", "↩"),
    ActionOption("go_home", "Go home", "Return to the home screen", "⌂"),
    ActionOption("open_recents", "Recent apps", "Show recently used apps", "▣"),
    ActionOption("notifications", "Notifications", "Open the notification shade", "🔔"),
    ActionOption("quick_settings", "Quick settings", "Open Wi-Fi, Bluetooth and more", "☷"),
    ActionOption("screenshot", "Take screenshot", "Capture the current screen", "▧"),
    ActionOption("lock_screen", "Lock screen", "Lock the phone", "🔒"),
    ActionOption("scroll_top", "Scroll to top", "Scroll the current page to its beginning", "⬆️"),
    ActionOption("screen_rotation", "Rotation settings", "Open auto-rotate controls", "🔄"),
    ActionOption("dnd_settings", "Do Not Disturb", "Open Do Not Disturb controls", "🔕"),
    ActionOption("qr_scanner", "QR / barcode scanner", "Open an installed scanner app", "▦"),
    ActionOption("brightness", "Brightness", "Open display brightness controls", "☀️"),
    ActionOption("ringer_mode", "Ringer mode", "Open sound and vibration controls", "🔔"),
    ActionOption("music_next", "Next track", "Skip to the next track", "⏭️"),
    ActionOption("music_previous", "Previous track", "Go to the previous track", "⏮️"),
    ActionOption("volume_up", "Volume up", "Increase media volume", "＋"),
    ActionOption("volume_down", "Volume down", "Decrease media volume", "－"),
    ActionOption("media_play_pause", "Play / pause media", "Toggle music or video", "⏯"),
    ActionOption("open_wifi", "Wi-Fi settings", "Open Wi-Fi controls", "⌁"),
    ActionOption("open_bluetooth", "Bluetooth settings", "Open Bluetooth controls", "ᛒ"),
    ActionOption("open_display", "Display settings", "Brightness and display controls", "☼"),
    ActionOption("power_dialog", "Power menu", "Open Android power options", "⏻"),
    ActionOption("split_screen", "Split screen", "Use two apps together where supported", "▥"),
    ActionOption("none", "Do nothing", "Disable this gesture", "—")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.rgb(8, 9, 11)
        window.navigationBarColor = AndroidColor.rgb(8, 9, 11)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
        setContent { GestureXTheme { GestureXNavigation() } }
    }
}

class GestureXViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settings
    fun setEnabled(enabled: Boolean) = viewModelScope.launch { repository.setOverlayEnabled(enabled) }
    fun finishOnboarding() = viewModelScope.launch { repository.setOnboardingComplete(true) }
    fun setAction(gesture: String, action: String) = viewModelScope.launch { repository.setGestureAction(gesture, action) }
    fun saveCustomGesture(path: String, action: String) = viewModelScope.launch { repository.saveCustomGesture(path, action) }
    fun clearCustomGesture() = viewModelScope.launch { repository.clearCustomGesture() }
    fun setPosition(value: String) = viewModelScope.launch { repository.setOverlayPosition(value) }
    fun setSize(value: String) = viewModelScope.launch { repository.setOverlaySize(value) }
}

private class GestureXViewModelFactory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = GestureXViewModel(repository) as T
}

@Composable
private fun GestureXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Indigo, secondary = Color(0xFFFFB15C),
            background = Canvas, surface = CardSurface,
            onBackground = PrimaryText, onSurface = PrimaryText,
            surfaceVariant = Color(0xFF22262E), onSurfaceVariant = SecondaryText,
            primaryContainer = AccentSurface, onPrimaryContainer = Color(0xFFFFD8C2),
            secondaryContainer = Color(0xFF332014), onSecondaryContainer = Color(0xFFFFE4D2)
        ),
        content = content
    )
}

@Composable
private fun GestureXNavigation() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val vm: GestureXViewModel = viewModel(factory = remember {
        GestureXViewModelFactory(SettingsRepository(context.applicationContext))
    })
    var settings by remember { mutableStateOf<GestureXSettings?>(null) }
    LaunchedEffect(vm) { vm.settings.collect { settings = it } }
    var splashVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(950); splashVisible = false }
    if (splashVisible || settings == null) { LaunchSplash(); return }
    val loadedSettings = settings ?: GestureXSettings()
    val start = if (loadedSettings.onboardingComplete) "home" else "welcome"
    NavHost(navController = nav, startDestination = start) {
        composable("welcome") {
            WelcomeScreen {
                vm.finishOnboarding()
                nav.navigate("home") { popUpTo("welcome") { inclusive = true } }
            }
        }
        composable("home") {
            DashboardScreen(loadedSettings, vm::setEnabled,
                { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                { nav.navigate("mappings") }, { nav.navigate("custom") }, { nav.navigate("diagnostics") },
                vm::setPosition, vm::setSize)
        }
        composable("mappings") { MappingScreen(loadedSettings, vm::setAction) { nav.popBackStack() } }
        composable("custom") { CustomGestureScreen(loadedSettings, vm::saveCustomGesture, vm::clearCustomGesture) { nav.popBackStack() } }
        composable("diagnostics") { DiagnosticsScreen(loadedSettings) { nav.popBackStack() } }
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(100); entered = true }
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Brush.linearGradient(listOf(Ink, Color(0xFF26150C)))).padding(26.dp)) {
        AnimatedVisibility(visible = entered, enter = fadeIn(tween(650)) + slideInVertically(initialOffsetY = { it / 5 }, animationSpec = tween(650, easing = FastOutSlowInEasing)), modifier = Modifier.align(Alignment.Center)) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("GESTUREX", color = Color(0xFFBFC8FF), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Your camera.\nYour shortcuts.", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Text("Turn the camera cutout area into a smart gesture controller. You decide what every tap, hold or swipe does.", color = Color(0xFFD9DDF0))
            Surface(color = Color.White.copy(alpha = .10f), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("●", color = Color(0xFF9DAAFF), style = MaterialTheme.typography.displayLarge)
                    Text("TAP  •  DOUBLE TAP  •  HOLD  •  SWIPE", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(16.dp)) { Text("Let's get started") }
        }
        }
    }
}

@Composable
private fun LaunchSplash() {
    val pulse = rememberInfiniteTransition(label = "splash-pulse").animateFloat(
        initialValue = 0.84f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "pulse"
    )
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF321707), Canvas, Canvas))), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(modifier = Modifier.size(94.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, color = Color(0xFFFF6A00).copy(alpha = .13f), shape = CircleShape) {
                Box(contentAlignment = Alignment.Center) { Text("GX", color = Color(0xFFFF7A1A), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black) }
            }
            Text("GESTUREX", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            Text("SMART CAMERA SHORTCUTS", color = Color(0xFFFFA15A), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DashboardScreen(
    settings: GestureXSettings, onToggle: (Boolean) -> Unit, onOpenPermissions: () -> Unit,
    onMappings: () -> Unit, onCustomGesture: () -> Unit, onDiagnostics: () -> Unit,
    setPosition: (String) -> Unit, setSize: (String) -> Unit
) {
    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(120); contentVisible = true }
    var showPosition by remember { mutableStateOf(false) }
    var showSize by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Toast.makeText(context, if (granted) "Camera permission enabled for flashlight." else "Camera permission is needed for the flashlight shortcut.", Toast.LENGTH_SHORT).show()
    }
    AnimatedVisibility(visible = contentVisible, enter = fadeIn(tween(520)) + slideInVertically(initialOffsetY = { it / 12 }, animationSpec = tween(520, easing = FastOutSlowInEasing))) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Canvas).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GestureX", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryText)
            }
        }
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Ink)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (settings.overlayEnabled) "Gesture zone is ON" else "Gesture zone is OFF", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(if (settings.overlayEnabled) "Your shortcuts are ready" else "Switch it on to start using gestures", color = Color(0xFFB8C1D9), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.overlayEnabled, onCheckedChange = onToggle)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TAP", "2× TAP", "HOLD", "SWIPE").forEach {
                        Surface(color = Color.White.copy(alpha = .12f), shape = RoundedCornerShape(10.dp)) {
                            Text(it, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Button(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00))) {
                    Text("Accessibility permission settings")
                }
                Text("Android asks you to enable GestureX manually. This is required for system shortcuts.", color = Color(0xFFB8C1D9), style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("PERSONALIZE", color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        ActionRow("Gesture actions", "Configure tap, double tap, long press and swipe", "✦", onMappings)
        ActionRow("Create your own gesture", if (settings.customGesturePath.isBlank()) "Draw and save a personal gesture" else "1 custom gesture saved · Tap to edit", "✎", onCustomGesture)
        Text("CAMERA CUTOUT", color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        SettingRow("Position", when(settings.overlayPosition) { "right" -> "Right side"; "left" -> "Left side"; "center" -> "Center"; else -> "Auto detect camera" }, "⌖") { showPosition = true }
        SettingRow("Touch-zone thickness", settings.overlaySize.replaceFirstChar { it.uppercase() }, "▭") { showSize = true }
        ActionRow("Device diagnostics", "View saved settings and detection mode", "ⓘ", onDiagnostics)
        Text("Your preferences stay on this phone. Camera cutout detection depends on Android device support.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
    }
    if (showPosition) ChoiceDialog("Camera position", listOf("auto" to "Auto detect", "right" to "Right side", "left" to "Left side", "center" to "Center"), settings.overlayPosition, { setPosition(it); showPosition = false }) { showPosition = false }
    if (showSize) ChoiceDialog("Gesture area size", listOf("auto" to "Balanced", "small" to "Slim", "medium" to "Balanced", "large" to "Wide"), settings.overlaySize, { setSize(it); showSize = false }) { showSize = false }
}

@Composable
private fun ActionRow(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface, contentColor = PrimaryText)) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(color = Color(0xFF123346), shape = RoundedCornerShape(14.dp)) { Text(icon, Modifier.padding(12.dp), color = Indigo) }
            Column(Modifier.weight(1f)) {
                Text(title, color = PrimaryText, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = Muted, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun SettingRow(title: String, value: String, icon: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface, contentColor = PrimaryText)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = Indigo, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = PrimaryText, fontWeight = FontWeight.SemiBold)
                Text(value, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = Muted, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ChoiceDialog(title: String, options: List<Pair<String, String>>, selected: String, choose: (String) -> Unit, dismiss: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Column { options.forEach { (id, label) ->
            Row(Modifier.fillMaxWidth().clickable { choose(id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == id, onClick = { choose(id) })
                Text(label, Modifier.padding(start = 8.dp))
            }
        } } }, confirmButton = { TextButton(onClick = dismiss) { Text("Close") } })
}

@Composable
private fun MappingScreen(settings: GestureXSettings, setAction: (String, String) -> Unit, onBack: () -> Unit) {
    val mappings = listOf(
        Triple("single_tap", "Single tap", "One quick touch") to settings.singleTapAction,
        Triple("double_tap", "Double tap", "Tap twice quickly") to settings.doubleTapAction,
        Triple("long_press", "Long press", "Touch and hold") to settings.longPressAction,
        Triple("swipe", "Swipe", "One-finger swipe in any direction") to settings.swipeAction
    )
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("GestureX", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryText)
        Text("These four gestures use one finger on the same camera touch zone.", color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        mappings.forEach { (item, selected) ->
            MappingCard(item.second, item.first, selected, item.third, setAction)
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White)) { Text("Back to dashboard", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun MappingCard(title: String, key: String, selected: String, hint: String, setAction: (String, String) -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var showApps by remember { mutableStateOf(false) }
    var appSearch by remember { mutableStateOf("") }
    val installedApps = remember(context) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(launcherIntent, 0)
            .distinctBy { it.activityInfo.packageName }
            .map {
                LaunchableApp(
                    it.loadLabel(context.packageManager).toString(),
                    it.activityInfo.packageName
                )
            }
            .sortedBy { it.label.lowercase() }
    }
    val selectedApp = if (selected.startsWith("launch_app:")) {
        val packageName = selected.removePrefix("launch_app:")
        installedApps.firstOrNull { it.packageName == packageName }?.label ?: packageName
    } else null
    val selectedOption = actionOptions.firstOrNull { it.id == selected }
    Card(
        Modifier.fillMaxWidth().heightIn(min = 88.dp).clickable { expanded = true },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF191D27), contentColor = PrimaryText)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = Color(0xFF123346), shape = RoundedCornerShape(14.dp)) {
                Text(
                    when (key) { "single_tap" -> "●"; "double_tap" -> "●●"; "long_press" -> "◉"; else -> "↗" },
                    Modifier.padding(13.dp), color = Indigo
                )
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = PrimaryText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(hint, color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                Text(
                    "ACTION  ·  ${selectedApp ?: (selectedOption?.icon.orEmpty() + " " + (selectedOption?.title ?: "Choose action"))}",
                    color = Color(0xFFFF9A50), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold
                )
            }
            Text("›", color = Muted, style = MaterialTheme.typography.headlineMedium)
        }
    }
    if (expanded) AlertDialog(
        onDismissRequest = { expanded = false },
        title = { Text("Choose for $title", color = PrimaryText, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                actionOptions.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp)
                            .clickable {
                                if (option.id == "launch_app") {
                                    expanded = false
                                    showApps = true
                                } else {
                                    setAction(key, option.id)
                                    expanded = false
                                }
                            }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(option.icon, style = MaterialTheme.typography.titleLarge)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(option.title, color = PrimaryText, fontWeight = FontWeight.SemiBold)
                            Text(option.detail, color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                        }
                        RadioButton(
                            selected = selected == option.id,
                            onClick = {
                                if (option.id == "launch_app") {
                                    expanded = false
                                    showApps = true
                                } else {
                                    setAction(key, option.id)
                                    expanded = false
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { expanded = false }) { Text("Close") } }
    )
    if (showApps) {
        val filteredApps = installedApps.filter {
            it.label.contains(appSearch, ignoreCase = true) ||
                it.packageName.contains(appSearch, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showApps = false; appSearch = "" },
            title = { Text("Choose an installed app", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = appSearch,
                        onValueChange = { appSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Search apps", color = SecondaryText) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText, focusedBorderColor = Indigo, unfocusedBorderColor = Color(0xFF59616D), cursorColor = Indigo)
                    )
                    Spacer(Modifier.height(8.dp))
                    if (filteredApps.isEmpty()) {
                        Text("No matching apps found.", color = Muted, modifier = Modifier.padding(12.dp))
                    } else {
                        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                            filteredApps.forEach { app ->
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                                        .clickable {
                                            setAction(key, "launch_app:${app.packageName}")
                                            showApps = false
                                            appSearch = ""
                                        }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(app.label, color = PrimaryText, fontWeight = FontWeight.SemiBold)
                                        Text(app.packageName, color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text("›", color = Indigo, style = MaterialTheme.typography.titleLarge)
                                }
                                HorizontalDivider(color = Color(0xFFEDEFF5))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showApps = false; appSearch = "" }) { Text("Cancel") }
            }
        )
    }
}


@Composable
private fun CustomGestureScreen(settings: GestureXSettings, saveGesture: (String, String) -> Unit, clearGesture: () -> Unit, onBack: () -> Unit) {
    var points by remember { mutableStateOf(listOf<Offset>()) }
    var selectedAction by remember { mutableStateOf(settings.customGestureAction) }
    var chooseAction by remember { mutableStateOf(false) }
    val selected = actionOptions.firstOrNull { it.id == selectedAction }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Create your gesture", color = PrimaryText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Draw one continuous shape with one finger. Keep it simple for reliable recognition in the small camera touch zone.", color = SecondaryText)
        Surface(color = CardSurface, shape = RoundedCornerShape(22.dp)) {
            Canvas(Modifier.fillMaxWidth().height(230.dp).padding(12.dp).pointerInput(Unit) {
                detectDragGestures(onDragStart = { points = listOf(it) }, onDrag = { change, _ -> points = points + change.position; change.consume() })
            }) {
                drawRoundRect(color = Color(0xFF252B35), style = Stroke(width = 2.dp.toPx()))
                if (points.size > 1) {
                    val path = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
                    drawPath(path, color = Color(0xFFFF8A36), style = Stroke(width = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
        }
        Text(if (settings.customGesturePath.isBlank()) "No custom gesture saved" else "A custom gesture is saved", color = Muted)
        OutlinedButton(onClick = { points = emptyList() }, modifier = Modifier.fillMaxWidth()) { Text("Clear drawing") }
        Card(Modifier.fillMaxWidth().clickable { chooseAction = true }, colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Action for this gesture", color = PrimaryText, fontWeight = FontWeight.Bold); Text(selected?.title ?: "Choose an action", color = Color(0xFFFF9A50)) }
                Text("›", color = Muted)
            }
        }
        Button(onClick = {
            if (points.size >= 8) {
                val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }; val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
                val w = (maxX - minX).coerceAtLeast(1f); val h = (maxY - minY).coerceAtLeast(1f)
                val encoded = points.filterIndexed { i, _ -> i % (points.size / 32 + 1) == 0 }.joinToString(";") {
                    ((it.x - minX) / w).toString() + "," + ((it.y - minY) / h).toString()
                }
                if (selectedAction != "none") saveGesture(encoded, selectedAction)
            }
        }, modifier = Modifier.fillMaxWidth(), enabled = points.size >= 8 && selectedAction != "none") { Text("Save custom gesture") }
        if (settings.customGesturePath.isNotBlank()) OutlinedButton(onClick = { clearGesture(); points = emptyList() }, modifier = Modifier.fillMaxWidth()) { Text("Delete saved gesture") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
    if (chooseAction) AlertDialog(onDismissRequest = { chooseAction = false }, title = { Text("Choose gesture action") },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            actionOptions.filter { it.id != "launch_app" }.forEach { option ->
                Row(Modifier.fillMaxWidth().clickable { selectedAction = option.id; chooseAction = false }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(option.icon); Text(option.title, Modifier.weight(1f).padding(start = 10.dp))
                    RadioButton(selectedAction == option.id, onClick = { selectedAction = option.id; chooseAction = false })
                }
            }
        } }, confirmButton = { TextButton(onClick = { chooseAction = false }) { Text("Close") } })
}

@Composable
private fun DiagnosticsScreen(settings: GestureXSettings, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Canvas)
        .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("GestureX", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryText)
        Text("Device diagnostics", color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(
            containerColor = CardSurface, contentColor = PrimaryText)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DiagnosticRow("Gesture zone", if (settings.overlayEnabled) "Enabled" else "Disabled", settings.overlayEnabled)
                DiagnosticRow("Camera position", settings.overlayPosition.replaceFirstChar { it.uppercase() })
                DiagnosticRow("Gesture area size", settings.overlaySize.replaceFirstChar { it.uppercase() })
            }
        }
        Text("GESTURE SHORTCUTS", color = Color(0xFFFFB27A),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(
            containerColor = CardSurface, contentColor = PrimaryText)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DiagnosticRow("Single tap", settings.singleTapAction)
                DiagnosticRow("Double tap", settings.doubleTapAction)
                DiagnosticRow("Long press", settings.longPressAction)
                DiagnosticRow("Swipe", settings.swipeAction)
                DiagnosticRow("Custom gesture", settings.customGesturePath.isBlank().let { if (it) "Not created" else settings.customGestureAction })
                DiagnosticRow("Swipe up", settings.swipeUpAction)
                DiagnosticRow("Swipe down", settings.swipeDownAction)
                DiagnosticRow("Swipe left", settings.swipeLeftAction)
                DiagnosticRow("Swipe right", settings.swipeRightAction)
                DiagnosticRow("Swipe up-left", settings.swipeUpLeftAction)
                DiagnosticRow("Swipe up-right", settings.swipeUpRightAction)
                DiagnosticRow("Swipe down-left", settings.swipeDownLeftAction)
                DiagnosticRow("Swipe down-right", settings.swipeDownRightAction)
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF21170F))) {
            Text("Auto detection uses Android display cutout data when available. If your phone does not expose cutout bounds, GestureX uses the selected fallback position.",
                Modifier.padding(16.dp), color = Color(0xFFFFD9C2), style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White)) {
            Text("Back to dashboard", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, good: Boolean? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = SecondaryText, style = MaterialTheme.typography.bodySmall)
            Text(value, color = PrimaryText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (good != null) Surface(color = if (good) Color(0xFF123B2B) else Color(0xFF3A2117),
            shape = RoundedCornerShape(50)) {
            Text(if (good) "ON" else "OFF", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                color = if (good) Color(0xFF7EF0B1) else Color(0xFFFFB27A),
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}
