package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings

private data class TutorialStep(
    val number: Int,
    val title: String,
    val summary: String,
    val detail: String,
    val icon: ImageVector,
    val showAiStudioLink: Boolean = false
)

private val ONBOARDING_STEPS = listOf(
    TutorialStep(
        number = 1,
        title = "Welcome to BALDTRENDS",
        summary = "See what's trending everywhere — no social media login needed.",
        detail = "Check live trends from Google, Reddit, Hacker News, real-world news, memes, and popular topics from TikTok, Instagram, YouTube, X, and Facebook.",
        icon = Icons.Rounded.Public
    ),
    TutorialStep(
        number = 2,
        title = "Why add your own AI key?",
        summary = "It powers the AI Explainer with your own free or paid Google account.",
        detail = "Using your own key means it won't suddenly stop working because too many people share one limit. You can still browse all trends completely without a key.",
        icon = Icons.Rounded.AutoAwesome
    ),
    TutorialStep(
        number = 3,
        title = "Open Google AI Studio",
        summary = "Tap the button below to open Google's official key page.",
        detail = "This app will NEVER ask for your Google password. Always sign in directly on Google's own website in your browser.",
        icon = Icons.AutoMirrored.Rounded.OpenInNew,
        showAiStudioLink = true
    ),
    TutorialStep(
        number = 4,
        title = "Sign in to Google",
        summary = "Log in on that page with your Google account.",
        detail = "If it's your first time, Google may ask you to tap Accept on their terms before making a key.",
        icon = Icons.Rounded.VerifiedUser
    ),
    TutorialStep(
        number = 5,
        title = "Make your key",
        summary = "Tap \"Create API key\" in Google AI Studio.",
        detail = "Google will give you a secret code starting with \"AIza...\". Treat it like a password and don't share screenshots of it.",
        icon = Icons.Rounded.Key
    ),
    TutorialStep(
        number = 6,
        title = "Paste it here",
        summary = "Copy that code and paste it on the next screen.",
        detail = "Tap Test to make sure it works, and choose which AI version you want to use.",
        icon = Icons.Rounded.CheckCircle
    ),
    TutorialStep(
        number = 7,
        title = "Kept private on this phone",
        summary = "Locked safely on your device only.",
        detail = "We never upload your secret key to the cloud, never share it, and only send it straight to Google when you ask an AI question.",
        icon = Icons.Rounded.Lock
    ),
    TutorialStep(
        number = 8,
        title = "Skip anytime",
        summary = "Google decides your usage limits.",
        detail = "You can skip setup right now and browse live trends right away, or add, change, or remove your key anytime in Settings.",
        icon = Icons.Rounded.Security
    )
)

@Composable
fun OnboardingApiKeyScreen(
    isReplay: Boolean,
    onChangeLanguage: (() -> Unit)? = null,
    onSkip: () -> Unit,
    onGoToKeySetup: () -> Unit
) {
    BackHandler { onSkip() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extra = LocalExtraStrings.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = ONBOARDING_STEPS[stepIndex]
    val stepText = extra.tutorialSteps.getOrNull(stepIndex)
    val progress = (stepIndex + 1).toFloat() / ONBOARDING_STEPS.size.toFloat()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isReplay) {
                            IconButton(onClick = onSkip, modifier = Modifier.testTag("onboarding_back_close")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.tutClose)
                            }
                        } else if (onChangeLanguage != null) {
                            IconButton(onClick = onChangeLanguage, modifier = Modifier.testTag("onboarding_change_language")) {
                                Icon(Icons.Rounded.Translate, contentDescription = strings.sectionLanguage)
                            }
                        }
                        Text(
                            text = String.format(strings.tutStepFormat, step.number, ONBOARDING_STEPS.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(if (isReplay) strings.tutClose else strings.tutSkip)
                    }
                }
            }

            item {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            item {
                AnimatedContent(targetState = step, label = "onboarding_step") { current ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = current.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = stepText?.title ?: current.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = stepText?.summary ?: current.summary,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Text(
                                text = stepText?.detail ?: current.detail,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (current.showAiStudioLink) {
                                FilledTonalButton(
                                    onClick = { openExternalUrl(context, "https://aistudio.google.com/apikey") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_aistudio_apikey_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(extra.openAiStudioBtn)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.tutLockNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Step indicator dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ONBOARDING_STEPS.forEachIndexed { idx, _ ->
                        val active = idx == stepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("onboarding_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.back)
                        }
                    }

                    if (stepIndex < ONBOARDING_STEPS.lastIndex) {
                        Button(
                            onClick = { stepIndex += 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("onboarding_next_button")
                        ) {
                            Text(strings.tutNext)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onGoToKeySetup,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("onboarding_setup_key_button")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.tutSetupKey)
                        }
                    }
                }
            }

            if (stepIndex == ONBOARDING_STEPS.lastIndex) {
                item {
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_finish_without_key")
                    ) {
                        Text(strings.tutContinueNoKey)
                    }
                }
            }
        }
    }
}
