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
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CountryOption
import com.example.data.model.CrossPlatformTopicReport
import com.example.data.model.PlatformFeed
import com.example.data.model.TrendItem
import com.example.ui.CrossPlatformPairState
import com.example.ui.LoadState
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.components.platformAccentColor
import com.example.ui.components.platformIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages

@Composable
fun CrossPlatformCompareScreen(
    pairState: CrossPlatformPairState,
    topicReportState: LoadState<CrossPlatformTopicReport>,
    onComparePair: (PlatformFeed, PlatformFeed, String) -> Unit,
    onCheckTopic: (String, String) -> Unit,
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
    var topicQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (pairState.trendsA.isEmpty() && pairState.trendsB.isEmpty() && !pairState.loading) {
            onComparePair(pairState.platformA, pairState.platformB, pairState.countryCode)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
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
                        IconButton(onClick = onBack, modifier = Modifier.testTag("cross_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                extra.crossTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                extra.crossSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { onComparePair(pairState.platformA, pairState.platformB, pairState.countryCode) },
                        modifier = Modifier.testTag("cross_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                    }
                }
            }

            // Topic / Meme / Person Spread Checker
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(extra.crossSpreadHeading, style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = topicQuery,
                                onValueChange = { topicQuery = it },
                                placeholder = { Text(extra.crossSpreadPlaceholder) },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    if (topicQuery.isNotBlank()) onCheckTopic(topicQuery, pairState.countryCode)
                                }),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cross_topic_input")
                            )
                            Button(
                                onClick = { onCheckTopic(topicQuery, pairState.countryCode) },
                                enabled = topicQuery.isNotBlank() && topicReportState !is LoadState.Loading,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("cross_topic_check_button")
                            ) {
                                Text(extra.check)
                            }
                        }
                        Text(
                            text = extra.crossSpreadNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Topic Spread Results
            when (topicReportState) {
                is LoadState.Idle -> Unit
                is LoadState.Loading -> item { LoadingSkeletonList(3) }
                is LoadState.Error -> item {
                    ErrorStateCard(
                        message = topicReportState.message,
                        onRetry = { onCheckTopic(topicQuery, pairState.countryCode) }
                    )
                }
                is LoadState.Success -> {
                    val report = topicReportState.data
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = String.format(extra.crossFoundFmt, report.query, report.sharedPlatformCount, report.matches.size),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                report.earliestObserved?.let { earliest ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = String.format(extra.crossEarliestFmt, earliest.platform, extra.relativeTime(earliest.publishedAtMillis)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (earliest.url.isNotBlank()) {
                                        Text(
                                            text = String.format(extra.crossSourceFmt, earliest.source, earliest.title),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } ?: Text(
                                    text = extra.crossNoDated,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(report.matches, key = { "tm_${it.platform.name}" }) { match ->
                        val accent = platformAccentColor(match.platform)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(platformIcon(match.platform), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                        }
                                        Text(match.platform.label, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (match.items.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Text(
                                            text = if (match.items.isNotEmpty()) String.format(extra.crossMatchesFmt, match.items.size) else extra.crossNoMatch,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (match.items.isNotEmpty()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (match.items.isNotEmpty()) {
                                    match.items.take(2).forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "${item.source} · ${extra.relativeTime(item.publishedAtMillis)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (item.url.isNotBlank()) {
                                                IconButton(onClick = { openExternalUrl(context, item.url) }) {
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = extra.openOriginal, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preset Platform vs Platform Comparisons
            item { SectionHeader(extra.crossSideBySideHeading) }
            item {
                val vs = extra.worldVs
                val presets = listOf(
                    Triple("Reddit $vs X", PlatformFeed.REDDIT, PlatformFeed.X_TWITTER),
                    Triple("TikTok $vs YouTube", PlatformFeed.TIKTOK, PlatformFeed.YOUTUBE),
                    Triple("Reddit $vs Instagram", PlatformFeed.REDDIT, PlatformFeed.INSTAGRAM),
                    Triple("Twitch $vs YouTube", PlatformFeed.TWITCH, PlatformFeed.YOUTUBE),
                    Triple("Spotify $vs TikTok", PlatformFeed.SPOTIFY, PlatformFeed.TIKTOK)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { (label, a, b) ->
                        FilterChip(
                            selected = pairState.platformA == a && pairState.platformB == b,
                            onClick = { onComparePair(a, b, pairState.countryCode) },
                            label = { Text(label) },
                            leadingIcon = { Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            // Country filter
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CountryOption.ALL) { c ->
                        FilterChip(
                            selected = c.code == pairState.countryCode,
                            onClick = { onComparePair(pairState.platformA, pairState.platformB, c.code) },
                            label = { Text("${c.flag} ${extra.countryName(c.code, c.name)}") }
                        )
                    }
                }
            }

            // Platform A selector
            item {
                Text(String.format(extra.crossPlatformAFmt, pairState.platformA.label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlatformFeed.entries) { pf ->
                        FilterChip(
                            selected = pf == pairState.platformA,
                            onClick = { onComparePair(pf, pairState.platformB, pairState.countryCode) },
                            label = { Text(pf.shortLabel) }
                        )
                    }
                }
            }

            // Platform B selector
            item {
                Text(String.format(extra.crossPlatformBFmt, pairState.platformB.label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlatformFeed.entries.filter { it != pairState.platformA }) { pf ->
                        FilterChip(
                            selected = pf == pairState.platformB,
                            onClick = { onComparePair(pairState.platformA, pf, pairState.countryCode) },
                            label = { Text(pf.shortLabel) }
                        )
                    }
                }
            }

            // Side-by-side results
            when {
                pairState.loading -> item { LoadingSkeletonList(4) }
                pairState.error != null -> item {
                    ErrorStateCard(
                        message = pairState.error,
                        onRetry = { onComparePair(pairState.platformA, pairState.platformB, pairState.countryCode) }
                    )
                }
                else -> {
                    if (pairState.sharedTopics.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        String.format(extra.crossOverlapFmt, pairState.platformA.shortLabel, pairState.platformB.shortLabel),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    pairState.earliestShared?.let { e ->
                                        Text(
                                            String.format(extra.crossEarliestOverlapFmt, e.platform, extra.relativeTime(e.publishedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    pairState.sharedTopics.forEach { t ->
                                        Text("• $t", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("${pairState.platformA.label} (${pairState.trendsA.size})")
                        VerificationBadge(pairState.platformA.verification)
                    }
                    if (pairState.trendsA.isEmpty()) {
                        item {
                            EmptyPlaceholderCard(
                                icon = platformIcon(pairState.platformA),
                                title = extra.crossNoLiveTitle,
                                subtitle = extra.platformNote(pairState.platformA.verification)
                            )
                        }
                    } else {
                        items(pairState.trendsA.take(5), key = { "pa_${it.id}" }) { item ->
                            TrendCard(
                                item = item,
                                onClick = { onSelectTrend(item) },
                                onSave = { onSaveTrend(item) },
                                onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, pairState.platformA.shortLabel, item.title)) }
                            )
                        }
                    }

                    item {
                        SectionHeader("${pairState.platformB.label} (${pairState.trendsB.size})")
                        VerificationBadge(pairState.platformB.verification)
                    }
                    if (pairState.trendsB.isEmpty()) {
                        item {
                            EmptyPlaceholderCard(
                                icon = platformIcon(pairState.platformB),
                                title = extra.crossNoLiveTitle,
                                subtitle = extra.platformNote(pairState.platformB.verification)
                            )
                        }
                    } else {
                        items(pairState.trendsB.take(5), key = { "pb_${it.id}" }) { item ->
                            TrendCard(
                                item = item,
                                onClick = { onSelectTrend(item) },
                                onSave = { onSaveTrend(item) },
                                onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, pairState.platformB.shortLabel, item.title)) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
