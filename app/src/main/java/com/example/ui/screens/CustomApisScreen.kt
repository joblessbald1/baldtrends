package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BUILT_IN_API_PRESETS
import com.example.data.local.CustomApiFormat
import com.example.data.local.CustomApiSource
import com.example.data.model.TrendItem
import com.example.ui.LoadState
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import com.example.ui.theme.LocalBaldTrendsExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomApisScreen(
    sources: List<CustomApiSource>,
    customFeedItems: List<TrendItem>,
    actionState: LoadState<String>,
    savedTitles: Set<String>,
    isSignedIn: Boolean,
    userEmail: String?,
    onAddSource: (
        name: String,
        url: String,
        format: CustomApiFormat,
        headerName: String,
        headerPrefix: String,
        apiKey: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onEditSource: (
        id: String,
        name: String,
        url: String,
        format: CustomApiFormat,
        headerName: String,
        headerPrefix: String,
        newApiKey: String,
        clearExistingKey: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onTestSource: (String) -> Unit,
    onToggleSource: (String, Boolean) -> Unit,
    onRemoveSource: (String) -> Unit,
    onRefreshFeeds: () -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onExplain: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val extras = LocalBaldTrendsExtras.current
    val s = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current

    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(CustomApiFormat.AUTO) }
    var showAdvancedAuth by remember { mutableStateOf(false) }
    var headerName by remember { mutableStateOf("Authorization") }
    var headerPrefix by remember { mutableStateOf("Bearer ") }
    var apiKey by remember { mutableStateOf("") }
    var clearExistingKey by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }

    val editingSource = remember(editingId, sources) { sources.firstOrNull { it.id == editingId } }

    fun resetForm() {
        editingId = null
        name = ""
        url = ""
        format = CustomApiFormat.AUTO
        showAdvancedAuth = false
        headerName = "Authorization"
        headerPrefix = "Bearer "
        apiKey = ""
        clearExistingKey = false
        showKey = false
    }

    fun startEditing(src: CustomApiSource) {
        editingId = src.id
        name = src.name
        url = src.url
        format = src.format
        headerName = src.authHeaderName.ifBlank { "Authorization" }
        headerPrefix = if (src.authHeaderName.equals("X-Api-Key", true)) "" else src.authHeaderPrefix.ifEmpty { "Bearer " }
        showAdvancedAuth = src.requiresKey || src.hasApiKey
        apiKey = ""
        clearExistingKey = false
        showKey = false
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("custom_apis_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                extra.apiTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                extra.apiSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onRefreshFeeds, modifier = Modifier.testTag("custom_apis_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                    }
                }
            }

            // Google Account Sync Status Banner
            item {
                val syncColor = if (isSignedIn) extras.verifiedColor else MaterialTheme.colorScheme.primary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = syncColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, syncColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = syncColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isSignedIn) {
                                if (userEmail != null) String.format(extra.apiSyncedFmt, userEmail) else extra.apiSyncedNoEmail
                            } else {
                                extra.apiSignInHint
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Quick-Add Presets (only while adding a new feed)
            if (editingSource == null) {
                item { SectionHeader(extra.apiPresetsHeader) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BUILT_IN_API_PRESETS) { preset ->
                            AssistChip(
                                onClick = {
                                    name = preset.name
                                    url = preset.url
                                    format = preset.format
                                    headerName = preset.authHeaderName.ifBlank { "Authorization" }
                                    headerPrefix = preset.authHeaderPrefix
                                    showAdvancedAuth = preset.needsKey
                                },
                                label = { Text(preset.name) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("preset_chip_${preset.name.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            // Add / Edit Form Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (editingSource != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (editingSource != null) Icons.Rounded.Edit else Icons.Rounded.Api,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (editingSource != null) String.format(extra.apiEditFmt, editingSource.name) else extra.apiAddHeading,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (editingSource != null) {
                                TextButton(onClick = { resetForm() }, modifier = Modifier.testTag("custom_api_cancel_edit")) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(extra.cancel)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(extra.apiNameLabel) },
                            placeholder = { Text(extra.apiNameHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_api_name_input")
                        )

                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text(extra.apiUrlLabel) },
                            placeholder = { Text("https://example.com/feed.xml") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_api_url_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                extra.apiFormatLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CustomApiFormat.entries.forEach { option ->
                                    FilterChip(
                                        selected = format == option,
                                        onClick = { format = option },
                                        label = { Text(option.label) }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showAdvancedAuth = !showAdvancedAuth },
                            modifier = Modifier.fillMaxWidth().testTag("custom_api_toggle_auth")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (showAdvancedAuth) extra.apiHideKeySettings
                                else extra.apiShowKeySettings
                            )
                        }

                        if (showAdvancedAuth) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    extra.apiKeyStyleHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = headerName.equals("Authorization", true) && headerPrefix == "Bearer ",
                                        onClick = {
                                            headerName = "Authorization"
                                            headerPrefix = "Bearer "
                                        },
                                        label = { Text(extra.apiBearerLabel) }
                                    )
                                    FilterChip(
                                        selected = headerName.equals("X-Api-Key", true),
                                        onClick = {
                                            headerName = "X-Api-Key"
                                            headerPrefix = ""
                                        },
                                        label = { Text(extra.apiHeaderLabel) }
                                    )
                                }
                                OutlinedTextField(
                                    value = headerName,
                                    onValueChange = { headerName = it },
                                    label = { Text(extra.apiKeyHeaderLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = {
                                        apiKey = it
                                        if (it.isNotBlank()) clearExistingKey = false
                                    },
                                    label = {
                                        Text(
                                            if (editingSource?.hasApiKey == true) extra.apiNewKeyLabel
                                            else extra.apiPasteKeyLabel
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showKey = !showKey }) {
                                            Icon(
                                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showKey) extra.keyHide else extra.keyShow
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("custom_api_key_input")
                                )
                                if (editingSource != null && (editingSource.hasApiKey || editingSource.requiresKey)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Checkbox(
                                            checked = clearExistingKey,
                                            onCheckedChange = {
                                                clearExistingKey = it
                                                if (it) apiKey = ""
                                            }
                                        )
                                        Text(
                                            extra.apiRemoveKeyReq,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val currentEdit = editingSource
                                if (currentEdit != null) {
                                    onEditSource(
                                        currentEdit.id,
                                        name,
                                        url,
                                        format,
                                        if (apiKey.isNotBlank() || (currentEdit.requiresKey && !clearExistingKey)) headerName else "",
                                        if (apiKey.isNotBlank() || (currentEdit.requiresKey && !clearExistingKey)) headerPrefix else "",
                                        apiKey,
                                        clearExistingKey
                                    ) { ok ->
                                        if (ok) resetForm()
                                    }
                                } else {
                                    onAddSource(
                                        name,
                                        url,
                                        format,
                                        if (apiKey.isNotBlank()) headerName else "",
                                        if (apiKey.isNotBlank()) headerPrefix else "",
                                        apiKey
                                    ) { ok ->
                                        if (ok) resetForm()
                                    }
                                }
                            },
                            enabled = name.isNotBlank() && url.isNotBlank() && actionState !is LoadState.Loading,
                            modifier = Modifier.fillMaxWidth().testTag("custom_api_add_button")
                        ) {
                            if (actionState is LoadState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (editingSource != null) Icons.Rounded.Save else Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (editingSource != null) extra.apiTestSaveBtn else extra.apiTestAddBtn)
                        }

                        when (actionState) {
                            is LoadState.Success -> {
                                StatusBanner(text = actionState.data, isError = false, verifiedColor = extras.verifiedColor)
                            }
                            is LoadState.Error -> {
                                StatusBanner(text = actionState.message, isError = true, verifiedColor = extras.verifiedColor)
                            }
                            else -> Unit
                        }
                    }
                }
            }

            // Plain-English Privacy Note
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            extra.apiPrivacyNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Connected Sources List
            item { SectionHeader(String.format(extra.apiSavedHeaderFmt, sources.size)) }
            if (sources.isEmpty()) {
                item {
                    EmptyPlaceholderCard(
                        icon = Icons.Rounded.Api,
                        title = extra.apiEmptyTitle,
                        subtitle = extra.apiEmptySub
                    )
                }
            } else {
                items(sources, key = { it.id }) { src ->
                    val needsKeyHere = src.requiresKey && !src.hasApiKey
                    val isLive = src.lastStatus.startsWith("Connected")
                    val badgeColor = when {
                        needsKeyHere -> extras.inferredColor
                        isLive -> extras.verifiedColor
                        src.lastStatus.startsWith("Ready") || src.lastStatus.startsWith("Synced") -> MaterialTheme.colorScheme.primary
                        else -> extras.unavailableColor
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().testTag("custom_api_card_${src.id}"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        src.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        src.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = src.enabled,
                                    onCheckedChange = { onToggleSource(src.id, it) }
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (needsKeyHere) {
                                            extra.apiNeedsKeyBadge
                                        } else {
                                            src.lastStatus + if (src.lastCheckedMs > 0L) " · ${extra.relativeTime(src.lastCheckedMs)}" else ""
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                if (src.hasApiKey) {
                                    Text(
                                        String.format(extra.apiKeySavedFmt, src.maskedKeyPreview),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { startEditing(src) },
                                    modifier = Modifier.testTag("custom_api_edit_${src.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = extra.edit, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onTestSource(src.id) }) {
                                    Icon(Icons.Rounded.NetworkCheck, contentDescription = extra.check, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onRemoveSource(src.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = extra.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Live Items Preview
            if (customFeedItems.isNotEmpty()) {
                item { SectionHeader(extra.apiLatestHeader) }
                items(customFeedItems.take(12), key = { it.id }) { item ->
                    TrendCard(
                        item = item,
                        isSaved = item.title.lowercase() in savedTitles,
                        onClick = { onSelectTrend(item) },
                        onSave = { onSaveTrend(item) },
                        onExplain = { onExplain("${msgs.askExplainSimple}${item.title}") }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatusBanner(
    text: String,
    isError: Boolean,
    verifiedColor: androidx.compose.ui.graphics.Color
) {
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    else verifiedColor.copy(alpha = 0.14f)
    val tint = if (isError) MaterialTheme.colorScheme.error else verifiedColor
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
