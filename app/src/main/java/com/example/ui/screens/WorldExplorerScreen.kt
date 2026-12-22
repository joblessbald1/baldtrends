package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CountryOption
import com.example.data.model.PlatformFeed
import com.example.data.model.TrendItem
import com.example.ui.CountryCompareState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.components.platformIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import kotlin.math.roundToInt

@Composable
fun WorldExplorerScreen(
    compareState: CountryCompareState,
    onSelectPlatform: (PlatformFeed) -> Unit,
    onApplyPreset: (PlatformFeed, String, String) -> Unit,
    onSelectPrimaryCountry: (String) -> Unit,
    onSelectCompareCountry: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onExplain: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    val primaryName = extra.countryName(compareState.primaryCountry.code, compareState.primaryCountry.name)
    val compareName = extra.countryName(compareState.compareCountry.code, compareState.compareCountry.name)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.worldTitle, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            strings.worldSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("world_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                    }
                }
            }

            // Interactive World Map
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large),
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFF0A0F1E),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_world_map_art),
                                contentDescription = strings.worldTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            val w = constraints.maxWidth.toFloat()
                            val h = constraints.maxHeight.toFloat()
                            val pinHalfPx = with(LocalDensity.current) { 24.dp.roundToPx() }
                            CountryOption.ALL.filter { it.featuredOnMap }.forEach { country ->
                                val isPrimary = country.code == compareState.primaryCountry.code
                                val isCompare = country.code == compareState.compareCountry.code
                                val pinColor = when {
                                    isPrimary -> Color(0xFF2DD4BF)
                                    isCompare -> Color(0xFF818CF8)
                                    else -> Color.White.copy(alpha = 0.85f)
                                }
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (country.mapX * w).roundToInt() - pinHalfPx,
                                                (country.mapY * h).roundToInt() - pinHalfPx
                                            )
                                        }
                                        .minimumInteractiveComponentSize()
                                        .size(if (isPrimary || isCompare) 34.dp else 28.dp)
                                        .clip(CircleShape)
                                        .background(pinColor.copy(alpha = if (isPrimary || isCompare) 0.34f else 0.14f))
                                        .clickable { onSelectPrimaryCountry(country.code) }
                                        .testTag("map_pin_${country.code.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isPrimary || isCompare) 14.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(pinColor)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(
                                Color(0xFF2DD4BF),
                                "${extra.worldPrimaryCountry}: ${compareState.primaryCountry.flag} $primaryName",
                                modifier = Modifier.weight(1f)
                            )
                            LegendDot(
                                Color(0xFF818CF8),
                                String.format(extra.worldCompareLabelFmt, "${compareState.compareCountry.flag} $compareName"),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Preset comparisons
            item {
                Text(
                    extra.worldQuickComparisons,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val us = extra.countryName("US", "USA")
                val india = extra.countryName("IN", "India")
                val ww = extra.countryName("WW", "Worldwide")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = compareState.platform == PlatformFeed.INSTAGRAM && compareState.primaryCountry.code == "US" && compareState.compareCountry.code == "IN",
                            onClick = { onApplyPreset(PlatformFeed.INSTAGRAM, "US", "IN") },
                            label = { Text("Instagram: $us ${extra.worldVs} $india") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = compareState.platform == PlatformFeed.REDDIT && compareState.primaryCountry.code == "WW" && compareState.compareCountry.code == "US",
                            onClick = { onApplyPreset(PlatformFeed.REDDIT, "WW", "US") },
                            label = { Text("Reddit: $ww ${extra.worldVs} $us") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = compareState.platform == PlatformFeed.YOUTUBE && compareState.primaryCountry.code == "IN" && compareState.compareCountry.code == "US",
                            onClick = { onApplyPreset(PlatformFeed.YOUTUBE, "IN", "US") },
                            label = { Text("YouTube: $india ${extra.worldVs} $us") }
                        )
                    }
                }
            }

            // Platform selector for comparison
            item {
                Text(
                    extra.worldPlatformToCompare,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlatformFeed.entries) { pf ->
                        FilterChip(
                            selected = pf == compareState.platform,
                            onClick = { onSelectPlatform(pf) },
                            label = { Text(pf.shortLabel) },
                            leadingIcon = { Icon(platformIcon(pf), contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            // Primary Country selector
            item {
                Text(
                    extra.worldPrimaryCountry,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CountryOption.ALL) { country ->
                        FilterChip(
                            selected = country.code == compareState.primaryCountry.code,
                            onClick = { onSelectPrimaryCountry(country.code) },
                            label = { Text("${country.flag} ${extra.countryName(country.code, country.name)}") }
                        )
                    }
                }
            }

            // Compare Country selector
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        extra.worldCompareAgainst,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CountryOption.ALL.filter { it.code != compareState.primaryCountry.code }) { country ->
                        FilterChip(
                            selected = country.code == compareState.compareCountry.code,
                            onClick = { onSelectCompareCountry(country.code) },
                            label = { Text("${country.flag} ${extra.countryName(country.code, country.name)}") }
                        )
                    }
                }
            }

            if (compareState.loading) {
                item { LoadingSkeletonList(4) }
            } else if (compareState.error != null) {
                item { ErrorStateCard(compareState.error, onRetry = onRefresh) }
            } else {
                // Overlapping / Shared topics
                if (compareState.sharedTopics.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    String.format(extra.worldSharedTrendsFmt, primaryName, compareName),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                compareState.sharedTopics.forEach { topic ->
                                    Text("• $topic", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                // Side-by-side summary metrics
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompareStatCard(
                            label = "${compareState.primaryCountry.flag} $primaryName",
                            count = compareState.primaryTrends.size,
                            topTitle = compareState.primaryTrends.firstOrNull()?.title ?: extra.noLiveItems,
                            modifier = Modifier.weight(1f)
                        )
                        CompareStatCard(
                            label = "${compareState.compareCountry.flag} $compareName",
                            count = compareState.compareTrends.size,
                            topTitle = compareState.compareTrends.firstOrNull()?.title ?: extra.noLiveItems,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SectionHeader(title = "${compareState.primaryCountry.flag} $primaryName")
                }
                items(compareState.primaryTrends.take(6), key = { "p_${it.id}" }) { trend ->
                    TrendCard(
                        item = trend,
                        onClick = { onSelectTrend(trend) },
                        onSave = { onSaveTrend(trend) },
                        onExplain = { onExplain(String.format(msgs.askWhyTrendingInFmt, primaryName, trend.title)) }
                    )
                }

                item {
                    SectionHeader(title = "${compareState.compareCountry.flag} $compareName")
                }
                items(compareState.compareTrends.take(6), key = { "c_${it.id}" }) { trend ->
                    TrendCard(
                        item = trend,
                        onClick = { onSelectTrend(trend) },
                        onSave = { onSaveTrend(trend) },
                        onExplain = { onExplain(String.format(msgs.askWhyTrendingInFmt, compareName, trend.title)) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFE2E8F0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompareStatCard(
    label: String,
    count: Int,
    topTitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$count live trends",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "#1: $topTitle",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
