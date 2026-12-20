package com.koolgpt.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koolgpt.core.ui.theme.KoolGptGradients
import com.koolgpt.core.ui.theme.LocalIsDarkTheme
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val diag = state.diagnostics
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalIsDarkTheme.current
    val backdrop = if (isDark) KoolGptGradients.ScreenBackdropDark else KoolGptGradients.ScreenBackdropLight
    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.78f else 0.94f)
    )

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Settings & Diagnostics") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Runtime & Performance Diagnostics",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            DiagRow("Active Backend", diag.activeBackendLabel)
                            DiagRow("Device SoC", diag.socModel)
                            DiagRow("Loaded Model", diag.loadedModelName ?: "None")
                            DiagRow("Context Window", if (diag.contextSize > 0) "${diag.contextSize} tokens" else "—")
                            DiagRow("CPU Threads", "${settings.threadCount}")
                            DiagRow("GPU Offload", if (diag.gpuAvailable) "Available" else "Not active (CPU build)")
                            DiagRow(
                                "Qualcomm NPU",
                                when {
                                    diag.npuBackendActive -> "Active"
                                    diag.npuHardwareDetected -> "Hardware detected (CPU fallback)"
                                    else -> "Not detected"
                                }
                            )
                            DiagRow("Model Load Time", diag.modelLoadTimeMs?.let { "${it} ms" } ?: "—")
                            DiagRow("Time to First Token", diag.lastTtftMs?.let { "${it} ms" } ?: "—")
                            DiagRow(
                                "Generation Speed",
                                diag.lastTokensPerSecond?.let { "${"%.1f".format(it)} tok/s" } ?: "—"
                            )
                            DiagRow(
                                "System RAM",
                                "${diag.availableSystemRamMb} MB free / ${diag.totalSystemRamMb} MB total"
                            )
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Inference Backend",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Choose between local GGUF models (llama.cpp) or system Gemini Nano via Android AICore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = settings.selectedBackend != InferenceBackend.AICORE,
                                    onClick = { viewModel.setBackend(InferenceBackend.CPU) },
                                    label = { Text("Local GGUF (llama.cpp)") }
                                )
                                FilterChip(
                                    selected = settings.selectedBackend == InferenceBackend.AICORE,
                                    onClick = { viewModel.setBackend(InferenceBackend.AICORE) },
                                    label = { Text("Gemini Nano (AICore)") }
                                )
                            }
                            if (settings.selectedBackend == InferenceBackend.AICORE) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = viewModel::initializeAiCore,
                                    enabled = state.loadState !is ModelLoadState.Loading
                                ) {
                                    Text(
                                        when (state.loadState) {
                                            is ModelLoadState.Loading -> "Preparing Gemini Nano…"
                                            is ModelLoadState.Loaded -> "Gemini Nano Ready"
                                            else -> "Initialize Gemini Nano"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Appearance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Inference Parameters",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Temperature: ${"%.2f".format(settings.temperature)}")
                            Slider(
                                value = settings.temperature,
                                onValueChange = viewModel::setTemperature,
                                valueRange = 0f..1.5f
                            )

                            Text("CPU Threads: ${settings.threadCount}")
                            Slider(
                                value = settings.threadCount.toFloat(),
                                onValueChange = { viewModel.setThreadCount(it.roundToInt()) },
                                valueRange = 1f..8f,
                                steps = 6
                            )

                            Text("Context Size: ${settings.contextSize} tokens")
                            Slider(
                                value = settings.contextSize.toFloat(),
                                onValueChange = { viewModel.setContextSize((it / 512f).roundToInt() * 512) },
                                valueRange = 1024f..8192f,
                                steps = 13
                            )

                            if (diag.gpuAvailable) {
                                Text("GPU Offload Layers: ${settings.gpuLayers}")
                                Slider(
                                    value = settings.gpuLayers.toFloat(),
                                    onValueChange = { viewModel.setGpuLayers(it.roundToInt()) },
                                    valueRange = 0f..40f
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = settings.systemPrompt,
                                onValueChange = viewModel::setSystemPrompt,
                                label = { Text("System Prompt") },
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Privacy & Data",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "KoolGPT runs 100% locally. No prompts, conversations, or telemetry are sent to any server.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = viewModel::clearAllConversations) {
                                    Text("Clear History")
                                }
                                OutlinedButton(onClick = viewModel::resetDefaults) {
                                    Text("Reset Defaults")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
