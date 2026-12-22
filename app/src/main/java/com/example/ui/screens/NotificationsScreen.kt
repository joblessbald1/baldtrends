package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalPrefs
import com.example.data.model.AlertLogRecord
import com.example.data.notifications.NotificationHelper
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    prefs: LocalPrefs,
    alerts: List<AlertLogRecord>,
    onCheckLiveAlertNow: () -> Unit,
    onMarkRead: (String) -> Unit,
    onSavePrefs: (
        briefingEnabled: Boolean,
        briefingHour: Int,
        briefingMinute: Int,
        quietStartHour: Int,
        quietEndHour: Int,
        notifyViral: Boolean,
        notifyBreaking: Boolean,
        notifyRegional: Boolean,
        notifyPersonalities: Boolean,
        notifySaved: Boolean,
        frequency: String
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    var notifyViral by remember(prefs) { mutableStateOf(prefs.notifyViral) }
    var notifyBreaking by remember(prefs) { mutableStateOf(prefs.notifyBreaking) }
    var notifyRegional by remember(prefs) { mutableStateOf(prefs.notifyRegional) }
    var notifyPersonalities by remember(prefs) { mutableStateOf(prefs.notifyPersonalities) }
    var notifySaved by remember(prefs) { mutableStateOf(prefs.notifySaved) }
    var notifyBriefing by remember(prefs) { mutableStateOf(prefs.briefingEnabled) }
    var quietStart by remember(prefs) { mutableIntStateOf(prefs.quietStartHour) }
    var quietEnd by remember(prefs) { mutableIntStateOf(prefs.quietEndHour) }
    var frequency by remember(prefs) { mutableStateOf(prefs.frequency) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onCheckLiveAlertNow()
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(extra.notifTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            extra.notifSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            extra.notifInfoBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onCheckLiveAlertNow()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("check_live_alert_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(extra.notifFetchBtn)
                        }
                    }
                }
            }

            item { SectionHeader(extra.notifPrefsHeader) }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrefToggle(extra.notifViral, notifyViral) { notifyViral = it }
                        PrefToggle(extra.notifBreaking, notifyBreaking) { notifyBreaking = it }
                        PrefToggle(extra.notifRegional, notifyRegional) { notifyRegional = it }
                        PrefToggle(extra.notifPeople, notifyPersonalities) { notifyPersonalities = it }
                        PrefToggle(extra.notifSaved, notifySaved) { notifySaved = it }
                        PrefToggle(extra.notifBriefing, notifyBriefing) { notifyBriefing = it }

                        Spacer(Modifier.height(6.dp))
                        Text(extra.notifFrequency, style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("REALTIME" to extra.notifFreqRealtime, "HOURLY" to extra.notifFreqHourly, "DAILY" to extra.notifFreqDaily).forEach { (k, label) ->
                                FilterChip(
                                    selected = frequency == k,
                                    onClick = { frequency = k },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            String.format(Locale.US, extra.notifQuietFmt, quietStart, quietEnd),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = false, onClick = { quietStart = (quietStart + 1) % 24 }, label = { Text(extra.notifStartPlus) })
                            FilterChip(selected = false, onClick = { quietEnd = (quietEnd + 1) % 24 }, label = { Text(extra.notifEndPlus) })
                        }

                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onSavePrefs(
                                    notifyBriefing, prefs.briefingHour, prefs.briefingMinute,
                                    quietStart, quietEnd,
                                    notifyViral, notifyBreaking, notifyRegional,
                                    notifyPersonalities, notifySaved, frequency
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_notif_prefs_button")
                        ) { Text(extra.notifSavePrefs) }
                    }
                }
            }

            item { SectionHeader(extra.notifLoggedHeader) }

            if (alerts.isEmpty()) {
                item {
                    EmptyPlaceholderCard(
                        icon = Icons.Rounded.NotificationsNone,
                        title = extra.notifEmptyTitle,
                        subtitle = extra.notifEmptySub
                    )
                }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!alert.readFlag) onMarkRead(alert.id)
                                if (alert.url.isNotBlank()) openExternalUrl(context, alert.url)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (alert.readFlag) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${alert.notifType} · ${alert.source} · ${alert.country}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(alert.title, style = MaterialTheme.typography.titleSmall)
                            Text(alert.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
