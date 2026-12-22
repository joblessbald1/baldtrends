package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.messagesFor

private data class WelcomeCopy(
    val title: String,
    val subtitle: String,
    val button: String,
    val hint: String
)

private fun welcomeCopyFor(lang: AppLanguage): WelcomeCopy = when (lang) {
    AppLanguage.EN -> WelcomeCopy(
        title = "Choose your language",
        subtitle = "Pick how you want to read trends & AI explanations.",
        button = "Continue",
        hint = "You can change this anytime in Settings."
    )
    AppLanguage.HI -> WelcomeCopy(
        title = "अपनी भाषा चुनें",
        subtitle = "आप ट्रेंड्स और AI के जवाब किस भाषा में पढ़ना चाहते हैं?",
        button = "आगे बढ़ें",
        hint = "इसे आप कभी भी सेटिंग्स में बदल सकते हैं।"
    )
    AppLanguage.ML -> WelcomeCopy(
        title = "നിങ്ങളുടെ ഭാഷ തിരഞ്ഞെടുക്കൂ",
        subtitle = "ട്രെൻഡുകളും AI വിശദീകരണങ്ങളും ഏത് ഭാഷയിൽ വായിക്കണം?",
        button = "തുടരുക",
        hint = "സെറ്റിംഗ്സിൽ എപ്പോൾ വേണമെങ്കിലും മാറ്റാം."
    )
    AppLanguage.TA -> WelcomeCopy(
        title = "உங்கள் மொழியைத் தேர்ந்தெடுக்கவும்",
        subtitle = "டிரெண்ட்களையும் AI விளக்கங்களையும் எந்த மொழியில் படிக்க வேண்டும்?",
        button = "தொடரவும்",
        hint = "அமைப்புகளில் எப்போது வேண்டுமானாலும் மாற்றலாம்."
    )
    AppLanguage.ZH -> WelcomeCopy(
        title = "选择你的语言",
        subtitle = "选择你想阅读热点和 AI 解读的语言。",
        button = "继续",
        hint = "你可以随时在设置中更改。"
    )
    AppLanguage.ES -> WelcomeCopy(
        title = "Elige tu idioma",
        subtitle = "Elige cómo quieres leer las tendencias y explicaciones de IA.",
        button = "Continuar",
        hint = "Puedes cambiarlo cuando quieras en Ajustes."
    )
    AppLanguage.FR -> WelcomeCopy(
        title = "Choisissez votre langue",
        subtitle = "Choisissez comment lire les tendances et réponses de l'IA.",
        button = "Continuer",
        hint = "Modifiable à tout moment dans Paramètres."
    )
    AppLanguage.AR -> WelcomeCopy(
        title = "اختر لغتك",
        subtitle = "اختر اللغة التي تريد بها قراءة الترندات وشرح الذكاء الاصطناعي.",
        button = "متابعة",
        hint = "يمكنك تغييرها في أي وقت من الإعدادات."
    )
    AppLanguage.PT -> WelcomeCopy(
        title = "Escolha seu idioma",
        subtitle = "Escolha como quer ler os trends e explicações da IA.",
        button = "Continuar",
        hint = "Você pode mudar isso quando quiser em Ajustes."
    )
    AppLanguage.JA -> WelcomeCopy(
        title = "言語を選択してください",
        subtitle = "トレンドやAI解説を読む言語を選びましょう。",
        button = "次へ",
        hint = "設定からいつでも変更できます。"
    )
}

@Composable
fun OnboardingLanguageScreen(
    initialLanguage: AppLanguage,
    onSelectPreview: (AppLanguage) -> Unit,
    onConfirmLanguage: (AppLanguage) -> Unit
) {
    var selected by remember { mutableStateOf(initialLanguage) }
    val copy = welcomeCopyFor(selected)
    val rows = remember { AppLanguage.entries.chunked(2) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_baldtrends_logo),
                                contentDescription = "BALDTRENDS",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(22.dp))
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "BALDTRENDS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = copy.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = copy.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }

                items(rows) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { lang ->
                            LanguageOptionCard(
                                language = lang,
                                selected = lang == selected,
                                selectedLabel = messagesFor(selected).selectedLabel,
                                onClick = {
                                    selected = lang
                                    onSelectPreview(lang)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onConfirmLanguage(selected) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_language_continue_button")
                ) {
                    Text(
                        text = copy.button,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = copy.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionCard(
    language: AppLanguage,
    selected: Boolean,
    selectedLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("onboarding_lang_card_${language.code}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = language.flag,
                fontSize = 24.sp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.nativeName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = language.englishName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = selectedLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                )
            }
        }
    }
}
