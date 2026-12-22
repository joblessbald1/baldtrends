package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.extraStringsFor
import com.example.ui.i18n.messagesFor
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `all language packs load cleanly`() {
    AppLanguage.entries.forEach { lang ->
      val s = stringsFor(lang)
      val extra = extraStringsFor(lang)
      val msgs = messagesFor(lang)
      assertTrue("${lang.code} strings blank", s.navHome.isNotBlank())
      assertTrue("${lang.code} extra core blank", extra.save.isNotBlank())
      assertTrue("${lang.code} extra screens blank", extra.briefTitle.isNotBlank())
      assertTrue("${lang.code} extra settings blank", extra.keyTitle.isNotBlank())
      assertTrue("${lang.code} messages blank", msgs.liveBadge.isNotBlank())
      // Exercise String.format templates to catch bad specifiers
      String.format(s.tutStepFormat, 1, 5)
      String.format(extra.crossFoundFmt, "test", 2, 5)
      String.format(extra.briefScheduledFmt, 9, 30)
      String.format(extra.notifQuietFmt, 22, 7)
      String.format(extra.worldSharedTrendsFmt, "US", "IN")
      String.format(extra.setAiPreviewFmt, "abcd••••", "gemini")
      String.format(msgs.askWhyTrendingInFmt, "US", "AI")
      String.format(msgs.askWhyTrendingOnFmt, "YouTube", "AI")
      String.format(msgs.errCompareFeedsFmt, "Reddit", "X")
    }
  }

  @Test
  fun `translator catches mixed and foreign scripts`() {
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("PM Modi US Visit: भारत और अमेरिका में बड़ी डील", AppLanguage.EN))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("IPL 2026: Virat Kohli ने बनाया रिकॉर्ड", AppLanguage.EN))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("दैनिक भास्कर", AppLanguage.EN))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("Noticias de última hora en España", AppLanguage.EN))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("Unaccented foreign headline", AppLanguage.EN, forceCheck = true))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("India vs Pakistan match आज होगा", AppLanguage.HI))
    assertTrue(com.example.data.remote.LiveTranslator.needsTranslation("दैनिक भास्कर", AppLanguage.ML))
    assertTrue(!com.example.data.remote.LiveTranslator.needsTranslation("Breaking tech news from London", AppLanguage.EN))
    assertTrue(!com.example.data.remote.LiveTranslator.needsTranslation("100K+", AppLanguage.EN, forceCheck = true))
    assertTrue(!com.example.data.remote.LiveTranslator.needsTranslation("https://example.com", AppLanguage.HI, forceCheck = true))
  }

  @Test
  fun `main activity launches without crash`() {
    composeRule.waitForIdle()
  }
}
