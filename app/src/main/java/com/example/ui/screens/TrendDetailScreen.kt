package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CountryOption
import com.example.data.model.TrendItem
import com.example.data.model.extractHostLabel
import com.example.data.model.urlMatchesDirectPlatform
import com.example.ui.TrendDetailState
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareText
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendDetailScreen(
    state: TrendDetailState,
    isSaved: Boolean,
    onSelectRelated: (TrendItem) -> Unit,
    onSave: (TrendItem) -> Unit,
    onExplain: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    val item = state.item

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (item == null) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(extra.detailNoneSelected, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onBack) { Text(s.back) }
            }
            return@Box
        }

        val country = CountryOption.byCode(item.country)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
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
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                        }
                        Text(
                            extra.detailTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { shareText(context, item.title, "${item.title}\n${item.url}", extra.shareVia) },
                            modifier = Modifier.testTag("detail_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = extra.share)
                        }
                        IconButton(
                            onClick = { onSave(item) },
                            modifier = Modifier.testTag("detail_save_button")
                        ) {
                            Icon(
                                if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isSaved) extra.saved else extra.save,
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (item.imageUrl.startsWith("http")) {
                item {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        VerificationBadge(item.verification)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "${country.flag} ${extra.countryName(country.code, country.name)}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = extra.relativeTime(item.publishedAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Metadata grid
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DetailMetaRow(extra.detailMetaPlatform, item.platform)
                        DetailMetaRow(
                            extra.detailMetaCategory,
                            item.subcategory.takeIf { it != "All" }?.let { msgs.subcategoryLabel(it) } ?: when (item.category) {
                                com.example.data.model.TrendCategory.WORLDWIDE -> s.sectionTrendingWorldwide
                                com.example.data.model.TrendCategory.MEMES -> s.savedMemes
                                com.example.data.model.TrendCategory.TECH -> s.newsSecTech
                                com.example.data.model.TrendCategory.SLANG -> extra.briefSecSlang
                                com.example.data.model.TrendCategory.CHALLENGES -> s.newsSecViral
                                com.example.data.model.TrendCategory.CELEBRITY -> s.newsSecPersonalities
                                else -> item.category.shortLabel
                            }
                        )
                        DetailMetaRow(extra.detailMetaSource, item.source)
                        DetailMetaRow(
                            extra.detailMetaPopularity,
                            when {
                                item.trafficHint.isNotBlank() && !item.isEstimatedPopularity -> "${item.trafficHint} (${extra.detailVerifiedCount})"
                                item.trafficHint.isNotBlank() -> "${item.trafficHint} (${extra.detailEstimatedCount})"
                                else -> extra.detailMetricUnavailable
                            }
                        )
                        DetailMetaRow(extra.detailMetaAccuracy, extra.verificationExplain(item.verification))
                    }
                }
            }

            // Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onExplain(String.format(msgs.askWhyTrendingOnFmt, item.platform, item.title)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("detail_explain_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(extra.explainWithAi)
                    }
                    if (item.url.isNotBlank()) {
                        val hostLabel = extractHostLabel(item.url).ifBlank { item.source }
                        val isDirectPlatform = urlMatchesDirectPlatform(item.url, item.platformFeed)
                        FilledTonalButton(
                            onClick = { openExternalUrl(context, item.url) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_open_source_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(String.format(extra.detailViewOnFmt, hostLabel))
                        }
                        val noteText = when {
                            isDirectPlatform && item.platformFeed?.loginMayBeRequired == true ->
                                String.format(extra.detailNoteDirectLoginFmt, hostLabel, extra.platformLoginNote(true))
                            isDirectPlatform ->
                                String.format(extra.detailNoteDirectFmt, hostLabel)
                            else ->
                                String.format(extra.detailNoteInferredFmt, hostLabel)
                        }
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Optional Wikipedia background context
            item {
                when {
                    state.loadingContext -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(extra.detailWikiChecking, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    state.wikiContext != null -> {
                        val wiki = state.wikiContext
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(extra.detailWikiHeading, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(wiki.title, style = MaterialTheme.typography.titleMedium)
                                Text(wiki.extract, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { openExternalUrl(context, wiki.wikipediaUrl) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(extra.detailWikiRead)
                                }
                            }
                        }
                    }
                }
            }

            // Related Trends
            if (state.relatedTrends.isNotEmpty()) {
                item { SectionHeader(extra.detailRelated) }
                items(state.relatedTrends, key = { "rel_${it.id}" }) { rel ->
                    TrendCard(
                        item = rel,
                        onClick = { onSelectRelated(rel) },
                        onSave = { onSave(rel) },
                        onExplain = { onExplain("${msgs.askExplainSimple}${rel.title}") }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
