package com.gestureX

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class GestureXRelease(
    val version: String,
    val notes: String,
    val apkUrl: String
)

private suspend fun fetchLatestGestureXRelease(): GestureXRelease? = withContext(Dispatchers.IO) {
    val connection = (URL("https://api.github.com/repos/mrynxgod-ops/GestureX/releases/latest").openConnection() as HttpURLConnection)
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        if (connection.responseCode !in 200..299) return@withContext null
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val assets = json.optJSONArray("assets") ?: return@withContext null
        var apkUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                if (apkUrl != null) break
            }
        }
        val tag = json.optString("tag_name").removePrefix("v").ifBlank { "Unknown" }
        val url = apkUrl ?: return@withContext null
        GestureXRelease(tag, json.optString("body").take(2500), url)
    } finally {
        connection.disconnect()
    }
}

private fun compareGestureXVersions(latest: String, current: String): Int {
    fun parts(value: String) = value.removePrefix("v").substringBefore("-")
        .split(".").map { it.toIntOrNull() ?: 0 }
    val a = parts(latest)
    val b = parts(current)
    for (index in 0 until maxOf(a.size, b.size)) {
        val difference = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
        if (difference != 0) return difference
    }
    return 0
}

@Composable
internal fun UpdateScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<GestureXRelease?>(null) }
    var checked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val currentVersion = BuildConfig.VERSION_NAME

    fun checkUpdates() {
        scope.launch {
            loading = true
            error = null
            try {
                release = fetchLatestGestureXRelease()
                if (release == null) error = "No published APK release found yet. Please check again later."
                checked = true
            } catch (_: Exception) {
                error = "Couldn't check GitHub right now. Check your internet connection and try again."
                checked = true
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { checkUpdates() }

    val updateAvailable = release?.let { compareGestureXVersions(it.version, currentVersion) > 0 } == true
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("GestureX Updates", style = MaterialTheme.typography.headlineSmall)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Installed version", style = MaterialTheme.typography.labelMedium)
                Text(currentVersion, style = MaterialTheme.typography.titleLarge)
                Text("Latest version", style = MaterialTheme.typography.labelMedium)
                Text(release?.version ?: if (loading) "Checking…" else "Not checked", style = MaterialTheme.typography.titleLarge)
                if (loading) CircularProgressIndicator()
                if (checked && error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
                if (release != null && !updateAvailable) {
                    Text("You're using the latest published version.", color = MaterialTheme.colorScheme.secondary)
                }
                if (updateAvailable) {
                    Text("A new GestureX version is ready.", color = MaterialTheme.colorScheme.primary)
                    if (release?.notes?.isNotBlank() == true) Text(release!!.notes)
                    Button(onClick = { release?.apkUrl?.let(uriHandler::openUri) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Download & Install Update")
                    }
                    Text("Your browser will download the APK. Open it and confirm Android's install prompt to finish updating.")
                }
            }
        }
        Button(onClick = { checkUpdates() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Checking…" else "Check for Updates")
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to GestureX") }
        Spacer(Modifier.height(8.dp))
    }
}
