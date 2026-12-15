package com.koolgpt.presentation.models

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koolgpt.core.ui.theme.KoolGptGradients
import com.koolgpt.core.ui.theme.LocalIsDarkTheme
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.ModelDownloadState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    onBack: () -> Unit,
    viewModel: ModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalIsDarkTheme.current
    val backdrop = if (isDark) KoolGptGradients.ScreenBackdropDark else KoolGptGradients.ScreenBackdropLight

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissError()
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
                    title = { Text("Local Models") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (state.loadState is ModelLoadState.Loaded) {
                            TextButton(onClick = viewModel::unloadModel) {
                                Text("Unload")
                            }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ActiveModelBanner(
                        loadState = state.loadState,
                        models = state.models,
                        totalStorageMb = state.totalStorageMb,
                        isDark = isDark
                    )
                }

                items(state.models, key = { it.id }) { model ->
                    val isLoaded = (state.loadState as? ModelLoadState.Loaded)
                        ?.let { it.modelPath == model.localPath && model.localPath != null }
                        ?: false
                    val isLoading = (state.loadState as? ModelLoadState.Loading)
                        ?.let { it.modelName == model.filename }
                        ?: false

                    ModelCard(
                        model = model,
                        isLoaded = isLoaded,
                        isLoading = isLoading,
                        isDark = isDark,
                        onDownload = { viewModel.downloadModel(model.id) },
                        onPause = { viewModel.pauseDownload(model.id) },
                        onCancel = { viewModel.cancelDownload(model.id) },
                        onDelete = { viewModel.deleteModel(model.id) },
                        onSelectAndLoad = { viewModel.setDefaultAndLoad(model.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveModelBanner(
    loadState: ModelLoadState,
    models: List<AiModel>,
    totalStorageMb: Long,
    isDark: Boolean
) {
    val heroBrush = if (isDark) KoolGptGradients.HeroCardDark else KoolGptGradients.HeroCardLight
    val activeTitle = when (loadState) {
        is ModelLoadState.Loaded -> {
            models.firstOrNull { it.localPath == loadState.modelPath }?.name ?: loadState.modelName
        }
        is ModelLoadState.Loading -> "Loading ${loadState.modelName}…"
        is ModelLoadState.Error -> "Load error: ${loadState.message}"
        ModelLoadState.Unloaded -> "No model currently loaded in memory"
    }
    val dotColor = when (loadState) {
        is ModelLoadState.Loaded -> Color(0xFF22C55E)
        is ModelLoadState.Loading -> Color(0xFFF59E0B)
        is ModelLoadState.Error -> MaterialTheme.colorScheme.error
        ModelLoadState.Unloaded -> MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(heroBrush)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (loadState is ModelLoadState.Loaded) "Active in Memory" else "Runtime Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = activeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Storage used: $totalStorageMb MB • GGUF models run 100% offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModelCard(
    model: AiModel,
    isLoaded: Boolean,
    isLoading: Boolean,
    isDark: Boolean,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onSelectAndLoad: () -> Unit
) {
    val sizeMb = model.sizeBytes / (1024L * 1024L)
    val ramMb = model.requiredRamBytes / (1024L * 1024L)
    val borderColor = if (isLoaded) {
        Color(0xFF22C55E).copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isLoaded) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.92f),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = model.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isLoaded) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF22C55E).copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Loaded",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF22C55E),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (model.isDefault) {
                        AssistChip(onClick = {}, label = { Text("Default") })
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = model.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${model.parameterCount} • ${model.quantization} • ${sizeMb} MB • ~${ramMb} MB RAM",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isLoading) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Loading model into memory…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (model.downloadState == ModelDownloadState.DOWNLOADING ||
                model.downloadState == ModelDownloadState.PAUSED
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { model.downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (model.downloadState == ModelDownloadState.PAUSED) {
                        "Paused at ${(model.downloadProgress * 100).toInt()}%"
                    } else {
                        "Downloading ${(model.downloadProgress * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            model.downloadError?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (model.downloadState) {
                    ModelDownloadState.NOT_DOWNLOADED -> {
                        Button(onClick = onDownload) { Text("Download") }
                    }
                    ModelDownloadState.ERROR -> {
                        Button(onClick = onDownload) { Text("Retry") }
                    }
                    ModelDownloadState.PAUSED -> {
                        Button(onClick = onDownload) { Text("Resume") }
                        OutlinedButton(onClick = onCancel) { Text("Cancel") }
                    }
                    ModelDownloadState.DOWNLOADING -> {
                        OutlinedButton(onClick = onPause) { Text("Pause") }
                        OutlinedButton(onClick = onCancel) { Text("Cancel") }
                    }
                    ModelDownloadState.DOWNLOADED -> {
                        Button(
                            onClick = onSelectAndLoad,
                            enabled = !isLoading
                        ) {
                            Text(
                                when {
                                    isLoaded -> "Reload"
                                    model.isDefault -> "Load"
                                    else -> "Use Model"
                                }
                            )
                        }
                        OutlinedButton(onClick = onDelete) { Text("Delete") }
                    }
                }
            }
        }
    }
}
