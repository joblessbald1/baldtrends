package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SavedItemRecord
import com.example.ui.components.CloudSignInCard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareText
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings

private val SAVED_FILTERS = listOf(
    "ALL" to "All",
    "TREND" to "Trends",
    "NEWS" to "News",
    "PERSON" to "People",
    "MEME" to "Memes",
    "EXPLANATION" to "AI Notes"
)

@Composable
fun SavedScreen(
    isSignedIn: Boolean,
    savedItems: List<SavedItemRecord>,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onExplain: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filtered = remember(savedItems, selectedFilter) {
        if (selectedFilter == "ALL") savedItems else savedItems.filter { it.itemType == selectedFilter }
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
                Column {
                    Text(strings.savedTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (isSignedIn) "${savedItems.size}" else strings.savedSignInPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isSignedIn) {
                item {
                    CloudSignInCard(
                        title = strings.savedTitle,
                        subtitle = strings.savedSignInPrompt,
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError
                    )
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SAVED_FILTERS) { (key, _) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(strings.savedFilterLabel(key)) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_bookmarks),
                                    contentDescription = extra.savedEmptyTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                )
                                Text(extra.savedEmptyTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    extra.savedEmptySub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        SavedRecordCard(
                            item = item,
                            onOpen = { openExternalUrl(context, item.url) },
                            onShare = {
                                val summary = item.content.ifBlank { item.url }
                                shareText(context, item.title, "${item.title}\n$summary", extra.shareVia)
                            },
                            onExplain = { onExplain(item.title) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SavedRecordCard(
    item: SavedItemRecord,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onExplain: () -> Unit,
    onDelete: () -> Unit
) {
    val extra = LocalExtraStrings.current
    val s = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = item.url.isNotBlank(), onClick = onOpen)
            .testTag("saved_item_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = s.savedFilterLabel(item.itemType),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${item.source} · ${item.country}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.content.isNotBlank()) {
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.url.isNotBlank()) {
                    IconButton(onClick = onOpen) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = extra.openOriginal, modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = extra.share, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onExplain) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = extra.explainWithAi, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = extra.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
