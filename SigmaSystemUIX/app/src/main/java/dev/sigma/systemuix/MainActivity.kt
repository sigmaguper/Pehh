package dev.sigma.systemuix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("sigma_prefs", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = androidx.compose.ui.platform.LocalContext.current
            val colors = if (android.os.Build.VERSION.SDK_INT >= 31) dynamicLightColorScheme(context) else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                val glass = remember { mutableStateOf(prefs.getBoolean("glass", true)) }
                val stack = remember { mutableStateOf(prefs.getBoolean("stack", true)) }
                val flip = remember { mutableStateOf(prefs.getBoolean("flip", false)) }
                val blur = remember { mutableFloatStateOf(prefs.getFloat("blur", 0.72f)) }

                Scaffold { insets ->
                    Column(
                        Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Sigma SystemUI X", style = MaterialTheme.typography.headlineMedium)
                        Text("System effects dashboard", style = MaterialTheme.typography.bodyMedium)
                        HorizontalDivider()
                        FeatureCard("Liquid Glass notifications", "Glass styling for notification surfaces", glass.value) {
                            glass.value = it
                            prefs.edit().putBoolean("glass", it).apply()
                        }
                        FeatureCard("Stack Notifications", "Compact lock-screen notification layout", stack.value) {
                            stack.value = it
                            prefs.edit().putBoolean("stack", it).apply()
                        }
                        FeatureCard("Orientation Flip", "Animated transition for landscape apps", flip.value) {
                            flip.value = it
                            prefs.edit().putBoolean("flip", it).apply()
                        }
                        ElevatedCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Glass blur intensity", style = MaterialTheme.typography.titleMedium)
                                Slider(blur.floatValue, { blur.floatValue = it }, valueRange = 0f..1f,
                                    onValueChangeFinished = { prefs.edit().putFloat("blur", blur.floatValue).apply() })
                                Text("${(blur.floatValue * 100).toInt()}%")
                            }
                        }
                        Text(
                            "Development build: these controls currently save preferences in the companion app. SystemUI effects are not yet wired to these settings. HyperOS internal hooks need build-specific testing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    ElevatedCard {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}
