package com.gestureX

import android.content.Intent
import android.Manifest
import android.widget.Toast
import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.viewinterop.AndroidView
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gestureX.data.GestureXSettings
import com.gestureX.data.SettingsRepository
import com.gestureX.ads.UnityAdsController
import com.gestureX.ads.PremiumExpiryNotifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class GestureXPalette(val ink: Color, val canvas: Color, val muted: Color, val primaryText: Color, val secondaryText: Color, val cardSurface: Color, val accentSurface: Color)
private val DarkPalette = GestureXPalette(Color(0xFF141414), Color(0xFF08090B), Color(0xFFB8BEC8), Color(0xFFF7F8FA), Color(0xFFB8BEC8), Color(0xFF171A20), Color(0xFF2A190F))
private val LightPalette = GestureXPalette(Color(0xFFF3F4F6), Color(0xFFF7F8FA), Color(0xFF626B78), Color(0xFF151922), Color(0xFF626B78), Color(0xFFFFFFFF), Color(0xFFFFE8D8))
private val LocalGestureXPalette = compositionLocalOf { DarkPalette }
private val Ink: Color @Composable get() = LocalGestureXPalette.current.ink
private val Indigo = Color(0xFFFF6A00)
private val Canvas: Color @Composable get() = LocalGestureXPalette.current.canvas
private val Muted: Color @Composable get() = LocalGestureXPalette.current.muted
private val PrimaryText: Color @Composable get() = LocalGestureXPalette.current.primaryText
private val SecondaryText: Color @Composable get() = LocalGestureXPalette.current.secondaryText
private val CardSurface: Color @Composable get() = LocalGestureXPalette.current.cardSurface
private val AccentSurface: Color @Composable get() = LocalGestureXPalette.current.accentSurface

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
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        setContent { GestureXNavigation() }
    }
}

class GestureXViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settings
    fun setEnabled(enabled: Boolean) = viewModelScope.launch { repository.setOverlayEnabled(enabled) }
    fun finishOnboarding() = viewModelScope.launch { repository.setOnboardingComplete(true) }
    fun setAction(gesture: String, action: String) = viewModelScope.launch { repository.setGestureAction(gesture, action) }
    fun unlockGesture(gesture: String) = viewModelScope.launch { repository.unlockGesture(gesture) }
    fun selectPremiumPlan(days: Int) = viewModelScope.launch { repository.selectPremiumPlan(days) }
    fun recordPremiumAd(onActivated: (Long?) -> Unit) = viewModelScope.launch { onActivated(repository.recordPremiumAd()) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { repository.setHapticFeedback(enabled) }
    fun setThemeMode(mode: String) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setPosition(value: String) = viewModelScope.launch { repository.setOverlayPosition(value) }
    fun setSize(value: String) = viewModelScope.launch { repository.setOverlaySize(value) }
}

private class GestureXViewModelFactory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = GestureXViewModel(repository) as T
}

@Composable
private fun GestureXTheme(themeMode: String, content: @Composable () -> Unit) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (themeMode) { "dark" -> true; "light" -> false; else -> systemDark }
    val palette = if (dark) DarkPalette else LightPalette
    val context = LocalContext.current
    SideEffect {
        val window = (context as? android.app.Activity)?.window ?: return@SideEffect
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
    }
    CompositionLocalProvider(LocalGestureXPalette provides palette) {
        MaterialTheme(colorScheme = if (dark) darkColorScheme(
            primary = Indigo, secondary = Color(0xFFFFB15C), background = palette.canvas, surface = palette.cardSurface,
            onBackground = palette.primaryText, onSurface = palette.primaryText, surfaceVariant = Color(0xFF22262E),
            onSurfaceVariant = palette.secondaryText, primaryContainer = palette.accentSurface,
            onPrimaryContainer = Color(0xFFFFD8C2)
        ) else lightColorScheme(
            primary = Indigo, secondary = Color(0xFFB84A00), background = palette.canvas, surface = palette.cardSurface,
            onBackground = palette.primaryText, onSurface = palette.primaryText, surfaceVariant = Color(0xFFE9EDF2),
            onSurfaceVariant = palette.secondaryText, primaryContainer = palette.accentSurface,
            onPrimaryContainer = Color(0xFF572000)
        ), content = content)
    }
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
    var showAdsConsent by remember { mutableStateOf(false) }
    val runtimePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        val cameraOk = results[Manifest.permission.CAMERA] ?: (context.checkSelfPermission(Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED)
        val notificationOk = android.os.Build.VERSION.SDK_INT < 33 || (results[Manifest.permission.POST_NOTIFICATIONS] ?: false)
        if (!cameraOk || !notificationOk) Toast.makeText(context, "Camera and notification permissions can be enabled later in Android App settings.", Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(Unit) {
        delay(950)
        splashVisible = false
        UnityAdsController.initializeIfConsentSaved(context)
        val requested = mutableListOf<String>()
        if (context.checkSelfPermission(Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) requested.add(Manifest.permission.CAMERA)
        if (android.os.Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) requested.add(Manifest.permission.POST_NOTIFICATIONS)
        if (requested.isNotEmpty()) runtimePermissionLauncher.launch(requested.toTypedArray())
    }
    LaunchedEffect(settings, splashVisible) {
        if (!splashVisible && settings != null && !UnityAdsController.hasConsentChoice(context)) {
            showAdsConsent = true
        }
    }
    if (splashVisible || settings == null) { GestureXTheme("system") { LaunchSplash() }; return }
    val loadedSettings = settings ?: GestureXSettings()
    val start = if (loadedSettings.onboardingComplete) "home" else "welcome"
    GestureXTheme(loadedSettings.themeMode) {
    NavHost(navController = nav, startDestination = start) {
        composable("welcome") {
            WelcomeScreen {
                vm.finishOnboarding()
                nav.navigate("home") { popUpTo("welcome") { inclusive = true } }
            }
        }
        composable("home") {
            val activity = context as? android.app.Activity
            DashboardScreen(loadedSettings, vm::setEnabled,
                { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                { if (activity != null) UnityAdsController.maybeShowInterstitial(activity) { nav.navigate("mappings") } else nav.navigate("mappings") },
                { if (activity != null) UnityAdsController.maybeShowInterstitial(activity) { nav.navigate("diagnostics") } else nav.navigate("diagnostics") },
                vm::setPosition, vm::setSize, vm::setHapticFeedback, vm::setThemeMode,
                { if (activity != null) UnityAdsController.maybeShowInterstitial(activity) { nav.navigate("updates") } else nav.navigate("updates") },
                { showAdsConsent = true },
                { nav.navigate("premium") })
        }
        composable("mappings") {
            MappingScreen(loadedSettings, vm::setAction, onRequestUnlock = { gesture ->
                UnityAdsController.showRewarded(
                    context,
                    onRewarded = {
                        vm.unlockGesture(gesture)
                        vm.recordPremiumAd { expiry ->
                            if (expiry != null) {
                                PremiumExpiryNotifier.schedule(context, expiry)
                                Toast.makeText(context, "Gesture unlocked! Premium is now active.", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Gesture unlocked! Ad also added to Premium progress.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onUnavailable = {
                        Toast.makeText(context, "Rewarded ad is not ready yet. Please try again in a moment.", Toast.LENGTH_LONG).show()
                    }
                )
            }) { nav.popBackStack() }
        }
        composable("premium") {
            PremiumScreen(
                settings = loadedSettings,
                onSelectPlan = vm::selectPremiumPlan,
                onWatchAd = {
                    UnityAdsController.showRewarded(
                        context,
                        onRewarded = {
                            vm.recordPremiumAd { expiry ->
                                if (expiry != null) {
                                    PremiumExpiryNotifier.schedule(context, expiry)
                                    Toast.makeText(context, "Premium activated! Enjoy your pass.", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Ad counted! Keep going to unlock Premium.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onUnavailable = {
                            Toast.makeText(context, "Rewarded ad is not ready yet. Please try again.", Toast.LENGTH_LONG).show()
                        }
                    )
                },
                onBack = { nav.popBackStack() }
            )
        }
        composable("diagnostics") { DiagnosticsScreen(loadedSettings) { nav.popBackStack() } }
        composable("updates") { UpdateScreen { nav.popBackStack() } }
    }
    if (showAdsConsent) {
        AlertDialog(
            onDismissRequest = {
                showAdsConsent = false
            },
            title = { Text("GestureX ad privacy") },
            text = {
                Text("GestureX uses Unity Ads to keep the app free. The ad partner may process device identifiers and app activity to deliver and measure ads. Choose whether to allow personalized advertising. You can change this choice later in Ad privacy choices.")
            },
            confirmButton = {
                TextButton(onClick = {
                    UnityAdsController.saveConsentAndInitialize(context, true)
                    showAdsConsent = false
                }) { Text("Allow personalized ads") }
            },
            dismissButton = {
                TextButton(onClick = {
                    UnityAdsController.saveConsentAndInitialize(context, false)
                    showAdsConsent = false
                }) { Text("Contextual ads only") }
            }
        )
    }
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
    onMappings: () -> Unit, onDiagnostics: () -> Unit,
    setPosition: (String) -> Unit, setSize: (String) -> Unit, setHapticFeedback: (Boolean) -> Unit,
    setThemeMode: (String) -> Unit, onUpdates: () -> Unit, onAdPrivacy: () -> Unit, onPremium: () -> Unit
) {
    var supporterBadge by remember { mutableStateOf(false) }
    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }
    var showPosition by remember { mutableStateOf(false) }
    var showSize by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Toast.makeText(context, if (granted) "Camera permission enabled for flashlight." else "Camera permission is needed for the flashlight shortcut.", Toast.LENGTH_SHORT).show()
    }
    AnimatedVisibility(
        visible = contentVisible,
        enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 24 }, animationSpec = tween(300)),
        modifier = Modifier.fillMaxSize()
    ) {
      Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Ink, Canvas, Canvas)))
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painter = androidx.compose.ui.res.painterResource(id = R.drawable.gesturex_logo), contentDescription = "GestureX logo", modifier = Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("GESTUREX", color = PrimaryText, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                    Text("SMART SHORTCUT CONTROL", color = Muted, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                Surface(color = AccentSurface, shape = RoundedCornerShape(50)) {
                    Text("MOBILE", Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = Color(0xFFFFA15A),
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = CardSurface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Gesture zone", color = Muted, style = MaterialTheme.typography.labelLarge)
                            Text(if (settings.overlayEnabled) "Active and ready" else "Currently disabled",
                                color = PrimaryText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        }
                        Surface(color = if (settings.overlayEnabled) Color(0xFFDCF7E8) else AccentSurface, shape = RoundedCornerShape(14.dp)) {
                            Text(if (settings.overlayEnabled) "ON" else "OFF", Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                color = if (settings.overlayEnabled) Color(0xFF167447) else MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Black)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable gesture controls", Modifier.weight(1f), color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Switch(checked = settings.overlayEnabled, onCheckedChange = onToggle)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("TAP", "DOUBLE", "HOLD", "SWIPE").forEach { label ->
                            Surface(modifier = Modifier.weight(1f), color = Color(0xFF292E37), shape = RoundedCornerShape(10.dp)) {
                                Text(label, Modifier.padding(vertical = 9.dp), color = Color(0xFFFFB27A),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Button(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White)) {
                        Text("OPEN ACCESSIBILITY SETTINGS", fontWeight = FontWeight.ExtraBold)
                    }
                    Text("Allow GestureX in Android Accessibility settings to activate system-wide shortcuts.",
                        color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("QUICK SETUP", color = SecondaryText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
            ActionRow("Gesture actions", "Set what each tap, hold or swipe does", "✦", onMappings)
            Text("PERSONALIZE", color = SecondaryText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", color = PrimaryText, fontWeight = FontWeight.Bold)
                    Text("Choose your app theme", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("dark" to "Dark", "system" to "System", "light" to "Light").forEach { (mode, label) ->
                            FilterChip(selected = settings.themeMode == mode, onClick = { setThemeMode(mode) }, label = { Text(label) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            SettingRow("Camera position",
                when(settings.overlayPosition) { "right" -> "Right side"; "left" -> "Left side"; "center" -> "Center"; else -> "Auto detect camera" }, "⌖") {
                showPosition = true
            }
            SettingRow("Touch-zone size", settings.overlaySize.replaceFirstChar { it.uppercase() }, "▭") { showSize = true }
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Haptic feedback", color = PrimaryText, fontWeight = FontWeight.Bold)
                        Text("Vibrate when a gesture is detected", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.hapticFeedback, onCheckedChange = setHapticFeedback)
                }
            }
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("SUPPORT GESTUREX", color = PrimaryText, fontWeight = FontWeight.Bold)
                    Text("Watch an optional video ad to help keep GestureX free for everyone.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (supporterBadge) {
                        Text("✦ Thanks for supporting GestureX today!", color = Color(0xFFFFA15A), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            UnityAdsController.showRewarded(
                                context = context,
                                onRewarded = {
                                    supporterBadge = true
                                    Toast.makeText(context, "Thanks for supporting GestureX!", Toast.LENGTH_LONG).show()
                                },
                                onUnavailable = {
                                    Toast.makeText(context, "Video is not ready yet. Please try again shortly.", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00), contentColor = Color.White)
                    ) { Text("WATCH VIDEO • OPTIONAL", fontWeight = FontWeight.Bold) }
                }
            }
            ActionRow("Earn Premium", "Watch Rewarded Ads for 7-day or 30-day Premium", "✦", onPremium)
            Text("MORE", color = SecondaryText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
            ActionRow("App updates", "Check for the latest GestureX version", "↻", onUpdates)
            ActionRow("Device diagnostics", "Review your current settings", "ⓘ", onDiagnostics)
            SettingRow("Ad privacy choices", if (UnityAdsController.personalizedAdsAllowed(context)) "Personalized ads allowed • Tap to change" else "Contextual ads only • Tap to change", "◉", onAdPrivacy)
            Text("Your settings stay on this phone. Camera cutout detection depends on Android device support.",
                color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Canvas).navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            UnityBannerAd()
        }
      }
    }
    if (showPosition) ChoiceDialog("Camera position",
        listOf("auto" to "Auto detect", "right" to "Right side", "left" to "Left side", "center" to "Center"),
        settings.overlayPosition, { setPosition(it); showPosition = false }) { showPosition = false }
    if (showSize) ChoiceDialog("Gesture area size",
        listOf("auto" to "Balanced", "small" to "Slim", "medium" to "Balanced", "large" to "Wide"),
        settings.overlaySize, { setSize(it); showSize = false }) { showSize = false }
}


@Composable
// Unity Ads banner is hosted in a dedicated bottom container, separate from gesture controls.
private fun UnityBannerAd() {
    val context = LocalContext.current
    val container = remember(context) { FrameLayout(context) }
    var bannerLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(container) {
        while (!UnityAdsController.isReady()) delay(500)
        while (!bannerLoaded && !PremiumExpiryNotifier.isPremiumActive(context)) {
            UnityAdsController.loadBanner(context) { adView ->
                if (adView != null) {
                    container.post {
                        (adView.parent as? ViewGroup)?.removeView(adView)
                        container.removeAllViews()
                        container.addView(adView, FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        ))
                        bannerLoaded = true
                    }
                }
            }
            delay(15_000)
        }
    }
    DisposableEffect(container) {
        onDispose { container.removeAllViews() }
    }
    AndroidView(
        factory = { container },
        modifier = Modifier.fillMaxWidth().height(if (PremiumExpiryNotifier.isPremiumActive(context)) 0.dp else 50.dp)
    )
}

@Composable
private fun ActionRow(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface, contentColor = PrimaryText)) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(color = AccentSurface, shape = RoundedCornerShape(14.dp)) { Text(icon, Modifier.padding(12.dp), color = Indigo) }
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
private fun MappingScreen(settings: GestureXSettings, setAction: (String, String) -> Unit, onRequestUnlock: (String) -> Unit, onBack: () -> Unit) {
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
            MappingCard(item.second, item.first, selected, item.third, (settings.isPremium || item.first in settings.unlockedGestures), setAction, onRequestUnlock)
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White)) { Text("Back to dashboard", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun MappingCard(title: String, key: String, selected: String, hint: String, isUnlocked: Boolean, setAction: (String, String) -> Unit, onRequestUnlock: (String) -> Unit) {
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
        Modifier.fillMaxWidth().heightIn(min = 88.dp).clickable { if (isUnlocked) expanded = true else onRequestUnlock(key) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface, contentColor = PrimaryText)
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
                if (!isUnlocked) Text("WATCH AD TO UNLOCK", color = Color(0xFFFF9A50), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "ACTION  ·  ${selectedApp ?: (selectedOption?.icon.orEmpty() + " " + (selectedOption?.title ?: "Choose action"))}",
                    color = Color(0xFFFF9A50), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold
                )
            }
            Text(if (isUnlocked) "›" else "🔒", color = if (isUnlocked) Muted else Color(0xFFFF9A50), style = MaterialTheme.typography.headlineMedium)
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
private fun PremiumScreen(
    settings: GestureXSettings,
    onSelectPlan: (Int) -> Unit,
    onWatchAd: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val required = settings.premiumAdsRequired
    val progress = settings.premiumAdCount.coerceIn(0, required)
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Canvas)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("GESTUREX PREMIUM", color = PrimaryText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Text("No money. Watch Rewarded Ads and earn Premium time.", color = SecondaryText)
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF21170F))) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (settings.isPremium) "PREMIUM ACTIVE" else "YOUR PREMIUM STATUS",
                    color = Color(0xFFFFA15A), fontWeight = FontWeight.ExtraBold)
                Text(
                    if (settings.isPremium) "${settings.premiumDaysLeft} days remaining"
                    else "${progress} / ${required} ads completed",
                    color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black
                )
                if (settings.isPremium) {
                    Text("All gestures are unlocked until your pass expires.", color = Color(0xFFFFD9C2))
                } else {
                    LinearProgressIndicator(
                        progress = { progress.toFloat() / required.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFFF8A36),
                        trackColor = Color(0xFF49301F)
                    )
                }
            }
        }
        Text("CHOOSE YOUR AD PLAN", color = Color(0xFFFFA15A), fontWeight = FontWeight.ExtraBold)
        Card(
            Modifier.fillMaxWidth().clickable { onSelectPlan(7) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = if (settings.premiumPlanDays == 7) Color(0xFF342012) else CardSurface)
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("WEEKLY PREMIUM", color = PrimaryText, fontWeight = FontWeight.Black)
                    Text("Watch 4 complete ads • Premium for 7 days", color = SecondaryText)
                }
                RadioButton(selected = settings.premiumPlanDays == 7, onClick = { onSelectPlan(7) })
            }
        }
        Card(
            Modifier.fillMaxWidth().clickable { onSelectPlan(30) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = if (settings.premiumPlanDays == 30) Color(0xFF342012) else CardSurface)
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("MONTHLY PREMIUM", color = PrimaryText, fontWeight = FontWeight.Black)
                    Text("Watch 7 complete ads • Premium for 30 days", color = SecondaryText)
                }
                RadioButton(selected = settings.premiumPlanDays == 30, onClick = { onSelectPlan(30) })
            }
        }
        Card(
            Modifier.fillMaxWidth().clickable { onSelectPlan(365) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = if (settings.premiumPlanDays == 365) Color(0xFF342012) else CardSurface)
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("YEARLY PREMIUM", color = PrimaryText, fontWeight = FontWeight.Black)
                    Text("Watch 15 complete ads • Premium for 365 days", color = SecondaryText)
                }
                RadioButton(selected = settings.premiumPlanDays == 365, onClick = { onSelectPlan(365) })
            }
        }
        Button(
            onClick = onWatchAd,
            enabled = !settings.isPremium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00), contentColor = Color.White)
        ) {
            Text(if (settings.isPremium) "PREMIUM ACTIVE" else "WATCH REWARDED AD", fontWeight = FontWeight.ExtraBold)
        }
        Text(
            "Only fully completed Rewarded Ads count. Closing an ad early does not add progress. Your selected plan's ad progress is saved on this device.",
            color = Muted, style = MaterialTheme.typography.bodySmall
        )
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF343A45))) {
            Text("Back")
        }
    }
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
