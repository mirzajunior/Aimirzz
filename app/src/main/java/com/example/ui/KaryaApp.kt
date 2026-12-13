package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.CreationMode
import com.example.data.local.MessageEntity
import com.example.domain.ArtifactParser
import com.example.domain.MessageSegment
import com.example.ui.components.ArtifactCard
import com.example.ui.components.ArtifactStudioOverlay
import com.example.ui.components.BuildingArtifactCard
import com.example.ui.components.ClaudeSparkMark
import com.example.ui.components.GalleryScreen
import com.example.ui.components.KaryaDrawerContent
import com.example.ui.components.MarkdownMessageText
import com.example.ui.components.WelcomeEmptyState
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.KaryaViewModel
import kotlinx.coroutines.launch

@Composable
fun KaryaApp(
    viewModel: KaryaViewModel,
    userDisplayName: String? = null,
    userEmail: String? = null,
    onSignOut: () -> Unit = {}
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val allArtifacts by viewModel.allArtifacts.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val creationMode by viewModel.creationMode.collectAsStateWithLifecycle()
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val openedArtifact by viewModel.openedArtifact.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var composerText by rememberSaveable { mutableStateOf("") }

    val activeTitle = remember(conversations, activeConversationId, currentScreen) {
        when (currentScreen) {
            AppScreen.GALLERY -> "Galeri Karya"
            AppScreen.CHAT -> conversations.firstOrNull { it.id == activeConversationId }?.title ?: "MirzzAiCode"
        }
    }

    val isGenerating = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = openedArtifact == null,
            drawerContent = {
                KaryaDrawerContent(
                    conversations = conversations,
                    activeConversationId = activeConversationId,
                    artifactCount = allArtifacts.size,
                    currentScreen = currentScreen,
                    themePreference = themePreference,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    onNewChat = {
                        viewModel.startNewChat()
                        scope.launch { drawerState.close() }
                    },
                    onOpenGallery = {
                        viewModel.navigateTo(AppScreen.GALLERY)
                        scope.launch { drawerState.close() }
                    },
                    onSelectConversation = { id ->
                        viewModel.selectConversation(id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                    onSelectTheme = { pref -> viewModel.setThemePreference(pref) },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    }
                )
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (currentScreen == AppScreen.GALLERY) {
                                    IconButton(
                                        onClick = { viewModel.navigateTo(AppScreen.CHAT) },
                                        modifier = Modifier.testTag("topbar_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Kembali"
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("topbar_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = stringResource(R.string.open_menu)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ClaudeSparkMark(size = 20.dp, isAnimating = isGenerating)
                                    Text(
                                        text = activeTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = if (activeConversationId == null || currentScreen == AppScreen.GALLERY) {
                                                EditorialSerifFamily
                                            } else {
                                                MaterialTheme.typography.titleMedium.fontFamily
                                            }
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.startNewChat() },
                                    modifier = Modifier.testTag("topbar_new_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditNote,
                                        contentDescription = stringResource(R.string.new_chat)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentScreen) {
                        AppScreen.GALLERY -> {
                            GalleryScreen(
                                artifacts = allArtifacts,
                                onOpenArtifact = { artifact -> viewModel.openArtifact(artifact) },
                                onDeleteArtifact = { id -> viewModel.deleteArtifact(id) },
                                onBackToChat = { viewModel.navigateTo(AppScreen.CHAT) }
                            )
                        }
                        AppScreen.CHAT -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                if (messages.isEmpty() && aiUiState is AiUiState.Idle) {
                                    WelcomeEmptyState(
                                        onSelectStarter = { prompt, mode ->
                                            viewModel.setCreationMode(mode)
                                            viewModel.sendMessage(prompt, overrideMode = mode)
                                        }
                                    )
                                } else {
                                    ChatTimeline(
                                        messages = messages,
                                        aiUiState = aiUiState,
                                        activeConversationId = activeConversationId ?: 0L,
                                        onOpenArtifact = { msgId, title, type, html ->
                                            val saved = allArtifacts.firstOrNull {
                                                it.messageId == msgId && it.title == title
                                            }
                                            if (saved != null) {
                                                viewModel.openArtifact(saved)
                                            } else {
                                                viewModel.openInlineArtifact(
                                                    conversationId = activeConversationId ?: 0L,
                                                    messageId = msgId,
                                                    title = title,
                                                    type = type,
                                                    htmlCode = html
                                                )
                                            }
                                        },
                                        onDismissError = { viewModel.dismissError() },
                                        modifier = Modifier
                                            .widthIn(max = 720.dp)
                                            .fillMaxSize()
                                    )
                                }
                            }

                            ClaudeComposer(
                                text = composerText,
                                onTextChange = { composerText = it },
                                selectedMode = creationMode,
                                onSelectMode = { viewModel.setCreationMode(it) },
                                isGenerating = isGenerating,
                                onSend = {
                                    val prompt = composerText
                                    composerText = ""
                                    viewModel.sendMessage(prompt)
                                },
                                onStop = { viewModel.stopGeneration() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = openedArtifact != null,
            enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut()
        ) {
            openedArtifact?.let { artifact ->
                ArtifactStudioOverlay(
                    artifact = artifact,
                    isStreaming = isGenerating,
                    onClose = { viewModel.closeArtifactStudio() },
                    onRemix = { instruction -> viewModel.remixArtifact(artifact, instruction) }
                )
            }
        }
    }
}

@Composable
private fun ChatTimeline(
    messages: List<MessageEntity>,
    aiUiState: AiUiState,
    activeConversationId: Long,
    onOpenArtifact: (messageId: Long, title: String, type: String, htmlCode: String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val itemCount = messages.size + if (aiUiState !is AiUiState.Idle) 1 else 0
    LaunchedEffect(itemCount, (aiUiState as? AiUiState.Streaming)?.text?.length) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(messages, key = { it.id }) { msg ->
            if (msg.role == "user") {
                UserMessageBubble(text = msg.content)
            } else {
                AssistantMessageBlock(
                    rawContent = msg.content,
                    isStreaming = false,
                    onOpenArtifact = { title, type, html ->
                        onOpenArtifact(msg.id, title, type, html)
                    }
                )
            }
        }

        when (aiUiState) {
            is AiUiState.Loading -> {
                item(key = "loading_state") {
                    SmoothThinkingLoadingCard()
                }
            }
            is AiUiState.Streaming -> {
                item(key = "streaming_state") {
                    AssistantMessageBlock(
                        rawContent = aiUiState.text,
                        isStreaming = true,
                        onOpenArtifact = { title, type, html ->
                            onOpenArtifact(0L, title, type, html)
                        }
                    )
                }
            }
            is AiUiState.Error -> {
                item(key = "error_state") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = aiUiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup"
                                )
                            }
                        }
                    }
                }
            }
            AiUiState.Idle -> Unit
        }
    }
}

@Composable
private fun SmoothThinkingLoadingCard() {
    val transition = rememberInfiniteTransition(label = "thinking_shimmer")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ClaudeSparkMark(
            size = 22.dp,
            isAnimating = true,
            modifier = Modifier.padding(top = 2.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "MirzzAiCode sedang berpikir & merakit…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .alpha(shimmerAlpha)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .alpha(shimmerAlpha)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        }
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    rawContent: String,
    isStreaming: Boolean,
    onOpenArtifact: (title: String, type: String, htmlCode: String) -> Unit
) {
    val segments = remember(rawContent, isStreaming) {
        ArtifactParser.parseSegments(rawContent, isStreaming = isStreaming)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ClaudeSparkMark(
            size = 22.dp,
            isAnimating = isStreaming,
            modifier = Modifier.padding(top = 3.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            segments.forEach { segment ->
                when (segment) {
                    is MessageSegment.TextSegment -> {
                        MarkdownMessageText(text = segment.text)
                    }
                    is MessageSegment.ArtifactSegment -> {
                        ArtifactCard(
                            title = segment.title,
                            type = segment.type,
                            lineCount = segment.htmlCode.lines().size,
                            onOpen = { onOpenArtifact(segment.title, segment.type, segment.htmlCode) }
                        )
                    }
                    is MessageSegment.BuildingArtifactSegment -> {
                        BuildingArtifactCard(
                            title = segment.title,
                            type = segment.type,
                            lineCount = segment.lineCount
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClaudeComposer(
    text: String,
    onTextChange: (String) -> Unit,
    selectedMode: CreationMode,
    onSelectMode: (CreationMode) -> Unit,
    isGenerating: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.composer_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_prompt_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(CreationMode.entries) { mode ->
                            val isSelected = selectedMode == mode
                            val icon = when (mode) {
                                CreationMode.AUTO -> Icons.Rounded.Tune
                                CreationMode.GAME -> Icons.Rounded.SportsEsports
                                CreationMode.ANIMATION -> Icons.Rounded.AutoAwesome
                                CreationMode.UI -> Icons.Rounded.Web
                            }
                            Surface(
                                onClick = { onSelectMode(mode) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val canSend = text.isNotBlank()
                    Surface(
                        onClick = {
                            if (isGenerating) onStop() else if (canSend) onSend()
                        },
                        shape = CircleShape,
                        color = when {
                            isGenerating -> MaterialTheme.colorScheme.onSurface
                            canSend -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_message_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isGenerating) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(R.string.stop_generation),
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.send_message),
                                    tint = if (canSend) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
