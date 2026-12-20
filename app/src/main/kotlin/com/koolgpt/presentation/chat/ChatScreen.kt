package com.koolgpt.presentation.chat

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koolgpt.core.ui.components.MarkdownText
import com.koolgpt.core.ui.theme.KoolGptGradients
import com.koolgpt.core.ui.theme.LocalIsDarkTheme
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.GenerationStatus
import com.koolgpt.domain.model.MessageRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EXAMPLE_PROMPTS = listOf(
    "Explain how on-device LLMs work on mobile phones",
    "Write a Kotlin coroutine helper with exponential backoff",
    "Compare Q4_K_M vs Q8_0 GGUF quantization",
    "Help me plan a focused 2-hour coding session"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    requestedConversationId: String?,
    onOpenConversations: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val isDark = LocalIsDarkTheme.current

    LaunchedEffect(requestedConversationId) {
        if (requestedConversationId != null) {
            viewModel.openConversation(requestedConversationId)
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount == 0 || lastVisible >= layoutInfo.totalItemsCount - 2
        }
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content?.length) {
        if (state.messages.isNotEmpty() && isAtBottom) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val backdrop = if (isDark) KoolGptGradients.ScreenBackdropDark else KoolGptGradients.ScreenBackdropLight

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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = {
                        Column(modifier = Modifier.clickable(onClick = onOpenModels)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(KoolGptGradients.BrandPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "KoolGPT",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            ModelStatusPill(
                                modelName = state.activeModelName,
                                loadState = state.modelLoadState,
                                isGenerating = state.isGenerating
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.startNewChat() }) {
                            Icon(Icons.Outlined.AddComment, contentDescription = "New chat")
                        }
                        IconButton(onClick = onOpenConversations) {
                            Icon(Icons.Outlined.History, contentDescription = "Conversations")
                        }
                        IconButton(onClick = onOpenModels) {
                            Icon(Icons.Outlined.Memory, contentDescription = "Models")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                        }
                    }
                )
            },
            bottomBar = {
                ChatInputBar(
                    text = state.inputText,
                    isGenerating = state.isGenerating,
                    isDark = isDark,
                    onTextChanged = viewModel::onInputChanged,
                    onSend = { viewModel.sendMessage() },
                    onStop = viewModel::stopGeneration
                )
            }
        ) { innerPadding ->
            if (state.messages.isEmpty()) {
                EmptyChatView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    isDark = isDark,
                    activeModelName = state.activeModelName,
                    loadState = state.modelLoadState,
                    onOpenModels = onOpenModels,
                    onPromptSelected = { prompt -> viewModel.sendMessage(prompt) }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = state.messages,
                        key = { it.id }
                    ) { message ->
                        MessageBubble(
                            message = message,
                            isDark = isDark,
                            onRegenerate = { viewModel.regenerateFrom(message) },
                            onEdit = { editingMessage = message },
                            onDelete = { viewModel.deleteMessage(message.id) }
                        )
                    }
                }
            }
        }
    }

    editingMessage?.let { target ->
        EditMessageDialog(
            initialContent = target.content,
            onDismiss = { editingMessage = null },
            onConfirm = { updated ->
                editingMessage = null
                viewModel.editAndResubmit(target, updated)
            }
        )
    }
}

@Composable
private fun ModelStatusPill(
    modelName: String,
    loadState: ModelLoadState,
    isGenerating: Boolean
) {
    val (dotColor, statusPrefix) = when {
        isGenerating -> Color(0xFF14B8A6) to "Generating"
        loadState is ModelLoadState.Loaded -> Color(0xFF22C55E) to "Loaded"
        loadState is ModelLoadState.Loading -> Color(0xFFF59E0B) to "Loading"
        loadState is ModelLoadState.Error -> MaterialTheme.colorScheme.error to "Error"
        else -> MaterialTheme.colorScheme.outline to "Not loaded"
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$statusPrefix • $modelName",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyChatView(
    modifier: Modifier = Modifier,
    isDark: Boolean,
    activeModelName: String,
    loadState: ModelLoadState,
    onOpenModels: () -> Unit,
    onPromptSelected: (String) -> Unit
) {
    val heroBrush = if (isDark) KoolGptGradients.HeroCardDark else KoolGptGradients.HeroCardLight

    Column(
        modifier = modifier.padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(heroBrush)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KoolGptGradients.BrandPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Private On-Device AI",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "100% offline inference. Your prompts and history never leave your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier.clickable(onClick = onOpenModels)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModelStatusPill(
                            modelName = activeModelName,
                            loadState = loadState,
                            isGenerating = false
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        EXAMPLE_PROMPTS.forEach { prompt ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPromptSelected(prompt) },
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.85f),
                tonalElevation = 1.dp,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isDark: Boolean,
    onRegenerate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val timeText = remember(message.createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt))
    }

    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            val userBrush = if (isDark) KoolGptGradients.UserBubbleDark else KoolGptGradients.UserBubbleLight
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .clip(bubbleShape)
                    .background(userBrush)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
        } else {
            Surface(
                shape = bubbleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.92f),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .widthIn(max = 345.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                        shape = bubbleShape
                    )
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    if (message.content.isEmpty() && message.status == GenerationStatus.STREAMING) {
                        Text(
                            text = "Thinking…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MarkdownText(markdown = message.content)
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp)
        ) {
            Text(
                text = buildString {
                    append(timeText)
                    if (message.status == GenerationStatus.CANCELLED) append(" • stopped")
                    message.tokensPerSecond?.let { tps ->
                        append(" • ${"%.1f".format(tps)} tok/s")
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = message.status != GenerationStatus.STREAMING) {
                Row {
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(message.content)) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Copy",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (!isUser) {
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, message.content)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share response"))
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Share",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = onRegenerate, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Regenerate",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatInputBar(
    text: String,
    isGenerating: Boolean,
    isDark: Boolean,
    onTextChanged: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val fieldContainer = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.32f else 0.72f)
            OutlinedTextField(
                value = text,
                onValueChange = onTextChanged,
                placeholder = { Text("Ask KoolGPT anything…") },
                maxLines = 5,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldContainer,
                    unfocusedContainerColor = fieldContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier.weight(1f)
            )
            if (isGenerating) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .clickable(onClick = onStop),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Stop,
                        contentDescription = "Stop generation",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            } else {
                val canSend = text.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .alpha(if (canSend) 1f else 0.45f)
                        .clip(CircleShape)
                        .background(KoolGptGradients.BrandPrimary)
                        .then(if (canSend) Modifier.clickable(onClick = onSend) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun EditMessageDialog(
    initialContent: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var edited by remember { mutableStateOf(initialContent) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit message") },
        text = {
            OutlinedTextField(
                value = edited,
                onValueChange = { edited = it },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 6
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(edited) },
                enabled = edited.isNotBlank()
            ) {
                Text("Resubmit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
