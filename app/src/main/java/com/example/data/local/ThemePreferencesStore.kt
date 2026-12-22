package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.baldTrendsDataStore: DataStore<Preferences> by preferencesDataStore(name = "baldtrends_prefs")

data class LocalPrefs(
    val themeMode: AppThemeMode = AppThemeMode.OLED_BLACK,
    val appLanguage: String = "en",
    val languageSelected: Boolean = false,
    val selectedCountry: String = "US",
    val compareCountry: String = "IN",
    val onboardingCompleted: Boolean = false,
    val briefingEnabled: Boolean = false,
    val briefingHour: Int = 8,
    val briefingMinute: Int = 0,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val notifyViral: Boolean = true,
    val notifyBreaking: Boolean = true,
    val notifyRegional: Boolean = true,
    val notifyPersonalities: Boolean = false,
    val notifySaved: Boolean = true,
    val frequency: String = "DAILY",
    val localSearchHistory: List<String> = emptyList(),
    val briefingPlatforms: Set<String> = setOf("INSTAGRAM", "TIKTOK", "YOUTUBE", "REDDIT", "X", "GOOGLE_SEARCH")
)

class ThemePreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LANGUAGE_SELECTED = booleanPreferencesKey("language_selected")
        val SELECTED_COUNTRY = stringPreferencesKey("selected_country")
        val COMPARE_COUNTRY = stringPreferencesKey("compare_country")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BRIEFING_ENABLED = booleanPreferencesKey("briefing_enabled")
        val BRIEFING_HOUR = intPreferencesKey("briefing_hour")
        val BRIEFING_MINUTE = intPreferencesKey("briefing_minute")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val NOTIFY_VIRAL = booleanPreferencesKey("notify_viral")
        val NOTIFY_BREAKING = booleanPreferencesKey("notify_breaking")
        val NOTIFY_REGIONAL = booleanPreferencesKey("notify_regional")
        val NOTIFY_PERSONALITIES = booleanPreferencesKey("notify_personalities")
        val NOTIFY_SAVED = booleanPreferencesKey("notify_saved")
        val FREQUENCY = stringPreferencesKey("frequency")
        val LOCAL_SEARCH_HISTORY = stringPreferencesKey("local_search_history")
        val BRIEFING_PLATFORMS = stringPreferencesKey("briefing_platforms")
    }

    val prefsFlow: Flow<LocalPrefs> = context.baldTrendsDataStore.data.map { p ->
        val mode = enumValues<AppThemeMode>().firstOrNull { it.name == p[Keys.THEME_MODE] }
            ?: AppThemeMode.OLED_BLACK
        val history = p[Keys.LOCAL_SEARCH_HISTORY]
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val platforms = p[Keys.BRIEFING_PLATFORMS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf("INSTAGRAM", "TIKTOK", "YOUTUBE", "REDDIT", "X", "GOOGLE_SEARCH")
        LocalPrefs(
            themeMode = mode,
            appLanguage = p[Keys.APP_LANGUAGE] ?: "en",
            languageSelected = p[Keys.LANGUAGE_SELECTED] ?: false,
            selectedCountry = p[Keys.SELECTED_COUNTRY] ?: "US",
            compareCountry = p[Keys.COMPARE_COUNTRY] ?: "IN",
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            briefingEnabled = p[Keys.BRIEFING_ENABLED] ?: false,
            briefingHour = p[Keys.BRIEFING_HOUR] ?: 8,
            briefingMinute = p[Keys.BRIEFING_MINUTE] ?: 0,
            quietStartHour = p[Keys.QUIET_START] ?: 22,
            quietEndHour = p[Keys.QUIET_END] ?: 7,
            notifyViral = p[Keys.NOTIFY_VIRAL] ?: true,
            notifyBreaking = p[Keys.NOTIFY_BREAKING] ?: true,
            notifyRegional = p[Keys.NOTIFY_REGIONAL] ?: true,
            notifyPersonalities = p[Keys.NOTIFY_PERSONALITIES] ?: false,
            notifySaved = p[Keys.NOTIFY_SAVED] ?: true,
            frequency = p[Keys.FREQUENCY] ?: "DAILY",
            localSearchHistory = history,
            briefingPlatforms = platforms
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.baldTrendsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAppLanguage(code: String) {
        context.baldTrendsDataStore.edit { it[Keys.APP_LANGUAGE] = code }
    }

    suspend fun setLanguageSelected(selected: Boolean = true) {
        context.baldTrendsDataStore.edit { it[Keys.LANGUAGE_SELECTED] = selected }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.baldTrendsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSelectedCountry(code: String) {
        context.baldTrendsDataStore.edit { it[Keys.SELECTED_COUNTRY] = code }
    }

    suspend fun setCompareCountry(code: String) {
        context.baldTrendsDataStore.edit { it[Keys.COMPARE_COUNTRY] = code }
    }

    suspend fun setBriefingPlatforms(platforms: Set<String>) {
        context.baldTrendsDataStore.edit { it[Keys.BRIEFING_PLATFORMS] = platforms.joinToString(",") }
    }

    suspend fun saveNotificationSettings(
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
    ) {
        context.baldTrendsDataStore.edit {
            it[Keys.BRIEFING_ENABLED] = briefingEnabled
            it[Keys.BRIEFING_HOUR] = briefingHour.coerceIn(0, 23)
            it[Keys.BRIEFING_MINUTE] = briefingMinute.coerceIn(0, 59)
            it[Keys.QUIET_START] = quietStartHour.coerceIn(0, 23)
            it[Keys.QUIET_END] = quietEndHour.coerceIn(0, 23)
            it[Keys.NOTIFY_VIRAL] = notifyViral
            it[Keys.NOTIFY_BREAKING] = notifyBreaking
            it[Keys.NOTIFY_REGIONAL] = notifyRegional
            it[Keys.NOTIFY_PERSONALITIES] = notifyPersonalities
            it[Keys.NOTIFY_SAVED] = notifySaved
            it[Keys.FREQUENCY] = frequency
        }
    }

    suspend fun addLocalSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.baldTrendsDataStore.edit { prefs ->
            val current = prefs[Keys.LOCAL_SEARCH_HISTORY]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(15)
            prefs[Keys.LOCAL_SEARCH_HISTORY] = updated.joinToString("\n")
        }
    }

    suspend fun clearLocalSearchHistory() {
        context.baldTrendsDataStore.edit { it.remove(Keys.LOCAL_SEARCH_HISTORY) }
    }
}
