package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CountryOption
import com.example.data.model.PlatformFeed
import com.example.data.model.SavedItemRecord
import com.example.data.model.SortFilter
import com.example.data.model.TimeWindowFilter
import com.example.data.model.TrendItem
import com.example.ui.LoadState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.TrendCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.components.platformAccentColor
import com.example.ui.components.platformIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages

@Composable
fun PlatformFeedScreen(
    platform: PlatformFeed,
    countryCode: String,
    subcategory: String,
    sortFilter: SortFilter,
    timeWindow: TimeWindowFilter,
    searchQuery: String,
    selectedSubreddit: String,
    trendingSubreddits: List<String>,
    trendsState: LoadState<List<TrendItem>>,
    savedItems: List<SavedItemRecord>,
    onSwitchPlatform: (PlatformFeed) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectSubcategory: (String) -> Unit,
    onSelectSort: (SortFilter) -> Unit,
    onSelectTimeWindow: (TimeWindowFilter) -> Unit,
    onSearch: (String) -> Unit,
    onSelectSubreddit: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onExplain: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    val savedTitles = remember(savedItems) { savedItems.map { it.title.lowercase() }.toSet() }
    var localSearch by remember(searchQuery, platform) { mutableStateOf(searchQuery) }
    var customSubInput by remember(platform) { mutableStateOf("") }
    val accent = platformAccentColor(platform)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("platform_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(platformIcon(platform), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                platform.label,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val c = CountryOption.byCode(countryCode)
                            Text(
                                "${c.flag} ${extra.countryName(c.code, c.name)} · ${extra.pfDedicatedSub}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("platform_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                    }
                }
            }

            // Quick switch between dedicated platforms
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlatformFeed.entries) { pf ->
                        FilterChip(
                            selected = pf == platform,
                            onClick = { onSwitchPlatform(pf) },
                            label = { Text(pf.shortLabel) },
                            leadingIcon = {
                                Icon(platformIcon(pf), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("platform_switch_${pf.name.lowercase()}")
                        )
                    }
                }
            }

            // Source honesty / limitation banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VerificationBadge(platform.verification)
                        Text(
                            text = extra.platformNote(platform.verification),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(extra.pfAccessFmt, extra.platformLoginNote(platform.loginMayBeRequired)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (platform.loginMayBeRequired) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                        OutlinedButton(
                            onClick = { openExternalUrl(context, platform.officialUrl) },
                            modifier = Modifier.fillMaxWidth().testTag("open_official_platform_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(String.format(extra.pfOpenDirectFmt, platform.shortLabel))
                        }
                    }
                }
            }

            // In-platform search
            item {
                OutlinedTextField(
                    value = localSearch,
                    onValueChange = { localSearch = it },
                    placeholder = { Text(String.format(extra.pfSearchWithinFmt, platform.shortLabel)) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (localSearch.isNotEmpty()) {
                            IconButton(onClick = {
                                localSearch = ""
                                onSearch("")
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = extra.clearSearch)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(localSearch) }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("platform_search_input")
                )
            }

            // Reddit Subreddit Explorer
            if (platform == PlatformFeed.REDDIT) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text("${extra.pfSubredditExplorer} (r/$selectedSubreddit)", style = MaterialTheme.typography.titleSmall)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(trendingSubreddits) { sub ->
                                    FilterChip(
                                        selected = sub.equals(selectedSubreddit, ignoreCase = true),
                                        onClick = { onSelectSubreddit(sub) },
                                        label = { Text("r/$sub") },
                                        modifier = Modifier.testTag("subreddit_chip_${sub.lowercase()}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customSubInput,
                                onValueChange = { customSubInput = it },
                                placeholder = { Text(extra.pfSubredditHint) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = {
                                    if (customSubInput.isNotBlank()) {
                                        onSelectSubreddit(customSubInput)
                                        customSubInput = ""
                                    }
                                }),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_subreddit_input")
                            )
                        }
                    }
                }
            }

            // Country selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CountryOption.ALL) { c ->
                        FilterChip(
                            selected = c.code == countryCode,
                            onClick = { onSelectCountry(c.code) },
                            label = { Text("${c.flag} ${extra.countryName(c.code, c.name)}") },
                            modifier = Modifier.testTag("platform_country_${c.code.lowercase()}")
                        )
                    }
                }
            }

            // Subcategory chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(platform.subcategories) { sub ->
                        FilterChip(
                            selected = sub == subcategory,
                            onClick = { onSelectSubcategory(sub) },
                            label = { Text(if (sub == "All") s.savedAll else msgs.subcategoryLabel(sub)) }
                        )
                    }
                }
            }

            // Sort + Time Window filters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SortFilter.entries) { sf ->
                        FilterChip(
                            selected = sf == sortFilter,
                            onClick = { onSelectSort(sf) },
                            label = { Text(extra.sortLabel(sf)) }
                        )
                    }
                    items(TimeWindowFilter.entries) { tw ->
                        FilterChip(
                            selected = tw == timeWindow,
                            onClick = { onSelectTimeWindow(tw) },
                            label = { Text(extra.timeWindowLabel(tw)) }
                        )
                    }
                }
            }

            // Feed items
            when (trendsState) {
                is LoadState.Loading, is LoadState.Idle -> item { LoadingSkeletonList(5) }
                is LoadState.Error -> item { ErrorStateCard(trendsState.message, onRetry = onRefresh) }
                is LoadState.Success -> {
                    items(trendsState.data, key = { it.id }) { item ->
                        TrendCard(
                            item = item,
                            isSaved = item.title.lowercase() in savedTitles,
                            onClick = { onSelectTrend(item) },
                            onSave = { onSaveTrend(item) },
                            onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, platform.shortLabel, item.title)) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
