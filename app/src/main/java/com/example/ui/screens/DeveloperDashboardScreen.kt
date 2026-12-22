package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedbackReportRecord
import com.example.data.model.SourceHealth
import com.example.ui.components.CloudSignInCard
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import com.example.ui.theme.LocalBaldTrendsExtras
import com.google.firebase.auth.FirebaseUser

@Composable
fun DeveloperDashboardScreen(
    currentUser: FirebaseUser?,
    isAdmin: Boolean,
    sourceHealth: List<SourceHealth>,
    feedbackReports: List<FeedbackReportRecord>,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onUpdateReportStatus: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val extras = LocalBaldTrendsExtras.current
    val s = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dev_dash_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                    }
                    Column {
                        Text(extra.devTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(extra.devSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (currentUser == null) {
                item {
                    CloudSignInCard(
                        title = extra.devAuthTitle,
                        subtitle = extra.devAuthSub,
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError
                    )
                }
            } else if (!isAdmin) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                            Text(extra.devRestrictedTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                String.format(extra.devRestrictedFmt, currentUser.email ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item { SectionHeader(extra.devHealthHeader) }
                items(sourceHealth, key = { it.name }) { src ->
                    val statusColor = when (src.status) {
                        "LIVE" -> extras.verifiedColor
                        "DEGRADED", "API_KEY_NEEDED" -> extras.inferredColor
                        "ERROR" -> extras.unavailableColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(src.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${src.endpointType} · HTTP ${if (src.httpCode == 0) "-" else src.httpCode} · ${src.latencyMs}ms · ${src.itemCount} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(src.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = msgs.healthStatusLabel(src.status),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                item { SectionHeader(String.format(extra.devQueueHeaderFmt, feedbackReports.size)) }
                if (feedbackReports.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.Lock,
                            title = extra.devNoReportsTitle,
                            subtitle = extra.devNoReportsSub
                        )
                    }
                } else {
                    items(feedbackReports, key = { it.id }) { report ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${report.reportType} · v${report.appVersion}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(extra.reportStatusLabel(report.status), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text(report.subject, style = MaterialTheme.typography.titleSmall)
                                Text(report.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("OPEN", "REVIEWED", "RESOLVED").forEach { status ->
                                        FilterChip(
                                            selected = report.status == status,
                                            onClick = { onUpdateReportStatus(report.id, status) },
                                            label = { Text(extra.reportStatusLabel(status)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
