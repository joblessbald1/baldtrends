package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CountryOption
import com.example.data.model.NewsStory
import com.example.data.model.PlatformFeed
import com.example.data.model.SavedItemRecord
import com.example.data.model.TrendItem
import com.example.ui.HomeFeedData
import com.example.ui.LoadState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.NewsStoryCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.components.platformAccentColor
import com.example.ui.components.platformIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    homeState: LoadState<HomeFeedData>,
    customFeedItems: List<TrendItem>,
    selectedCountry: CountryOption,
    savedItems: List<SavedItemRecord>,
    unreadAlertCount: Int,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWhoIsThis: () -> Unit,
    onOpenAiExplainer: (String?) -> Unit,
    onOpenBriefing: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlatform: (PlatformFeed) -> Unit,
    onOpenPlatformsHub: () -> Unit,
    onOpenCrossCompare: () -> Unit,
    onOpenCustomApis: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenWorld: () -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onSaveNews: (NewsStory) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    val localizedCountryName = extra.countryName(selectedCountry.code, selectedCountry.name)
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> strings.goodMorning
        in 12..17 -> strings.goodAfternoon
        else -> strings.goodEvening
    }
    val savedTitles = remember(savedItems) { savedItems.map { it.title.lowercase() }.toSet() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand & Action Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "BALDTRENDS",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = msgs.liveBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("home_refresh_button")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                        }
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_alerts_button")) {
                            Box {
                                Icon(Icons.Rounded.Notifications, contentDescription = extra.notifTitle)
                                if (unreadAlertCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle)
                        }
                    }
                }
            }

            // Editorial Hero Pulse Banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 152.dp)
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenBriefing)
                        .testTag("home_hero_banner"),
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFF0A0F1E),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 152.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trend_pulse_hero),
                            contentDescription = strings.whatsHappeningToday,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xEB060A14),
                                            Color(0xBD060A14),
                                            Color(0x3D060A14)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 152.dp)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2DD4BF).copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "${selectedCountry.flag} $localizedCountryName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF5EEAD4),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (homeState is LoadState.Success) {
                                    Text(
                                        text = extra.relativeTime(homeState.data.lastUpdatedMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.whatsHappeningToday,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.heroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Universal Search Bar
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = extra.explainWithAi,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Quick Feature Shortcuts
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickPill(
                            icon = Icons.Rounded.PersonSearch,
                            label = strings.quickWhoIsThis,
                            onClick = onOpenWhoIsThis,
                            tag = "quick_who_is_this"
                        )
                    }
                    item {
                        QuickPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = strings.quickAiExplainer,
                            onClick = { onOpenAiExplainer(null) },
                            tag = "quick_ai_explainer"
                        )
                    }
                    item {
                        QuickPill(
                            icon = Icons.Rounded.Newspaper,
                            label = strings.quickDailyBriefing,
                            onClick = onOpenBriefing,
                            tag = "quick_daily_briefing"
                        )
                    }
                    item {
                        QuickPill(
                            icon = Icons.Rounded.TrendingUp,
                            label = strings.quickComparePlatforms,
                            onClick = onOpenCrossCompare,
                            tag = "quick_compare_platforms"
                        )
                    }
                    item {
                        QuickPill(
                            icon = Icons.Rounded.TrendingUp,
                            label = strings.quickCompareCountries,
                            onClick = onOpenWorld,
                            tag = "quick_compare"
                        )
                    }
                }
            }

            // Individual Social Platform Trend Sections
            item {
                SectionHeader(
                    title = strings.sectionExplorePlatform,
                    actionLabel = strings.actionSeeAll,
                    onAction = onOpenPlatformsHub
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PlatformFeed.entries, key = { it.name }) { pf ->
                        val accent = platformAccentColor(pf)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenPlatform(pf) }
                                .testTag("home_platform_${pf.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(92.dp)
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = platformIcon(pf),
                                        contentDescription = pf.shortLabel,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = pf.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            when (homeState) {
                is LoadState.Loading, is LoadState.Idle -> {
                    item { LoadingSkeletonList(count = 4) }
                }
                is LoadState.Error -> {
                    item { ErrorStateCard(message = homeState.message, onRetry = onRefresh) }
                }
                is LoadState.Success -> {
                    val data = homeState.data

                    // Trending Worldwide horizontal carousel
                    if (data.worldwideTrends.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionTrendingWorldwide,
                                actionLabel = strings.actionSeeAll,
                                onAction = { onOpenPlatform(PlatformFeed.GOOGLE_SEARCH) }
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(data.worldwideTrends.take(8), key = { it.id }) { trend ->
                                    WorldwideHighlightCard(
                                        item = trend,
                                        explainLabel = strings.actionExplain,
                                        onClick = { onSelectTrend(trend) },
                                        onExplain = { onOpenAiExplainer("${msgs.askWhyTrending}${trend.title}") }
                                    )
                                }
                            }
                        }
                    }

                    // Country-Specific Discoveries
                    if (data.countryTrends.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "${selectedCountry.flag} $localizedCountryName",
                                actionLabel = strings.actionExploreMap,
                                onAction = onOpenWorld
                            )
                        }
                        items(data.countryTrends.take(4), key = { "c_${it.id}" }) { trend ->
                            TrendCard(
                                item = trend,
                                isSaved = trend.title.lowercase() in savedTitles,
                                onClick = { onSelectTrend(trend) },
                                onSave = { onSaveTrend(trend) },
                                onExplain = { onOpenAiExplainer(String.format(msgs.askWhyTrendingInFmt, localizedCountryName, trend.title)) }
                            )
                        }
                    }

                    // Fastest-Growing Trends
                    if (data.fastestGrowing.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionFastestGrowing,
                                actionLabel = strings.actionSeeAll,
                                onAction = { onOpenPlatform(PlatformFeed.TECH) }
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(data.fastestGrowing, key = { "fg_${it.id}" }) { trend ->
                                    AssistChip(
                                        onClick = { onSelectTrend(trend) },
                                        label = {
                                            Text(
                                                text = if (trend.trafficHint.isNotBlank()) "${trend.title} · ${trend.trafficHint}" else trend.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.TrendingUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Viral Memes
                    if (data.viralMemes.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionViralMemes,
                                actionLabel = strings.actionSeeAll,
                                onAction = { onOpenPlatform(PlatformFeed.MEMES) }
                            )
                        }
                        items(data.viralMemes.take(3), key = { "m_${it.id}" }) { meme ->
                            TrendCard(
                                item = meme,
                                isSaved = meme.title.lowercase() in savedTitles,
                                onClick = { onSelectTrend(meme) },
                                onSave = { onSaveTrend(meme) },
                                onExplain = { onOpenAiExplainer("${msgs.askWhatMeme}${meme.title}") }
                            )
                        }
                    }

                    // Recently Popular Discussions (Reddit + Hacker News)
                    if (data.popularDiscussions.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionPopularDiscussions,
                                actionLabel = "Reddit",
                                onAction = { onOpenPlatform(PlatformFeed.REDDIT) }
                            )
                        }
                        items(data.popularDiscussions.take(3), key = { "disc_${it.id}" }) { disc ->
                            TrendCard(
                                item = disc,
                                isSaved = disc.title.lowercase() in savedTitles,
                                onClick = { onSelectTrend(disc) },
                                onSave = { onSaveTrend(disc) },
                                onExplain = { onOpenAiExplainer("${msgs.askSummarizeDiscussion}${disc.title}") }
                            )
                        }
                    }

                    // Trending Personalities
                    if (data.trendingPersonalities.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionTrendingPeople,
                                actionLabel = strings.quickWhoIsThis,
                                onAction = onOpenWhoIsThis
                            )
                        }
                        items(data.trendingPersonalities.take(3), key = { "p_${it.id}" }) { story ->
                            NewsStoryCard(
                                story = story,
                                onClick = { openExternalUrl(context, story.url) },
                                onSave = { onSaveNews(story) },
                                onExplain = { onOpenAiExplainer("${msgs.askWhoInvolved}${story.title}") }
                            )
                        }
                    }

                    // Latest Real-World News
                    if (data.latestNews.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionLatestNews,
                                actionLabel = strings.actionAllNews,
                                onAction = onOpenNews
                            )
                        }
                        items(data.latestNews.take(4), key = { "n_${it.id}" }) { story ->
                            NewsStoryCard(
                                story = story,
                                onClick = { openExternalUrl(context, story.url) },
                                onSave = { onSaveNews(story) },
                                onExplain = { onOpenAiExplainer("${msgs.askWhatHappened}${story.title}") }
                            )
                        }
                    }

                    // Custom User-Added APIs & Feeds
                    if (customFeedItems.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionFromCustomApis,
                                actionLabel = strings.actionManage,
                                onAction = onOpenCustomApis
                            )
                        }
                        items(customFeedItems.take(4), key = { "cust_${it.id}" }) { item ->
                            TrendCard(
                                item = item,
                                isSaved = item.title.lowercase() in savedTitles,
                                onClick = { onSelectTrend(item) },
                                onSave = { onSaveTrend(item) },
                                onExplain = { onOpenAiExplainer("${msgs.askSummarizeUpdate}${item.title}") }
                            )
                        }
                    }

                    // Personalized Recommendations based on saved items or selected country
                    item {
                        val recTitle = if (savedItems.isNotEmpty()) strings.navSaved else "${selectedCountry.flag} $localizedCountryName"
                        val recs = if (savedItems.isNotEmpty()) data.techHighlights.take(2) else data.countryTrends.drop(4).take(2)
                        if (recs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(title = recTitle)
                                recs.forEach { trend ->
                                    TrendCard(
                                        item = trend,
                                        isSaved = trend.title.lowercase() in savedTitles,
                                        onClick = { onSelectTrend(trend) },
                                        onSave = { onSaveTrend(trend) },
                                        onExplain = { onOpenAiExplainer("${msgs.askExplainWhyMatters}${trend.title}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun WorldwideHighlightCard(
    item: TrendItem,
    explainLabel: String,
    onClick: () -> Unit,
    onExplain: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(282.dp)
            .heightIn(min = 176.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 176.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerificationBadge(item.verification)
                Text(
                    text = LocalExtraStrings.current.relativeTime(item.publishedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.source} · ${item.country}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.trafficHint.ifBlank { item.platform },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onExplain)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = explainLabel,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(explainLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}
