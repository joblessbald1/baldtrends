package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsStory
import com.example.data.model.TrendItem
import com.example.data.remote.SearchSuggestionResult
import com.example.ui.LoadState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.NewsStoryCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    searchState: LoadState<Pair<List<TrendItem>, List<NewsStory>>>,
    history: List<String>,
    suggestions: List<String>,
    liveSuggestions: SearchSuggestionResult,
    onQueryChanged: (String) -> Unit,
    onClearSuggestions: () -> Unit,
    onSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onSaveNews: (NewsStory) -> Unit,
    onExplain: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    var query by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var showDropdown by remember { mutableStateOf(false) }

    val historyLower = remember(history) { history.map { it.lowercase() }.toSet() }

    fun submitSearch(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        query = clean
        submittedQuery = clean
        showDropdown = false
        focusManager.clearFocus()
        onSearch(clean)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = {
                                query = it
                                showDropdown = it.trim().isNotEmpty()
                                onQueryChanged(it)
                            },
                            placeholder = {
                                Text(
                                    strings.searchPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            query = ""
                                            showDropdown = false
                                            onClearSuggestions()
                                        },
                                        modifier = Modifier.testTag("search_clear_button")
                                    ) {
                                        Icon(Icons.Rounded.Clear, contentDescription = extra.clearSearch)
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submitSearch(query) }),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("universal_search_input")
                        )
                    }

                    // YouTube-style live autocomplete & autocorrect dropdown
                    val hasDropdownContent = showDropdown && query.trim().length >= 2 &&
                        (liveSuggestions.didYouMean != null || liveSuggestions.suggestions.isNotEmpty())
                    if (hasDropdownContent) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_suggestions_dropdown"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 4.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val correction = liveSuggestions.didYouMean
                                if (!correction.isNullOrBlank() && !correction.equals(query.trim(), ignoreCase = true)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { submitSearch(correction) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("search_did_you_mean_row"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoFixHigh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                strings.searchDidYouMean,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                correction,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (liveSuggestions.suggestions.isNotEmpty()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    }
                                }

                                liveSuggestions.suggestions.forEachIndexed { idx, suggestion ->
                                    val isRecent = suggestion.lowercase() in historyLower
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { submitSearch(suggestion) }
                                            .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                            .testTag("search_suggestion_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isRecent) Icons.Rounded.History else Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 10.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                query = suggestion
                                                showDropdown = true
                                                onQueryChanged(suggestion)
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.NorthWest,
                                                contentDescription = suggestion,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (idx < liveSuggestions.suggestions.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Post-search "Did you mean?" helper if query looks misspelled
            val postCorrection = liveSuggestions.didYouMean
            if (
                !showDropdown &&
                !postCorrection.isNullOrBlank() &&
                !postCorrection.equals(submittedQuery, ignoreCase = true) &&
                searchState !is LoadState.Idle
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { submitSearch(postCorrection) }
                            .testTag("search_post_did_you_mean"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.searchDidYouMean} \"$postCorrection\"?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (history.isNotEmpty() && !showDropdown && searchState !is LoadState.Success) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.searchRecent,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onClearHistory) { Text(strings.searchClear) }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        history.take(8).forEach { h ->
                            AssistChip(
                                onClick = { submitSearch(h) },
                                label = { Text(h) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            if (suggestions.isNotEmpty() && !showDropdown && searchState is LoadState.Idle) {
                item {
                    SectionHeader(strings.searchSuggested)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.take(10).forEach { s ->
                            AssistChip(
                                onClick = { submitSearch(s) },
                                label = { Text(s) }
                            )
                        }
                    }
                }
            }

            when (searchState) {
                is LoadState.Idle -> {}
                is LoadState.Loading -> item { LoadingSkeletonList(4) }
                is LoadState.Error -> item { ErrorStateCard(searchState.message, onRetry = { submitSearch(query) }) }
                is LoadState.Success -> {
                    val (trends, news) = searchState.data
                    if (trends.isNotEmpty()) {
                        item { SectionHeader(strings.searchTopMatches) }
                        items(trends, key = { it.id }) { item ->
                            TrendCard(
                                item = item,
                                onClick = { onSelectTrend(item) },
                                onSave = { onSaveTrend(item) },
                                onExplain = { onExplain("${msgs.askExplainSimple}${item.title}") }
                            )
                        }
                    }
                    if (news.isNotEmpty()) {
                        item { SectionHeader(strings.searchRelatedNews) }
                        items(news, key = { "sn_${it.id}" }) { story ->
                            NewsStoryCard(
                                story = story,
                                onClick = { openExternalUrl(context, story.url) },
                                onSave = { onSaveNews(story) },
                                onExplain = { onExplain("${msgs.askWhatHappened}${story.title}") }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
