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
import java.util.concurrent.TimeUnit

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
                var rootStatus by remember { mutableStateOf("Root-доступ ещё не проверен") }
                var operationRunning by remember { mutableStateOf(false) }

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
                        HorizontalDivider()
                        Text("KernelSU / Root", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Root нужен только для системных операций ниже. При первом запросе KernelSU покажет системное окно подтверждения.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(rootStatus, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = {
                                if (!operationRunning) {
                                    operationRunning = true
                                    runRootCommand("id") { result ->
                                        rootStatus = result
                                        operationRunning = false
                                    }
                                }
                            },
                            enabled = !operationRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Запросить / проверить Root") }

                        ElevatedCard {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Рекомендуемая область LSPosed", style = MaterialTheme.typography.titleMedium)
                                Text("System UI", style = MaterialTheme.typography.titleSmall)
                                Text("com.android.systemui", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("HyperOS Launcher", style = MaterialTheme.typography.titleSmall)
                                Text("com.miui.home", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HorizontalDivider()
                                Text(
                                    "Эти пакеты добавлены в xposed_scope — LSPosed должен показать их как рекомендуемую область модуля, по образцу HyperSpring. Плагин SystemUI отдельно не добавляется: его интерфейсные компоненты загружаются внутри процесса SystemUI.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("Перезапуск компонентов", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Команды выполняются только после нажатия. SystemUI может кратковременно исчезнуть, а затем запуститься снова.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                if (!operationRunning) {
                                    operationRunning = true
                                    runRootCommand("pidof com.android.systemui >/dev/null && kill \$(pidof com.android.systemui)") { result ->
                                        rootStatus = result
                                        operationRunning = false
                                    }
                                }
                            },
                            enabled = !operationRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Перезапустить SystemUI") }
                        OutlinedButton(
                            onClick = {
                                if (!operationRunning) {
                                    operationRunning = true
                                    runRootCommand("am force-stop com.miui.home && am start -a android.intent.action.MAIN -c android.intent.category.HOME") { result ->
                                        rootStatus = result
                                        operationRunning = false
                                    }
                                }
                            },
                            enabled = !operationRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Перезапустить системный лаунчер") }

                        Text(
                            "Development build: переключатели сохраняют настройки приложения, но системные Liquid Glass hooks ещё не реализованы. Перезапуск компонентов требует выданного KernelSU root-доступа.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    private fun runRootCommand(command: String, onResult: (String) -> Unit) {
        Thread {
            val message = try {
                val process = ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start()
                val finished = process.waitFor(30, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    "Ошибка: команда Root не завершилась за 30 секунд."
                } else {
                    val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
                    if (process.exitValue() == 0) {
                    if (command == "id") {
                        if (output.contains("uid=0")) "KernelSU Root предоставлен: $output"
                        else "Root не предоставлен: $output"
                    } else "Команда выполнена. $output"
                } else {
                        "Команда завершилась с кодом ${process.exitValue()}. $output"
                    }
                }
            } catch (error: Exception) {
                "Не удалось выполнить su: ${error.message ?: error.javaClass.simpleName}"
            }
            runOnUiThread {
                onResult(message)
            }
        }.start()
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
