package com.livealerts.capsule

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.livealerts.capsule.data.AppSettings
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.util.OverlayStarter
import com.livealerts.capsule.util.Permissions
import com.livealerts.capsule.util.TestAlerts

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = LocalContext.current
            MaterialTheme(colorScheme = runCatching { dynamicDarkColorScheme(ctx) }.getOrElse { darkColorScheme() }) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SetupScreen()
                }
            }
        }
    }
}

@Composable
private fun SetupScreen() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        tick++
        if (Permissions.hasOverlay(ctx) || Permissions.hasAccessibility(ctx)) OverlayStarter.start(ctx)
    }
    val settings by SettingsStore.state.collectAsState()
    // `tick` is read so permission rows recompute after returning from system settings.
    val overlay = tick.let { Permissions.hasOverlay(ctx) }
    val listener = tick.let { Permissions.hasNotificationAccess(ctx) }
    val battery = tick.let { Permissions.hasBatteryExemption(ctx) }
    val post = tick.let { Permissions.hasPostNotifications(ctx) }
    val acc = tick.let { Permissions.hasAccessibility(ctx) }

    val postLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Live Alerts", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Fluid-cloud capsule around your camera", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            SectionCard("Permissions") {
                PermRow("Display over other apps", overlay, "Grant") { ctx.startActivity(Permissions.overlayIntent(ctx)) }
                PermRow("Notification access", listener, "Grant") { ctx.startActivity(Permissions.notificationListenerIntent()) }
                PermRow("Unrestricted battery", battery, "Allow") { ctx.startActivity(Permissions.batteryIntent(ctx)) }
                if (Build.VERSION.SDK_INT >= 33) {
                    PermRow("Post notifications", post, "Allow") { postLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                }
                PermRow("Accessibility (lock screen)", acc, "Enable") { ctx.startActivity(Permissions.accessibilityIntent()) }
                SwitchRow("Show capsule on lock screen", settings.lockscreen) { v -> SettingsStore.update { it.copy(lockscreen = v) } }
                SwitchRow("Capsule enabled", settings.enabled) { v -> SettingsStore.update { it.copy(enabled = v) } }
            }
        }

        item {
            SectionCard("Test alerts") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ TestAlerts.stack() }, Modifier.weight(1f)) { Text("Full stack") }
                    FilledTonalButton({ TestAlerts.incomingCall() }, Modifier.weight(1f)) { Text("Incoming call") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ TestAlerts.screenRecord() }, Modifier.weight(1f)) { Text("Recording") }
                    FilledTonalButton({ TestAlerts.stopwatch() }, Modifier.weight(1f)) { Text("Stopwatch") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ TestAlerts.music() }, Modifier.weight(1f)) { Text("Music") }
                    FilledTonalButton({ TestAlerts.hotspot() }, Modifier.weight(1f)) { Text("Hotspot") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ TestAlerts.charging() }, Modifier.weight(1f)) { Text("Charging") }
                    FilledTonalButton({ TestAlerts.zomato() }, Modifier.weight(1f)) { Text("Zomato") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ TestAlerts.timer() }, Modifier.weight(1f)) { Text("Timer") }
                    FilledTonalButton({ TestAlerts.call() }, Modifier.weight(1f)) { Text("Ongoing call") }
                }
                OutlinedButton({ TestAlerts.clear() }, Modifier.fillMaxWidth()) { Text("Clear test alerts") }
                Text(
                    "Tap the capsule to open the stack of cards. Swipe a card sideways to dismiss just that card, " +
                        "swipe up to fold everything back. Swipe the capsule left/right to switch its activity. " +
                        "Test cards use local demo buttons; real alerts only show controls their notification provides.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard("Punch-hole calibration") {
                CalSlider("Horizontal offset", settings.offsetXDp, -120f, 120f) { v -> SettingsStore.update { it.copy(offsetXDp = v) } }
                CalSlider("Vertical offset", settings.offsetYDp, -20f, 40f) { v -> SettingsStore.update { it.copy(offsetYDp = v) } }
                CalSlider("Extra width per side", settings.extraWidthDp, -20f, 40f) { v -> SettingsStore.update { it.copy(extraWidthDp = v) } }
                OutlinedButton(
                    { SettingsStore.update { it.copy(offsetXDp = 0f, offsetYDp = 0f, extraWidthDp = 0f) } },
                    Modifier.fillMaxWidth()
                ) { Text("Reset to auto-detected cutout") }
            }
        }

        item {
            SectionCard("Appearance") {
                SwitchRow("Contour glow border", settings.contourGlow) { v -> SettingsStore.update { it.copy(contourGlow = v) } }
                SwitchRow("Window blur behind cards (Android 12+)", settings.blur) { v -> SettingsStore.update { it.copy(blur = v) } }
                SwitchRow("Other media apps", settings.otherMedia) { v -> SettingsStore.update { it.copy(otherMedia = v) } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Card size")
                    Text(
                        if (settings.uiScale <= 0f) "Auto" else "%.2f×".format(settings.uiScale),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = if (settings.uiScale <= 0f) 1f else settings.uiScale,
                    onValueChange = { v -> SettingsStore.update { it.copy(uiScale = v) } },
                    valueRange = 0.8f..2.0f
                )
                OutlinedButton(
                    { SettingsStore.update { it.copy(uiScale = 0f) } },
                    Modifier.fillMaxWidth()
                ) { Text("Card size: auto-fit screen") }
            }
        }

        val groups = SupportedApps.all.groupBy { it.group }
        groups.forEach { (group, apps) ->
            item {
                SectionCard(group) {
                    apps.forEach { app ->
                        SwitchRow(app.label, app.key !in settings.disabledKeys) { v -> SettingsStore.setKeyEnabled(app.key, v) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun PermRow(label: String, granted: Boolean, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            Text(
                if (granted) "Granted" else "Not granted",
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
        if (!granted) Button(onClick) { Text(action) }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun CalSlider(label: String, value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text("%.0f dp".format(value), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value, onChange, valueRange = min..max)
    }
}
