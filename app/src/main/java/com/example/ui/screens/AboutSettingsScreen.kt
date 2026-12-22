package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOutUser
import com.example.data.local.ApiKeyMeta
import com.example.data.model.SourceHealth
import com.example.ui.components.CloudSignInCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalBaldTrendsExtras
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSettingsScreen(
    themeMode: AppThemeMode,
    appLanguage: AppLanguage,
    apiKeyMeta: ApiKeyMeta,
    customApiCount: Int,
    currentUser: FirebaseUser?,
    isAdmin: Boolean,
    sourceHealth: List<SourceHealth>,
    onChangeTheme: (AppThemeMode) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onOpenApiKeyConfig: () -> Unit,
    onOpenCustomApis: () -> Unit,
    onOpenTutorial: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSubmitFeedback: (String, String, String, (Boolean) -> Unit) -> Unit,
    onOpenDeveloperDashboard: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    val msgs = LocalMessages.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var reportType by remember { mutableStateOf("FEEDBACK") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var expandedLegal by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            strings.settingsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Language Picker Section
            item { SectionHeader(strings.sectionLanguage) }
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${appLanguage.flag} ${appLanguage.nativeName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${AppLanguage.entries.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.languageHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = lang == appLanguage,
                                    onClick = { onChangeLanguage(lang) },
                                    label = { Text("${lang.flag} ${lang.nativeName}") },
                                    modifier = Modifier.testTag("language_chip_${lang.code}")
                                )
                            }
                        }
                        Text(
                            text = strings.aiReplyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Personal Gemini API Key Section
            item { SectionHeader(strings.sectionAiKey) }
            item {
                val extras = LocalBaldTrendsExtras.current
                val statusTint = when {
                    apiKeyMeta.hasKey && apiKeyMeta.lastStatus.startsWith("Connected") -> extras.verifiedColor
                    apiKeyMeta.hasKey -> extras.inferredColor
                    else -> extras.unavailableColor
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = statusTint)
                                Text(
                                    text = if (apiKeyMeta.hasKey) extra.setAiSaved else extra.setAiNone,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusTint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = msgs.keyStatusLabel(apiKeyMeta.lastStatus),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusTint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (apiKeyMeta.hasKey) {
                                String.format(extra.setAiPreviewFmt, apiKeyMeta.maskedPreview, apiKeyMeta.selectedModel)
                            } else {
                                extra.setAiOptionalHint
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenApiKeyConfig,
                                modifier = Modifier.weight(1f).testTag("settings_open_apikey_button")
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (apiKeyMeta.hasKey) strings.manageKey else strings.setUpKey)
                            }
                            OutlinedButton(
                                onClick = onOpenTutorial,
                                modifier = Modifier.weight(1f).testTag("settings_replay_tutorial_button")
                            ) {
                                Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.tutorialLabel)
                            }
                        }
                    }
                }
            }

            // Extra Custom APIs & Feeds
            item { SectionHeader(strings.sectionExtraFeeds) }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(extra.setCustomTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (customApiCount == 0) extra.setCustomNone else String.format(extra.setCustomCountFmt, customApiCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            extra.setCustomSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenCustomApis,
                            modifier = Modifier.fillMaxWidth().testTag("settings_open_custom_apis_button")
                        ) {
                            Icon(Icons.Rounded.Api, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.manageFeedsButton)
                        }
                    }
                }
            }

            // 4-Mode Instant Theme Switcher
            item { SectionHeader(strings.sectionAppearance) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppThemeMode.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { mode ->
                                ThemePreviewCard(
                                    mode = mode,
                                    selected = mode == themeMode,
                                    onClick = { onChangeTheme(mode) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Account Section
            item { SectionHeader(strings.sectionAccount) }
            item {
                if (currentUser == null) {
                    CloudSignInCard(
                        title = extra.setAccountTitle,
                        subtitle = extra.setAccountSub,
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(currentUser.displayName ?: extra.setSignedInFallback, style = MaterialTheme.typography.titleMedium)
                            Text(currentUser.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (isAdmin) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        extra.setVerifiedAdmin,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { signOutUser(credentialManager, scope) {} },
                                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signOut)
                            }
                        }
                    }
                }
            }

            // Developer & Contact Card
            item { SectionHeader(strings.sectionAboutDeveloper) }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("BALDTRENDS v1.0.0", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            extra.setAboutBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(0.7f)) {
                                Text(extra.setDevLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text("BaldToaster", style = MaterialTheme.typography.titleSmall)
                            }
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(extra.setContactLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text("joblessbald1@gmail.com", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Button(
                            onClick = {
                                val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:joblessbald1@gmail.com")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "BALDTRENDS Inquiry")
                                }
                                try { context.startActivity(mail) } catch (_: Exception) {}
                            },
                            modifier = Modifier.fillMaxWidth().testTag("contact_developer_button")
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.contactDeveloper)
                        }
                        OutlinedButton(
                            onClick = onOpenDeveloperDashboard,
                            modifier = Modifier.fillMaxWidth().testTag("open_dev_dashboard_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.developerDashboard)
                        }
                    }
                }
            }

            // Feedback & Bug Report Form
            item { SectionHeader(strings.sectionFeedback) }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("FEEDBACK" to extra.setFeedbackTypeFeedback, "BUG" to extra.setFeedbackTypeBug, "DATA_ISSUE" to extra.setFeedbackTypeData).forEach { (k, label) ->
                                FilterChip(selected = reportType == k, onClick = { reportType = k }, label = { Text(label) })
                            }
                        }
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text(extra.setFeedbackSubject) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("feedback_subject_input")
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text(extra.setFeedbackDetails) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("feedback_message_input")
                        )
                        Button(
                            onClick = {
                                onSubmitFeedback(reportType, subject, message) { ok ->
                                    if (ok) {
                                        subject = ""
                                        message = ""
                                    }
                                }
                            },
                            enabled = subject.isNotBlank() && message.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("submit_feedback_button")
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(extra.setFeedbackSubmit)
                        }
                    }
                }
            }

            // Data Source Transparency
            item { SectionHeader(strings.sectionTransparency) }
            item {
                val extras = LocalBaldTrendsExtras.current
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        sourceHealth.forEach { src ->
                            val statusColor = when (src.status) {
                                "LIVE" -> extras.verifiedColor
                                "DEGRADED", "API_KEY_NEEDED" -> extras.inferredColor
                                "ERROR" -> extras.unavailableColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(src.name, style = MaterialTheme.typography.titleSmall)
                                    Text(src.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = statusColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = msgs.healthStatusLabel(src.status),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Changelog, Privacy Policy, Terms
            item { SectionHeader(extra.setLegalHeader) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpandableInfoRow(
                        title = extra.setChangelogTitle,
                        expanded = expandedLegal == "changelog",
                        onToggle = { expandedLegal = if (expandedLegal == "changelog") null else "changelog" },
                        body = extra.setChangelogBody
                    )
                    ExpandableInfoRow(
                        title = extra.setPrivacyTitle,
                        expanded = expandedLegal == "privacy",
                        onToggle = { expandedLegal = if (expandedLegal == "privacy") null else "privacy" },
                        body = extra.setPrivacyBody
                    )
                    ExpandableInfoRow(
                        title = extra.setTermsTitle,
                        expanded = expandedLegal == "terms",
                        onToggle = { expandedLegal = if (expandedLegal == "terms") null else "terms" },
                        body = extra.setTermsBody
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalExtraStrings.current
    val bgSwatch = when (mode) {
        AppThemeMode.OLED_BLACK -> Color(0xFF000000)
        AppThemeMode.REGULAR_DARK -> Color(0xFF141821)
        AppThemeMode.LIGHT -> Color(0xFFF4F6FA)
        AppThemeMode.SYSTEM -> Color(0xFF283142)
    }
    val cardSwatch = when (mode) {
        AppThemeMode.OLED_BLACK -> Color(0xFF101521)
        AppThemeMode.REGULAR_DARK -> Color(0xFF212734)
        AppThemeMode.LIGHT -> Color(0xFFFFFFFF)
        AppThemeMode.SYSTEM -> Color(0xFF94A3B8)
    }
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("theme_card_${mode.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgSwatch)
                        .padding(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(cardSwatch)
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = extra.themeLabel(mode),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
            Text(extra.themeLabel(mode), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
                extra.themeDesc(mode),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpandableInfoRow(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    body: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (expanded) {
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
