package com.gestureX

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GestureXTheme { GestureXNavigation() } }
    }
}

class GestureXViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GestureXSettings())
    fun setEnabled(enabled: Boolean) = viewModelScope.launch { repository.setOverlayEnabled(enabled) }
    fun finishOnboarding() = viewModelScope.launch { repository.setOnboardingComplete(true) }
    fun setAction(gesture: String, action: String) = viewModelScope.launch { repository.setGestureAction(gesture, action) }
}

private class GestureXViewModelFactory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = GestureXViewModel(repository) as T
}

@Composable
private fun GestureXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF4658D8),
            secondary = Color(0xFF00A6A6),
            background = Color(0xFFF5F6FA),
            surface = Color.White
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
    val settings by vm.settings.collectAsState()
    val start = if (settings.onboardingComplete) "home" else "welcome"

    NavHost(navController = nav, startDestination = start) {
        composable("welcome") {
            WelcomeScreen {
                vm.finishOnboarding()
                nav.navigate("home") { popUpTo("welcome") { inclusive = true } }
            }
        }
        composable("home") {
            DashboardScreen(
                settings = settings,
                onToggle = vm::setEnabled,
                onOpenPermissions = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                onMappings = { nav.navigate("mappings") },
                onDiagnostics = { nav.navigate("diagnostics") }
            )
        }
        composable("mappings") { MappingScreen(settings, vm::setAction) { nav.popBackStack() } }
        composable("diagnostics") { DiagnosticsScreen(settings) { nav.popBackStack() } }
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("GESTUREX", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Text("Your screen.\nYour shortcuts.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("Turn a small camera-hole or edge zone into a personal gesture controller. Choose what each tap or hold should do.")
            Spacer(Modifier.height(28.dp))
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE9ECFF))) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("●", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Tap  ·  Double tap  ·  Hold  ·  Swipe", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(28.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Get started") }
        }
    }
}

@Composable
private fun DashboardScreen(
    settings: GestureXSettings,
    onToggle: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onMappings: () -> Unit,
    onDiagnostics: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("GestureX", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Gesture control, right at your camera cutout.", color = Color.Gray)
        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (settings.overlayEnabled) "Shortcut zone enabled" else "Shortcut zone disabled", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (settings.overlayEnabled) "GestureX is ready in its small zone." else "Enable the service and then switch on the shortcut zone.",
                            style = MaterialTheme.typography.bodySmall, color = Color.Gray
                        )
                    }
                    Switch(checked = settings.overlayEnabled, onCheckedChange = onToggle)
                }
                Text("Android requires you to enable the Accessibility service yourself.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth()) { Text("Open Accessibility settings") }
            }
        }
        Text("Quick actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ActionRow("Gesture assignments", "Choose what each gesture does", onMappings)
        ActionRow("Diagnostics", "Check local settings and service status", onDiagnostics)
        ActionRow("Privacy", "Settings stay on this device. No analytics or ads.", {})
        Text("MVP build · Some system actions depend on Android version and device manufacturer.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}

@Composable
private fun MappingScreen(settings: GestureXSettings, setAction: (String, String) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Gesture assignments", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Choose an action for each gesture. Changes are saved locally.")
        MappingCard("Single tap", "single_tap", settings.singleTapAction, setAction)
        MappingCard("Double tap", "double_tap", settings.doubleTapAction, setAction)
        MappingCard("Long press", "long_press", settings.longPressAction, setAction)
        Text("Swipe directions are detected, but swipe-to-action mapping is not part of this MVP yet.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}

@Composable
private fun MappingCard(title: String, key: String, selected: String, setAction: (String, String) -> Unit) {
    val options = listOf(
        "open_camera" to "Open camera",
        "open_settings" to "Open settings",
        "open_calculator" to "Open calculator",
        "show_palette" to "Show action palette"
    )
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            options.forEach { (id, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { setAction(key, id) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (selected == id) "◉" else "○", color = MaterialTheme.colorScheme.primary)
                    Text(label, Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsScreen(settings: GestureXSettings, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Diagnostics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Overlay preference: " + if (settings.overlayEnabled) "On" else "Off")
        Text("Onboarding complete: " + settings.onboardingComplete)
        Text("Current tap action: " + settings.singleTapAction)
        Text("Current double-tap action: " + settings.doubleTapAction)
        Text("Current long-press action: " + settings.longPressAction)
        Text("This MVP does not collect screen contents, contacts, audio, or video.")
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}
