package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalPrefs
import com.example.data.model.DailyBriefingData
import com.example.data.model.NewsStory
import com.example.data.model.TrendItem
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
import java.util.Locale

@Composable
fun DailyBriefingScreen(
    briefingState: LoadState<DailyBriefingData>,
    prefs: LocalPrefs,
    onGenerate: () -> Unit,
    onUpdateSchedule: (Boolean, Int, Int) -> Unit,
    onUpdatePlatforms: (Set<String>) -> Unit,
    onSelectTrend: (TrendItem) -> Unit,
    onSaveTrend: (TrendItem) -> Unit,
    onSaveNews: (NewsStory) -> Unit,
    onExplain: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    var enabled by remember(prefs.briefingEnabled) { mutableStateOf(prefs.briefingEnabled) }
    var hour by remember(prefs.briefingHour) { mutableIntStateOf(prefs.briefingHour) }
    var minute by remember(prefs.briefingMinute) { mutableIntStateOf(prefs.briefingMinute) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            enabled = true
            onUpdateSchedule(true, hour, minute)
        }
    }

    LaunchedEffect(Unit) {
        if (briefingState is LoadState.Idle) onGenerate()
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("briefing_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                extra.briefTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (briefingState is LoadState.Success) String.format(extra.briefSubFmt, extra.relativeTime(briefingState.data.generatedAtMillis)) else extra.briefSubIdle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onGenerate, modifier = Modifier.testTag("briefing_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = extra.refresh)
                    }
                }
            }

            // Notification Scheduling Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(extra.briefReminderTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        String.format(Locale.US, extra.briefScheduledFmt, hour, minute),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { checked ->
                                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        enabled = checked
                                        onUpdateSchedule(checked, hour, minute)
                                    }
                                },
                                modifier = Modifier.testTag("briefing_schedule_switch")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { hour = (hour + 23) % 24 }) { Text("−1h") }
                            FilledTonalButton(onClick = { hour = (hour + 1) % 24 }) { Text("+1h") }
                            Button(
                                onClick = {
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateSchedule(enabled, hour, minute)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(extra.briefSaveTime) }
                        }
                    }
                }
            }

            // Platform customization chips
            item {
                val options = listOf("INSTAGRAM" to "Instagram", "TIKTOK" to "TikTok", "YOUTUBE" to "YouTube", "REDDIT" to "Reddit")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(extra.briefIncludedPlatforms, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(options) { (key, label) ->
                            val selected = key in prefs.briefingPlatforms
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) prefs.briefingPlatforms - key else prefs.briefingPlatforms + key
                                    onUpdatePlatforms(updated)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            when (briefingState) {
                is LoadState.Loading, is LoadState.Idle -> item { LoadingSkeletonList(5) }
                is LoadState.Error -> item { ErrorStateCard(briefingState.message, onRetry = onGenerate) }
                is LoadState.Success -> {
                    val b = briefingState.data
                    if (b.worldwideTop.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecWorld) }
                        items(b.worldwideTop, key = { "bw_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain("${msgs.askExplainSimple}${item.title}") })
                        }
                    }
                    if (b.countryTop.isNotEmpty()) {
                        val cName = extra.countryName(b.selectedCountry.code, b.selectedCountry.name)
                        item { SectionHeader(String.format(extra.briefSecCountryFmt, b.selectedCountry.flag, cName)) }
                        items(b.countryTop, key = { "bc_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain(String.format(msgs.askWhyTrendingInFmt, cName, item.title)) })
                        }
                    }
                    if (b.instagramTop.isNotEmpty()) {
                        item { SectionHeader(String.format(extra.briefSecPlatformFmt, "Instagram")) }
                        items(b.instagramTop, key = { "big_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, "Instagram", item.title)) })
                        }
                    }
                    if (b.tiktokTop.isNotEmpty()) {
                        item { SectionHeader(String.format(extra.briefSecPlatformFmt, "TikTok")) }
                        items(b.tiktokTop, key = { "btt_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, "TikTok", item.title)) })
                        }
                    }
                    if (b.youtubeTop.isNotEmpty()) {
                        item { SectionHeader(String.format(extra.briefSecPlatformFmt, "YouTube")) }
                        items(b.youtubeTop, key = { "byt_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain(String.format(msgs.askWhyTrendingOnFmt, "YouTube", item.title)) })
                        }
                    }
                    if (b.redditTop.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecReddit) }
                        items(b.redditTop, key = { "brd_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain("${msgs.askSummarizeDiscussion}${item.title}") })
                        }
                    }
                    if (b.importantNews.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecNews) }
                        items(b.importantNews, key = { "bn_${it.id}" }) { story ->
                            NewsStoryCard(story, onClick = { openExternalUrl(context, story.url) }, onSave = { onSaveNews(story) }, onExplain = { onExplain("${msgs.askWhatHappened}${story.title}") })
                        }
                    }
                    if (b.viralPersonalities.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecPeople) }
                        items(b.viralPersonalities, key = { "bp_${it.id}" }) { story ->
                            NewsStoryCard(story, onClick = { openExternalUrl(context, story.url) }, onSave = { onSaveNews(story) }, onExplain = { onExplain("${msgs.askWhoInvolved}${story.title}") })
                        }
                    }
                    if (b.internetSlang.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecSlang) }
                        items(b.internetSlang, key = { "bs_${it.id}" }) { item ->
                            TrendCard(item, onClick = { onSelectTrend(item) }, onSave = { onSaveTrend(item) }, onExplain = { onExplain("${msgs.askExplainSimple}${item.title}") })
                        }
                    }
                    if (b.majorDevelopments.isNotEmpty()) {
                        item { SectionHeader(extra.briefSecDev) }
                        items(b.majorDevelopments, key = { "bd_${it.id}" }) { story ->
                            NewsStoryCard(story, onClick = { openExternalUrl(context, story.url) }, onSave = { onSaveNews(story) }, onExplain = { onExplain("${msgs.askSummarizeUpdate}${story.title}") })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
