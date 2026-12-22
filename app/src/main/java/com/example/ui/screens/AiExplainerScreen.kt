package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiPromptTemplate
import com.example.data.model.AiSourceRef
import com.example.ui.AiUiState
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings

@Composable
fun AiExplainerScreen(
    initialPrompt: String?,
    aiState: AiUiState,
    hasApiKey: Boolean,
    activeModel: String,
    onAskGemini: (String) -> Unit,
    onSaveExplanation: (String, String, List<AiSourceRef>) -> Unit,
    onOpenApiKeySetup: () -> Unit,
    onOpenTutorial: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    var prompt by remember { mutableStateOf(initialPrompt.orEmpty()) }

    LaunchedEffect(initialPrompt, hasApiKey) {
        if (!initialPrompt.isNullOrBlank()) {
            prompt = initialPrompt
            if (hasApiKey) onAskGemini(initialPrompt)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                extra.aiTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (hasApiKey) String.format(extra.aiKeyReadyFmt, activeModel) else extra.aiKeyRequired,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onOpenApiKeySetup, modifier = Modifier.testTag("ai_manage_key_button")) {
                        Icon(Icons.Rounded.Key, contentDescription = strings.manageKey)
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiPromptTemplate.entries) { template ->
                        AssistChip(
                            onClick = {
                                prompt = "${extra.promptPrefix(template)} "
                            },
                            label = { Text(extra.promptLabel(template)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text(extra.aiPromptPlaceholder) },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (prompt.isNotBlank()) onAskGemini(prompt) }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    Button(
                        onClick = { onAskGemini(prompt) },
                        enabled = prompt.isNotBlank() && aiState !is AiUiState.RetrievingSources,
                        modifier = Modifier.height(54.dp).testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = extra.explainWithAi, modifier = Modifier.size(18.dp))
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = extra.aiGroundingNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when (aiState) {
                is AiUiState.MissingApiKey -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(extra.aiMissingTitle, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = extra.aiMissingBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenApiKeySetup,
                                    modifier = Modifier.fillMaxWidth().testTag("ai_setup_key_button")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(extra.aiSetupKeyBtn)
                                }
                                OutlinedButton(
                                    onClick = onOpenTutorial,
                                    modifier = Modifier.fillMaxWidth().testTag("ai_view_tutorial_button")
                                ) {
                                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(extra.aiViewTutBtn)
                                }
                            }
                        }
                    }
                }
                is AiUiState.Idle -> {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = extra.aiEmptyTitle,
                            subtitle = extra.aiEmptySub
                        )
                    }
                }
                is AiUiState.RetrievingSources -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text(extra.aiRetrieving, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                is AiUiState.Streaming -> {
                    if (aiState.sources.isNotEmpty()) {
                        item { SourceRefsBlock(aiState.sources, onOpen = { openExternalUrl(context, it) }) }
                    }
                    item {
                        ExplanationCard(text = aiState.text, isStreaming = true)
                    }
                }
                is AiUiState.Success -> {
                    if (aiState.sources.isNotEmpty()) {
                        item { SourceRefsBlock(aiState.sources, onOpen = { openExternalUrl(context, it) }) }
                    }
                    item {
                        ExplanationCard(text = aiState.text, isStreaming = false)
                    }
                    item {
                        OutlinedButton(
                            onClick = { onSaveExplanation(aiState.query, aiState.text, aiState.sources) },
                            modifier = Modifier.fillMaxWidth().testTag("save_ai_explanation_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(extra.aiSaveBtn)
                        }
                    }
                }
                is AiUiState.Error -> {
                    if (aiState.sources.isNotEmpty()) {
                        item { SourceRefsBlock(aiState.sources, onOpen = { openExternalUrl(context, it) }) }
                    }
                    item {
                        ErrorStateCard(
                            message = aiState.message,
                            onRetry = { if (prompt.isNotBlank()) onAskGemini(prompt) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SourceRefsBlock(refs: List<AiSourceRef>, onOpen: (String) -> Unit) {
    val extra = LocalExtraStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = String.format(extra.aiSourcesFmt, refs.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(refs) { ref ->
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpen(ref.url) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ref.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(ref.title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplanationCard(text: String, isStreaming: Boolean) {
    val extra = LocalExtraStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(
                    if (isStreaming) extra.aiStreamingTitle else extra.aiDoneTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
